package gt.lectorometro.app

import android.content.Context
import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import gt.lectorometro.app.data.*
import gt.lectorometro.app.platform.*
import java.io.ByteArrayOutputStream
import java.io.File
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LocalDataTest {
    private val inst = InstrumentationRegistry.getInstrumentation()
    private val context: Context = inst.targetContext
    @get:Rule val migrations = MigrationTestHelper(inst, SchoolDb::class.java)
    private fun evaluation(cita: String? = null) = Evaluation("eval", "A1", "doc", "Documento", "Fragmento", "Un cuento", cita, 1L, 30, 2_000, 2, 1, 1, 60.0, 30.0, "13", 0, "Nota")
    @Test fun migrationPreservesHistoricalRow() {
        val name = "migration-lector.db"
        context.deleteDatabase(name)
        migrations.createDatabase(name, 1).use { v1 ->
            v1.execSQL("INSERT INTO students VALUES ('A1','Ana','López','','','','',0)")
            v1.execSQL("INSERT INTO documents VALUES ('doc','Documento','archivo.pdf',1,1)")
            v1.execSQL("INSERT INTO evaluations VALUES ('eval','A1','doc','Documento','Fragmento','Un cuento',NULL,1,30,2000,2,1,1,60.0,30.0,'13',0)")
        }
        migrations.runMigrationsAndValidate(name, 2, true, SchoolDb.MIGRATION_1_2).use { v2 ->
            v2.query("SELECT notes, wcpm FROM evaluations WHERE id='eval'").use { assertTrue(it.moveToFirst()); assertEquals("", it.getString(0)); assertEquals(30.0,it.getDouble(1),0.0) }
        }
        context.deleteDatabase(name)
    }
    @Test fun keyUpdateBackupAndForeignKeys() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context,SchoolDb::class.java).build()
        val restored = Room.inMemoryDatabaseBuilder(context,SchoolDb::class.java).build()
        val file = File.createTempFile("fixture-", ".pdf", context.cacheDir)
        try {
            val repo = Repository(db)
            repo.register(Student("A1","Ana","López", groupName="A"))
            file.outputStream().use { exportPdf(Report("Prueba", "Hoy", listOf("A"), listOf(listOf("texto del Informe"))), it) }
            PDDocument.load(file).use { assertTrue(PDFTextStripper().getText(it).contains("texto del Informe")) }
            repo.saveDocument(Document("doc","Documento","archivo.pdf",1), file)
            val day = LocalDate.of(2025,1,31)
            repo.dao.addPlan(Plan("plan", "A1",null,day.toEpochDay(),30,true))
            repo.expandPlans(day); repo.expandPlans(day)
            val citas = repo.dao.appointments().first()
            assertEquals(listOf(day,day.plusMonths(1)), citas.map { LocalDate.ofEpochDay(it.day) })
            repo.saveEvaluation(evaluation(citas.first().id))
            assertTrue(runCatching { repo.dao.addEvaluation(evaluation().copy(id="invalid", studentKey="DESCONOCIDO")) }.isFailure)
            repo.saveStudents(listOf(Student("A1","Ana María","López").asRow()))
            assertEquals("Ana María", repo.dao.student("A1")?.first)
            assertEquals("eval", repo.dao.evaluations().first().single().id)
            val out = ByteArrayOutputStream(); Backup.export(db,out)
            Backup.restore(restored,out.toByteArray().inputStream())
            assertEquals("eval", restored.dao().evaluations().first().single().id)
            assertArrayEquals(file.readBytes(), restored.dao().chunk("doc", 0))
            assertTrue(runCatching { Backup.restore(restored, out.toByteArray().copyOf(150).inputStream()) }.isFailure)
            assertEquals("eval", restored.dao().evaluations().first().single().id)
        } finally { file.delete(); restored.close(); db.close() }
    }
}
