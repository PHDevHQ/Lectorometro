package gt.lectorometro.app.platform

import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import gt.lectorometro.app.data.*
import gt.lectorometro.core.writeXlsx
import java.io.OutputStream
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale

internal fun dateOf(ms: Long) = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).toLocalDate()
enum class ReportKind(val label: String) {
    STUDENTS("Listado de estudiantes"), INDIVIDUAL("Resultados individuales"), GROUP("Resultados grupales"), HISTORY("Historial completo"), EVOLUTION("Evolución cronológica"), PENDING("Evaluaciones pendientes")
}
data class Report(val title: String, val scope: String, val columns: List<String>, val rows: List<List<Any?>>)
fun buildReport(kind: ReportKind, from: LocalDate, to: LocalDate, students: List<Student>, evaluations: List<Evaluation>, appointments: List<Appointment>, filter: String?, group: String?, today: LocalDate = LocalDate.now()): Report {
    require(from <= to) { "La fecha final debe ser igual o posterior a la inicial." }
    val selected = students.filter { (filter == null || it.key == filter) && (group == null || it.groupName == group) }.associateBy { it.key }
    val period = evaluations.filter { it.studentKey in selected && dateOf(it.createdAt) in from..to }.sortedBy { it.createdAt }
    val scope = "$from a $to · ${filter?.let { selected[it]?.name ?: it } ?: group ?: "Todos los estudiantes"}"
    return when (kind) {
        ReportKind.STUDENTS -> Report(kind.label, scope, listOf("Clave", "Estudiante", "Grado", "Sección", "Grupo", "Estado"), selected.values.map { listOf(it.key,it.name,it.grade,it.section,it.groupName,if (it.archived) "Archivado" else "Activo") })
        ReportKind.PENDING -> {
            val completed = evaluations.mapNotNull { it.appointmentId }.toSet()
            Report(kind.label, scope, listOf("Fecha programada","Clave","Estudiante","Grupo","Estado"),
                appointments.filter { it.studentKey in selected && selected[it.studentKey]?.archived == false && !it.cancelled && it.id !in completed && LocalDate.ofEpochDay(it.day) in from..to }
                    .sortedBy { it.day }.map { a ->
                        val day = LocalDate.ofEpochDay(a.day)
                        val s = selected.getValue(a.studentKey)
                        listOf(day.toString(), s.key, s.name, s.groupName, if (day < today) "Atrasada" else "Pendiente")
                    })
        }
        ReportKind.GROUP -> Report(kind.label, scope, listOf("Grupo", "Estudiantes evaluados", "Evaluaciones", "PPM promedio", "WCPM promedio"),
            period.groupBy { selected.getValue(it.studentKey).groupName }.toSortedMap().map { (g, rows) ->
                listOf(g.ifBlank { "Sin grupo" }, rows.map { it.studentKey }.distinct().size, rows.size, rounded(rows.map { it.ppm }.average()), rounded(rows.map { it.wcpm }.average()))
            })
        else -> {
            val previous = mutableMapOf<String, Double>()
            val evolve = kind == ReportKind.EVOLUTION
            Report(kind.label, scope, listOf("Fecha", "Clave", "Estudiante", "Grupo", "Documento", "Lectura", "Configurado (s)", "Tiempo (s)", "Intentos", "Correctas", "Errores", "PPM", "WCPM", "Observaciones") + (if (evolve) listOf("Variación WCPM") else emptyList()), period.map { e ->
                val student = selected.getValue(e.studentKey)
                val row = listOf(dateOf(e.createdAt).toString(), e.studentKey, student.name, student.groupName, e.documentTitle, e.passageTitle, e.configuredSeconds, e.elapsedMs/1000.0, e.attempted, e.correct, e.errors, e.ppm, e.wcpm, e.notes)
                if (evolve) row + previous.put(e.studentKey, e.wcpm)?.let { rounded(e.wcpm-it) } else row
            })
        }
    }
}
private fun rounded(value: Double) = java.math.BigDecimal.valueOf(value).setScale(2, java.math.RoundingMode.HALF_UP).toDouble()
fun exportXlsx(report: Report, out: OutputStream) = writeXlsx(out, sequenceOf(report.columns) + report.rows.asSequence())

fun exportPdf(report: Report, out: OutputStream) {
    val pdf = PdfDocument()
    try { writePdf(report, out, pdf) } finally { pdf.close() }
}

private fun writePdf(report: Report, out: OutputStream, pdf: PdfDocument) {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    var page = 1
    var current = pdf.startPage(PdfDocument.PageInfo.Builder(595,842,page).create())
    var y = 0f
    fun header() {
        paint.color = Color.rgb(19,95,83); paint.textSize = 22f; paint.typeface = Typeface.DEFAULT_BOLD
        current.canvas.drawText("Lectorómetro", 44f, 56f, paint)
        paint.color = Color.DKGRAY; paint.textSize = 13f
        current.canvas.drawText(report.title,44f,79f,paint)
        paint.typeface = Typeface.DEFAULT; paint.textSize = 9f
        current.canvas.drawText(report.scope.take(105),44f,97f,paint)
        current.canvas.drawText("Página $page",44f,804f,paint)
        y = 128f
    }
    fun next() { pdf.finishPage(current); ++page; current = pdf.startPage(PdfDocument.PageInfo.Builder(595,842,page).create()); header() }
    fun lines(text: String) {
        paint.textSize = 10f
        for (paragraph in text.split('\n')) {
            var rest = paragraph
            while (rest.isNotEmpty()) {
                if (y > 773f) next()
                paint.textSize = 10f
                val n = paint.breakText(rest, true, 505f, null).coerceAtLeast(1)
                val cut = if (n == rest.length) n else rest.lastIndexOf(' ', n - 1).takeIf { it > 0 } ?: n
                current.canvas.drawText(rest.substring(0,cut),44f,y,paint)
                y += 15f; rest = rest.substring(cut).trimStart()
            }
        }
    }
    header()
    if (report.rows.isEmpty()) lines("No hay registros para los filtros seleccionados.")
    for (row in report.rows) {
        val parts = report.columns.zip(row).mapNotNull { (k,v) ->
            if (v == null || v.toString().isBlank()) null else "$k: ${if (v is Double) String.format(Locale.forLanguageTag("es-GT"), "%.2f", v) else v}"
        }
        lines(parts.joinToString("  ·  "))
        y += 10f
    }
    pdf.finishPage(current); pdf.writeTo(out)
}
