package gt.lectorometro.app.data

import android.database.Cursor
import android.util.Base64
import androidx.room.withTransaction
import androidx.sqlite.db.SupportSQLiteDatabase
import gt.lectorometro.core.Mark
import gt.lectorometro.core.Metrics
import gt.lectorometro.core.canonicalKey
import gt.lectorometro.core.words
import org.json.JSONArray
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/** The backup contains versioned logical rows, not a live SQLite/WAL file. */
object Backup {
    private data class Table(val name: String, val columns: String, val types: String) {
        val names = columns.split(' ')
        val sqlColumns = names.joinToString(",") { "`$it`" }
    }
    private val tables = listOf(
        Table("students", "key first last grade section groupName notes archived", "sssssssi"),
        Table("documents", "id title filename pages removed", "sssii"),
        Table("pdf_chunks", "documentId position bytes", "sib"),
        Table("passages", "id documentId title text pageStart pageEnd", "ssssii"),
        Table("plans", "id studentKey groupName startDay intervalDays monthly active", "s??iiii"),
        Table("appointments", "id planId studentKey day cancelled", "sssii"),
        Table("evaluations", "id studentKey documentId documentTitle passageTitle passageText appointmentId createdAt configuredSeconds elapsedMs attempted correct errors ppm wcpm marks extras notes", "ssssss?iiiiiiddsis")
    )
    private const val MAGIC = "Lectorometro backup 2"
    private const val MAX_LOGICAL = 512L * 1024 * 1024

    suspend fun export(db: SchoolDb, output: OutputStream) = db.withTransaction {
        val sql = db.openHelper.readableDatabase
        ZipOutputStream(output).use { zip ->
            fun section(name: String, body: () -> Unit) { zip.putNextEntry(ZipEntry(name)); body(); zip.closeEntry() }
            section("formato.txt") { zip.write(MAGIC.toByteArray()) }
            var bytes = 0L
            for (t in tables) section("${t.name}.jsonl") {
                sql.query("SELECT ${t.sqlColumns} FROM ${t.name}").use { rows ->
                    while (rows.moveToNext()) {
                        val row = JSONArray()
                        t.types.forEachIndexed { i, type -> row.put(value(rows, i, type)) }
                        val line = (row.toString() + "\n").toByteArray(Charsets.UTF_8)
                        bytes += line.size
                        require(bytes <= MAX_LOGICAL) { "El respaldo supera 512 MiB de datos lógicos." }
                        zip.write(line)
                    }
                }
            }
        }
    }
    suspend fun restore(db: SchoolDb, input: InputStream) = db.withTransaction {
        val sql = db.openHelper.writableDatabase
        ZipInputStream(input).use { zip ->
            require(zip.nextEntry?.name == "formato.txt" && readLine(zip, 64) == MAGIC) { "Formato de respaldo no compatible." }
            zip.closeEntry()
            for (t in tables.asReversed()) sql.execSQL("DELETE FROM ${t.name}")
            var bytes = 0L
            for (t in tables) {
                require(zip.nextEntry?.name == "${t.name}.jsonl") { "El respaldo está incompleto." }
                val statement = "INSERT INTO ${t.name} (${t.sqlColumns}) VALUES (${t.names.joinToString(",") { "?" }})"
                val reader = zip.buffered(16_384)
                while (true) {
                    val line = readLine(reader, 400_000) ?: break
                    bytes += line.toByteArray(Charsets.UTF_8).size + 1
                    require(bytes <= MAX_LOGICAL) { "El respaldo supera 512 MiB de datos lógicos." }
                    val row = JSONArray(line)
                    require(row.length() == t.types.length)
                    val values = t.types.mapIndexed { i, type -> argument(row, i, type) }.toTypedArray()
                    validate(t.name, values)
                    sql.execSQL(statement, values)
                }
                zip.closeEntry()
            }
            require(zip.nextEntry == null) { "Contenido inesperado en el respaldo." }
        }
        checkQuery(sql, "PRAGMA foreign_key_check", "Hay referencias incompletas.")
        checkQuery(sql, "SELECT d.id FROM documents d LEFT JOIN pdf_chunks c ON d.id=c.documentId GROUP BY d.id HAVING (d.removed=0 AND (COUNT(c.position)=0 OR MIN(c.position)<>0 OR MAX(c.position)+1<>COUNT(c.position) OR SUM(length(c.bytes))>33554432)) OR (d.removed=1 AND COUNT(c.position)>0)", "Hay PDF faltantes o incompletos.")
        checkQuery(sql, "SELECT p.id FROM passages p JOIN documents d ON p.documentId=d.id WHERE d.removed=1 OR p.pageEnd>d.pages", "Hay fragmentos inconsistentes.")
        checkQuery(sql, "SELECT e.id FROM evaluations e JOIN appointments a ON e.appointmentId=a.id WHERE e.studentKey<>a.studentKey OR a.cancelled<>0", "Hay evaluaciones asociadas a una cita incorrecta.")
        sql.query("PRAGMA integrity_check").use { check(it.moveToFirst() && it.getString(0) == "ok") { "Falló la verificación SQLite." } }
    }
    private fun checkQuery(sql: SupportSQLiteDatabase, query: String, message: String) { sql.query(query).use { require(!it.moveToFirst()) { message } } }
    private fun value(c: Cursor, i: Int, type: Char): Any = when {
        c.isNull(i) -> JSONObjectNull
        type == 'b' -> Base64.encodeToString(c.getBlob(i), Base64.NO_WRAP)
        type == 'i' -> c.getLong(i)
        type == 'd' -> c.getDouble(i)
        else -> c.getString(i)
    }
    private val JSONObjectNull = org.json.JSONObject.NULL
    private fun argument(row: JSONArray, i: Int, type: Char): Any? {
        val v = row.get(i)
        return when (type) {
            '?' -> if (v == JSONObjectNull) null else v as String
            's' -> v as String
            'b' -> Base64.decode(v as String, Base64.NO_WRAP)
            'i' -> (v as Number).let { require(it is Int || it is Long); it.toLong() }
            'd' -> (v as Number).toDouble().also { require(it.isFinite()) }
            else -> error("Tipo no válido")
        }
    }
    private fun validate(table: String, v: Array<Any?>) {
        fun s(i: Int) = v[i] as String
        fun n(i: Int) = v[i] as Long
        fun flag(i: Int) = n(i) in 0..1
        fun day(i: Int) = n(i) in -365_000..365_000
        when (table) {
            "students" -> require(s(0).isNotBlank() && s(0) == canonicalKey(s(0)) && s(0).length <= 80 && s(1).isNotBlank() && s(2).isNotBlank() && flag(7))
            "documents" -> require(s(1).isNotBlank() && n(3) in 1..1500 && flag(4))
            "pdf_chunks" -> require(n(1) in 0..127 && (v[2] as ByteArray).size in 1..262_144)
            "passages" -> require(words(s(3)).size in 1..500 && n(4) in 1..n(5))
            "plans" -> require((v[1] == null) != (v[2] == null) && day(3) && n(4) in 1..365 && flag(5) && flag(6))
            "appointments" -> require(day(3) && flag(4))
            "evaluations" -> {
                val marks = s(15).map { Mark.entries[it.digitToInt()] }
                require(n(8) in 1..3600 && n(9) in 1..n(8)*1000 && marks.size == words(s(5)).size && marks.size in 1..500 && n(16) in 0..1200)
                val m = Metrics.from(marks, n(9), n(16).toInt())
                require(m.attempted.toLong() == n(10) && m.correct.toLong() == n(11) && m.errors.toLong() == n(12) && m.ppm == v[13] && m.wcpm == v[14])
            }
        }
    }
    private fun readLine(input: InputStream, max: Int): String? {
        val out = java.io.ByteArrayOutputStream()
        while (true) {
            val b = input.read()
            if (b == -1) return if (out.size() == 0) null else out.toString("UTF-8")
            if (b == 10) return out.toString("UTF-8")
            require(out.size() < max) { "Registro de respaldo demasiado grande." }
            out.write(b)
        }
    }
}
