package gt.lectorometro.core

import java.io.ByteArrayOutputStream
import org.apache.poi.hssf.usermodel.HSSFWorkbook
import org.junit.Assert.*
import org.junit.Test

class TablesTest {
    @Test fun `CSV detecta BOM y separador y respeta comillas y saltos`() {
        val table = readTable("\uFEFFClave;Nombres;Apellidos;Observaciones\r\n004;Ana;López;\"Texto; \"\"citado\"\"\ncontinúa\"\r\n".byteInputStream(), "a.CSV")
        val p = preview(table, detectHeader(table), true, setOf("004"))
        assertEquals(emptyList<String>(), p.errors); assertEquals(1, p.updates)
        assertEquals(StudentRow("004", "Ana", "López", notes = "Texto; \"citado\"\ncontinúa"), p.records.single())
    }
    @Test fun `asignacion manual y clave canonica detectan duplicados`() {
        val t = readCsv("Ramos, aa1 ,Víctor\nZapata,AA1,Ana\nFalta,,Ángel")
        val p = preview(t, mapOf(Column.KEY to 1, Column.FIRST to 2, Column.LAST to 0), false, emptySet())
        assertEquals("AA1", p.records.single().key)
        assertEquals(2, p.errors.size)
        assertTrue(p.errors.first().contains("duplicada"))
        assertTrue(preview(t, mapOf(Column.KEY to 0, Column.FIRST to 0, Column.LAST to 1), false, emptySet()).errors.isNotEmpty())
    }
    @Test(expected = IllegalArgumentException::class) fun `CSV rechaza comillas no terminadas`() { readCsv("004,\"cita") }
    @Test fun `XLS legado lee celdas con ceros y tildes`() {
        val bin = ByteArrayOutputStream()
        HSSFWorkbook().use { book ->
            val sheet = book.createSheet("Clase")
            listOf(listOf("Clave","Nombres","Apellidos"),listOf("0005","María","Gómez")).forEachIndexed { i, row ->
                val excel = sheet.createRow(i)
                row.forEachIndexed { j, value -> excel.createCell(j).setCellValue(value) }
            }
            book.write(bin)
        }
        val table = readTable(bin.toByteArray().inputStream(), "a.xls")
        assertEquals(StudentRow("0005","María","Gómez"), preview(table, detectHeader(table), true, emptySet()).records.single())
    }
    @Test fun `generacion XLSX numerica y texto seguro se puede reimportar`() {
        val bin = ByteArrayOutputStream()
        writeXlsx(bin, sequenceOf(listOf("Clave", "Nombres", "Apellidos", "PPM"), listOf("002", "=Ángel<&>", "Vásquez", 25.5)))
        val t = readTable(bin.toByteArray().inputStream(), "report.xlsx")
        assertEquals(listOf("002", "=Ángel<&>", "Vásquez", "25.5"), t.rows.last())
        assertEquals("002", preview(t, detectHeader(t), true, emptySet()).records.single().key)
    }
    @Test fun `XLSX real admite cadenas compartidas y celdas dispersas`() {
        val out = ByteArrayOutputStream()
        java.util.zip.ZipOutputStream(out).use { zip ->
            fun add(name: String, text: String) {
                zip.putNextEntry(java.util.zip.ZipEntry(name)); zip.write(text.toByteArray()); zip.closeEntry()
            }
            add("xl/workbook.xml", """<workbook xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships"><sheets><sheet r:id="rId6"/></sheets></workbook>""")
            add("xl/_rels/workbook.xml.rels", """<Relationships><Relationship Id="rId6" Target="worksheets/sheet6.xml"/></Relationships>""")
            add("xl/sharedStrings.xml", """<sst><si><t>004</t></si><si><r><t>Mar</t></r><r><t>ía</t></r></si></sst>""")
            add("xl/worksheets/sheet6.xml", """<worksheet><sheetData><row><c r="A1" t="s"><v>0</v></c><c r="C1" t="s"><v>1</v></c></row></sheetData></worksheet>""")
        }
        assertEquals(listOf("004", "", "María"), readTable(out.toByteArray().inputStream(), "real.xlsx").rows.single())
    }
}
