package gt.lectorometro.app.data

import android.content.Context
import androidx.room.*
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import gt.lectorometro.core.StudentRow
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "students")
data class Student(@PrimaryKey val key: String, val first: String, val last: String, val grade: String = "", val section: String = "", val groupName: String = "", val notes: String = "", val archived: Boolean = false) {
    val name get() = "$first $last"
    fun asRow() = StudentRow(key, first, last, grade, section, groupName, notes)
}
@Entity(tableName = "documents")
data class Document(@PrimaryKey val id: String, val title: String, val filename: String, val pages: Int, val removed: Boolean = false)
@Entity(tableName = "pdf_chunks", primaryKeys = ["documentId", "position"], foreignKeys = [ForeignKey(entity = Document::class, parentColumns = ["id"], childColumns = ["documentId"], onDelete = ForeignKey.CASCADE)])
data class PdfChunk(val documentId: String, val position: Int, val bytes: ByteArray)
@Entity(tableName = "passages", indices = [Index("documentId")], foreignKeys = [ForeignKey(entity = Document::class, parentColumns = ["id"], childColumns = ["documentId"])])
data class Passage(@PrimaryKey val id: String, val documentId: String, val title: String, val text: String, val pageStart: Int, val pageEnd: Int)
@Entity(tableName = "plans", indices = [Index("studentKey")], foreignKeys = [ForeignKey(entity = Student::class, parentColumns = ["key"], childColumns = ["studentKey"])])
data class Plan(@PrimaryKey val id: String, val studentKey: String?, val groupName: String?, val startDay: Long, val intervalDays: Int, val monthly: Boolean, val active: Boolean = true)
@Entity(tableName = "appointments", indices = [Index("studentKey"), Index(value = ["planId", "studentKey", "day"], unique = true)], foreignKeys = [
    ForeignKey(entity = Student::class, parentColumns = ["key"], childColumns = ["studentKey"]),
    ForeignKey(entity = Plan::class, parentColumns = ["id"], childColumns = ["planId"])
])
data class Appointment(@PrimaryKey val id: String, val planId: String, val studentKey: String, val day: Long, val cancelled: Boolean = false)
@Entity(tableName = "evaluations", indices = [Index("studentKey"), Index("documentId"), Index(value = ["appointmentId"], unique = true)], foreignKeys = [
    ForeignKey(entity = Student::class, parentColumns = ["key"], childColumns = ["studentKey"]),
    ForeignKey(entity = Document::class, parentColumns = ["id"], childColumns = ["documentId"]),
    ForeignKey(entity = Appointment::class, parentColumns = ["id"], childColumns = ["appointmentId"])
])
data class Evaluation(@PrimaryKey val id: String, val studentKey: String, val documentId: String, val documentTitle: String, val passageTitle: String,
    val passageText: String, val appointmentId: String?, val createdAt: Long, val configuredSeconds: Int, val elapsedMs: Long,
    val attempted: Int, val correct: Int, val errors: Int, val ppm: Double, val wcpm: Double, val marks: String, val extras: Int,
    @ColumnInfo(defaultValue = "''") val notes: String)

@Dao
interface SchoolDao {
    @Query("SELECT * FROM students ORDER BY last, first, `key`") fun students(): Flow<List<Student>>
    @Query("SELECT * FROM students") suspend fun allStudents(): List<Student>
    @Query("SELECT * FROM students WHERE `key`=:key") suspend fun student(key: String): Student?
    @Upsert suspend fun upsertStudent(student: Student)
    @Query("SELECT * FROM documents WHERE removed=0 ORDER BY title") fun documents(): Flow<List<Document>>
    @Query("SELECT * FROM documents WHERE id=:id AND removed=0") suspend fun document(id: String): Document?
    @Insert suspend fun addDocument(document: Document)
    @Query("UPDATE documents SET title=:title WHERE id=:id AND removed=0") suspend fun renameDocument(id: String, title: String)
    @Query("UPDATE documents SET removed=1 WHERE id=:id") suspend fun removeDocument(id: String)
    @Insert suspend fun addChunk(chunk: PdfChunk)
    @Query("SELECT COUNT(*) FROM pdf_chunks WHERE documentId=:id") suspend fun chunkCount(id: String): Int
    @Query("SELECT bytes FROM pdf_chunks WHERE documentId=:id AND position=:position") suspend fun chunk(id: String, position: Int): ByteArray?
    @Query("DELETE FROM pdf_chunks WHERE documentId=:id") suspend fun removeChunks(id: String)
    @Query("SELECT p.* FROM passages p JOIN documents d ON p.documentId=d.id WHERE d.removed=0 ORDER BY p.title") fun passages(): Flow<List<Passage>>
    @Upsert suspend fun savePassage(passage: Passage)
    @Delete suspend fun deletePassage(passage: Passage)
    @Query("DELETE FROM passages WHERE documentId=:id") suspend fun removePassages(id: String)
    @Query("SELECT * FROM plans ORDER BY startDay DESC") fun plans(): Flow<List<Plan>>
    @Query("SELECT * FROM plans WHERE active=1") suspend fun activePlans(): List<Plan>
    @Insert suspend fun addPlan(plan: Plan)
    @Query("UPDATE plans SET active=0 WHERE id=:id") suspend fun stopPlan(id: String)
    @Query("UPDATE appointments SET cancelled=1 WHERE planId=:id AND id NOT IN (SELECT appointmentId FROM evaluations WHERE appointmentId IS NOT NULL)") suspend fun cancelAppointments(id: String)
    @Query("SELECT * FROM appointments ORDER BY day, studentKey") fun appointments(): Flow<List<Appointment>>
    @Query("SELECT * FROM appointments WHERE id=:id AND cancelled=0") suspend fun appointment(id: String): Appointment?
    @Query("SELECT a.* FROM appointments a JOIN students s ON a.studentKey=s.`key` WHERE a.day<=:day AND a.cancelled=0 AND s.archived=0 AND a.id NOT IN (SELECT appointmentId FROM evaluations WHERE appointmentId IS NOT NULL)") suspend fun due(day: Long): List<Appointment>
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun addAppointments(appointments: List<Appointment>)
    @Query("SELECT * FROM evaluations ORDER BY createdAt DESC") fun evaluations(): Flow<List<Evaluation>>
    @Insert suspend fun addEvaluation(evaluation: Evaluation)
    @Query("SELECT COUNT(*) FROM evaluations WHERE appointmentId=:id") suspend fun recorded(id: String): Int
}

@Database(entities = [Student::class, Document::class, PdfChunk::class, Passage::class, Plan::class, Appointment::class, Evaluation::class], version = 2, exportSchema = true)
abstract class SchoolDb : RoomDatabase() {
    abstract fun dao(): SchoolDao
    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE evaluations ADD COLUMN notes TEXT NOT NULL DEFAULT ''")
            }
        }
        fun open(context: Context) = Room.databaseBuilder(context, SchoolDb::class.java, "lectorometro.db")
            .addMigrations(MIGRATION_1_2).build()
    }
}
