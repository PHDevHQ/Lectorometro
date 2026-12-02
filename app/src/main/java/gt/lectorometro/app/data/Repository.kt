package gt.lectorometro.app.data

import androidx.room.withTransaction
import gt.lectorometro.core.StudentRow
import gt.lectorometro.core.preview
import gt.lectorometro.core.Tabular
import gt.lectorometro.core.Column
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.UUID
import java.io.File

fun newId(): String = UUID.randomUUID().toString()

class Repository(val db: SchoolDb) {
    val dao = db.dao()

    suspend fun saveStudents(rows: List<StudentRow>, archived: Boolean? = null, updates: Boolean = true) = db.withTransaction {
        val records = preview(Tabular(rows.map { listOf(it.key,it.first,it.last,it.grade,it.section,it.group,it.notes) }), Column.entries.associateWith { it.ordinal }, false, emptySet())
        require(records.errors.isEmpty() && records.records.isNotEmpty()) { records.errors.firstOrNull() ?: "No hay estudiantes válidos." }
        for (r in records.records) {
            val existing = dao.student(r.key)
            if (existing != null && !updates) continue
            dao.upsertStudent(Student(r.key, r.first, r.last, r.grade, r.section, r.group, r.notes, archived ?: existing?.archived ?: false))
        }
    }

    suspend fun register(student: Student) = db.withTransaction {
        require(dao.student(student.key) == null) { "La clave ya existe; edite el registro existente." }
        saveStudents(listOf(student.asRow()))
    }

    suspend fun saveDocument(doc: Document, file: File) = db.withTransaction {
        dao.addDocument(doc)
        file.inputStream().use { input ->
            var i = 0
            while (true) {
                val part = input.readNBytesCompat(256 * 1024)
                if (part.isEmpty()) break
                dao.addChunk(PdfChunk(doc.id, i++, part))
            }
        }
    }
    suspend fun copyDocument(id: String, file: File) = db.withTransaction {
        val count = dao.chunkCount(id)
        require(count > 0) { "El PDF no está disponible." }
        file.outputStream().use { out ->
            repeat(count) { out.write(requireNotNull(dao.chunk(id, it))) }
        }
    }
    suspend fun deleteDocument(id: String) = db.withTransaction {
        dao.removeDocument(id); dao.removeChunks(id); dao.removePassages(id)
    }
    suspend fun saveEvaluation(evaluation: Evaluation) = db.withTransaction {
        evaluation.appointmentId?.let { id ->
            val appointment = dao.appointment(id)
            require(appointment?.studentKey == evaluation.studentKey && dao.recorded(id) == 0) { "La cita ya no está disponible." }
        }
        dao.addEvaluation(evaluation)
    }
    suspend fun stopPlan(plan: Plan) = db.withTransaction { dao.stopPlan(plan.id); dao.cancelAppointments(plan.id) }
    suspend fun expandPlans(today: LocalDate = LocalDate.now()) = db.withTransaction {
        val students = dao.allStudents().filterNot { it.archived }
        for (plan in dao.activePlans()) {
            val targets = students.filter { if (plan.studentKey != null) it.key == plan.studentKey else it.groupName == plan.groupName }
            val start = LocalDate.ofEpochDay(plan.startDay)
            val low = today.minusDays(60)
            val end = today.plusDays(35)
            val interval = plan.intervalDays.coerceIn(1,365)
            var n = if (plan.monthly) ChronoUnit.MONTHS.between(start, low).coerceAtLeast(0) else (ChronoUnit.DAYS.between(start, low) / interval).coerceAtLeast(0)
            var hasUpcoming = false
            while (true) {
                val date = if (plan.monthly) start.plusMonths(n) else start.plusDays(n * interval)
                if (date > end && hasUpcoming) break
                if (date >= low) dao.addAppointments(targets.map { s -> Appointment(newId(), plan.id, s.key, date.toEpochDay()) })
                hasUpcoming = hasUpcoming || date >= today
                if (date > end) break
                n++
            }
        }
    }
}

private fun java.io.InputStream.readNBytesCompat(size: Int): ByteArray {
    val bytes = ByteArray(size)
    var count = 0
    while (count < size) {
        val n = read(bytes, count, size - count)
        if (n == -1) break
        count += n
    }
    return if (count == size) bytes else bytes.copyOf(count)
}
