package gt.lectorometro.core

import org.apache.poi.hssf.usermodel.HSSFWorkbook
import org.apache.poi.ss.usermodel.DataFormatter
import org.xml.sax.Attributes
import org.xml.sax.InputSource
import org.xml.sax.helpers.DefaultHandler
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.io.OutputStream
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.xml.parsers.SAXParserFactory

const val MAX_ROWS = 10_000
private const val MAX_COLS = 100
private const val MAX_CELL = 16_384

data class Tabular(val rows: List<List<String>>) {
    val width get() = rows.maxOfOrNull { it.size } ?: 0
}
enum class Column(val title: String, vararg val aliases: String) {
    KEY("Clave", "clave", "id", "codigo", "matricula", "carne", "clave unica"),
    FIRST("Nombres", "nombres", "nombre"), LAST("Apellidos", "apellidos", "apellido"),
    GRADE("Grado", "grado", "nivel"), SECTION("Sección", "seccion"), GROUP("Grupo", "grupo"),
    NOTES("Observaciones", "observaciones", "notas", "comentario")
}
data class StudentRow(val key: String, val first: String, val last: String, val grade: String = "", val section: String = "", val group: String = "", val notes: String = "")
data class Preview(val records: List<StudentRow>, val errors: List<String>, val updates: Int)
fun canonicalKey(s: String): String = s.trim().uppercase(Locale.ROOT)
fun detectHeader(table: Tabular): Map<Column, Int> = Column.entries.mapNotNull { c ->
    table.rows.firstOrNull().orEmpty().indexOfFirst { normalized(it.trim()) in c.aliases }.takeIf { it >= 0 }?.let { c to it }
}.toMap()
fun preview(table: Tabular, mapping: Map<Column, Int>, hasHeader: Boolean, known: Set<String>): Preview {
    val errors = mutableListOf<String>()
    val required = setOf(Column.KEY, Column.FIRST, Column.LAST)
    if (!mapping.keys.containsAll(required) || mapping.values.toSet().size != mapping.size || mapping.values.any { it !in 0 until table.width }) {
        return Preview(emptyList(), listOf("Asigne columnas distintas para clave, nombres y apellidos."), 0)
    }
    val records = mutableListOf<StudentRow>()
    val keys = mutableSetOf<String>()
    table.rows.drop(if (hasHeader) 1 else 0).forEachIndexed { index, row ->
        if (row.all(String::isBlank)) return@forEachIndexed
        val line = index + if (hasHeader) 2 else 1
        fun field(c: Column) = row.getOrNull(mapping[c] ?: -1).orEmpty().trim()
        val key = canonicalKey(field(Column.KEY))
        val record = StudentRow(key, field(Column.FIRST), field(Column.LAST), field(Column.GRADE), field(Column.SECTION), field(Column.GROUP), field(Column.NOTES))
        when {
            listOf(key, record.first, record.last).any { it.isBlank() } -> errors += "Fila $line: faltan clave, nombres o apellidos."
            key.length > 80 || record.first.length > 160 || record.last.length > 160 || listOf(record.grade, record.section, record.group).any { it.length > 100 } || record.notes.length > 4000 -> errors += "Fila $line: longitud máxima excedida."
            !keys.add(key) -> errors += "Fila $line: clave duplicada en el archivo ($key)."
            else -> records += record
        }
    }
    return Preview(records, errors, records.count { it.key in known })
}

private fun <T> good(value: T, condition: Boolean): T {
    require(condition) { "El archivo supera los límites de filas, columnas o texto." }
    return value
}
fun readTable(input: InputStream, name: String): Tabular = when (name.substringAfterLast('.').lowercase(Locale.ROOT)) {
    "csv" -> readCsv(boundedBytes(input, 24 * 1024 * 1024).let { Charsets.UTF_8.newDecoder().decode(java.nio.ByteBuffer.wrap(it)).toString() }.removePrefix("\uFEFF"))
    "xlsx" -> readXlsx(input)
    "xls" -> HSSFWorkbook(ByteArrayInputStream(boundedBytes(input, 24 * 1024 * 1024))).use { book ->
        val formatter = DataFormatter(Locale.forLanguageTag("es-GT")).apply { setUseCachedValuesForFormulaCells(true) }
        val sheet = book.getSheetAt(0)
        require(sheet.lastRowNum < MAX_ROWS)
        Tabular((0..sheet.lastRowNum).map { r ->
            val row = sheet.getRow(r)
            val count = row?.lastCellNum?.toInt()?.coerceAtLeast(0) ?: 0
            good(Unit, count <= MAX_COLS)
            (0 until count).map { c ->
                formatter.formatCellValue(row?.getCell(c)).let { good(it, it.length <= MAX_CELL) }
            }
        })
    }
    else -> error("Seleccione un archivo CSV, XLSX o XLS.")
}

fun boundedBytes(input: InputStream, limit: Int): ByteArray {
    val out = java.io.ByteArrayOutputStream()
    val buffer = ByteArray(8192)
    while (true) {
        val n = input.read(buffer)
        if (n == -1) break
        require(out.size() + n <= limit) { "El archivo supera el tamaño permitido." }
        out.write(buffer, 0, n)
    }
    return out.toByteArray()
}

fun readCsv(text: String): Tabular {
    val counts = mutableMapOf(',' to 0, ';' to 0, '\t' to 0)
    var quoted = false
    for (c in text) {
        if (c == '"') quoted = !quoted
        if (!quoted && (c == '\n' || c == '\r')) break
        if (!quoted && c in counts) counts[c] = counts.getValue(c) + 1
    }
    val delimiter = counts.maxByOrNull { it.value }!!.key
    var quote = false
    var closed = false
    val rows = mutableListOf<List<String>>()
    val row = mutableListOf<String>()
    val cell = StringBuilder()
    fun emit() { row += good(cell.toString(), row.size < MAX_COLS); cell.clear(); closed = false }
    fun line() { emit(); rows += good(row.toList(), rows.size < MAX_ROWS); row.clear() }
    var i = 0
    while (i < text.length) {
        val c = text[i++]
        when {
            quote && c == '"' && text.getOrNull(i) == '"' -> { cell.append('"'); ++i }
            quote && c == '"' -> { quote = false; closed = true }
            quote -> cell.append(c)
            c == delimiter -> emit()
            c == '\r' || c == '\n' -> { if (c == '\r' && text.getOrNull(i) == '\n') ++i; line() }
            closed -> require(c == ' ') { "CSV no válido: texto después de las comillas." }
            c == '"' -> { require(cell.isEmpty()) { "CSV no válido: comillas inesperadas." }; quote = true }
            else -> cell.append(c)
        }
        good(Unit, cell.length <= MAX_CELL)
    }
    require(!quote) { "CSV no válido: comillas sin cerrar." }
    if (cell.isNotEmpty() || row.isNotEmpty() || closed) line()
    return Tabular(rows)
}

private fun xml(bytes: ByteArray, begin: (String, Attributes) -> Unit = { _,_ -> }, text: (String) -> Unit = {}, end: (String) -> Unit = {}) {
    val prohibited = "<!DOCTYPE"
    var matched = 0
    for (byte in bytes) {
        val ch = byte.toInt().toChar()
        if (ch == '\u0000') continue // Also covers UTF-16 XML.
        matched = if (ch.uppercaseChar() == prohibited[matched]) matched + 1 else if (ch == '<') 1 else 0
        require(matched < prohibited.length) { "No se admiten DTD." }
    }
    val factory = SAXParserFactory.newInstance().apply {
        isNamespaceAware = true
        runCatching { setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }
        runCatching { setFeature("http://xml.org/sax/features/external-general-entities", false) }
        runCatching { setFeature("http://xml.org/sax/features/external-parameter-entities", false) }
    }
    factory.newSAXParser().parse(ByteArrayInputStream(bytes), object : DefaultHandler() {
        override fun resolveEntity(publicId: String?, systemId: String?) = InputSource(java.io.StringReader(""))
        override fun startElement(uri: String, local: String, q: String, attrs: Attributes) { begin(local, attrs) }
        override fun characters(ch: CharArray, start: Int, length: Int) { text(String(ch, start, length)) }
        override fun endElement(uri: String, local: String, q: String) { end(local) }
    })
}

private fun readXlsx(input: InputStream): Tabular {
    val parts = mutableMapOf<String, ByteArray>()
    var total = 0
    var entries = 0
    ZipInputStream(input).use { zip ->
        while (true) {
            val e = zip.nextEntry ?: break
            require(++entries <= 2000) { "Demasiadas partes en el XLSX." }
            val wanted = e.name in setOf("xl/workbook.xml", "xl/_rels/workbook.xml.rels", "xl/sharedStrings.xml") ||
                (e.name.startsWith("xl/worksheets/") && e.name.endsWith(".xml"))
            val piece = boundedBytes(zip, minOf(32 * 1024 * 1024, 64 * 1024 * 1024 - total))
            total += piece.size
            if (wanted) parts[e.name] = piece
        }
    }
    var rid: String? = null
    var target: String? = null
    parts["xl/workbook.xml"]?.let { xml(it, begin = { tag, a ->
        if (tag == "sheet" && rid == null) rid = a.getValue("http://schemas.openxmlformats.org/officeDocument/2006/relationships", "id") ?: a.getValue("r:id")
    }) }
    parts["xl/_rels/workbook.xml.rels"]?.let { xml(it, begin = { tag, a ->
        if (tag == "Relationship" && a.getValue("Id") == rid) target = a.getValue("Target")
    }) }
    val name = target?.let { if (it.startsWith('/')) it.drop(1) else "xl/$it" } ?: "xl/worksheets/sheet1.xml"
    val sheet = requireNotNull(parts[name]) { "No se encontró una primera hoja XLSX válida." }
    val shared = mutableListOf<String>()
    val value = StringBuilder()
    var capture = false
    parts["xl/sharedStrings.xml"]?.let { xml(it, begin = { tag, _ ->
        if (tag == "si") value.clear()
        if (tag == "t") capture = true
    }, text = { if (capture) { value.append(it); good(Unit, value.length <= MAX_CELL) } }, end = { tag ->
        if (tag == "t") capture = false
        if (tag == "si") shared += good(value.toString(), shared.size < MAX_ROWS * 10)
    }) }
    val rows = mutableListOf<List<String>>()
    var row = mutableListOf<String>()
    var column = 0
    var type = ""
    xml(sheet, begin = { tag, a ->
        if (tag == "row") row = mutableListOf()
        if (tag == "c") {
            val label = a.getValue("r")?.takeWhile { it in 'A'..'Z' }.orEmpty()
            column = if (label.isEmpty()) row.size else label.fold(0) { k, c -> good(k * 26 + (c - 'A') + 1, k <= MAX_COLS) } - 1
            good(Unit, column in 0 until MAX_COLS)
            type = a.getValue("t").orEmpty(); value.clear()
        }
        if (tag == "v" || tag == "t") capture = true
    }, text = { if (capture) { value.append(it); good(Unit, value.length <= MAX_CELL) } }, end = { tag ->
        if (tag == "v" || tag == "t") capture = false
        if (tag == "c") {
            while (row.size <= column) row.add("")
            row[column] = if (type == "s") value.toString().toIntOrNull()?.let(shared::getOrNull).orEmpty() else value.toString()
        }
        if (tag == "row") rows += good(row, rows.size < MAX_ROWS)
    })
    return Tabular(rows)
}

private fun escape(s: String): String = s.filter { it >= ' ' || it == '\n' || it == '\t' || it == '\r' }
    .replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
private fun col(n: Int): String = if (n < 26) ('A' + n).toString() else col(n / 26 - 1) + ('A' + n % 26)
fun writeXlsx(output: OutputStream, rows: Sequence<List<Any?>>) {
    val ns = "http://schemas.openxmlformats.org/spreadsheetml/2006/main"
    val rel = "http://schemas.openxmlformats.org/officeDocument/2006/relationships"
    val pkg = "http://schemas.openxmlformats.org/package/2006/relationships"
    ZipOutputStream(output).use { zip ->
        fun say(text: String) = zip.write(text.toByteArray(Charsets.UTF_8))
        fun part(name: String, text: String) { zip.putNextEntry(ZipEntry(name)); say(text); zip.closeEntry() }
        part("[Content_Types].xml", """<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types"><Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/><Default Extension="xml" ContentType="application/xml"/><Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/><Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/></Types>""")
        part("_rels/.rels", """<Relationships xmlns="$pkg"><Relationship Id="rId1" Type="$rel/officeDocument" Target="xl/workbook.xml"/></Relationships>""")
        part("xl/workbook.xml", """<workbook xmlns="$ns" xmlns:r="$rel"><sheets><sheet name="Lectorómetro" sheetId="1" r:id="rId1"/></sheets></workbook>""")
        part("xl/_rels/workbook.xml.rels", """<Relationships xmlns="$pkg"><Relationship Id="rId1" Type="$rel/worksheet" Target="worksheets/sheet1.xml"/></Relationships>""")
        zip.putNextEntry(ZipEntry("xl/worksheets/sheet1.xml"))
        say("<worksheet xmlns=\"$ns\"><sheetData>")
        rows.forEachIndexed { i, row ->
            require(i < 1_048_576 && row.size <= 16_384) { "Se excedió la capacidad de una hoja Excel." }
            say("<row r=\"${i+1}\">")
            row.forEachIndexed { j, v ->
                val r = "${col(j)}${i+1}"
                when (v) {
                    null -> Unit
                    is Number -> say("<c r=\"$r\"><v>$v</v></c>")
                    else -> say("<c r=\"$r\" t=\"inlineStr\"><is><t xml:space=\"preserve\">${escape(v.toString())}</t></is></c>")
                }
            }
            say("</row>")
        }
        say("</sheetData></worksheet>"); zip.closeEntry()
    }
}
