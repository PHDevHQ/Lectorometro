package gt.lectorometro.app

import gt.lectorometro.app.data.Appointment
import gt.lectorometro.app.data.Evaluation
import gt.lectorometro.app.data.Student
import gt.lectorometro.app.platform.*
import gt.lectorometro.core.readTable
import java.io.ByteArrayOutputStream
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.*
import org.junit.Test

class ReportTest {
    private val day = LocalDate.of(2025, 6, 2)
    private val timestamp = day.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    private val students = listOf(Student("A1", "Ana", "López", groupName="A"), Student("B1", "Beto", "Díaz", groupName="A"))
    private val eval = Evaluation("e", "A1", "pdf", "Cuentos", "Fragmento", "Un cuento", "a", timestamp, 30, 2000, 2, 1, 1, 60.0, 30.0, "13", 0, "Revisada")
    private val appointments = listOf(Appointment("a","p","A1",day.toEpochDay()), Appointment("b","p","B1",day.minusDays(1).toEpochDay()))
    @Test fun `pendientes sin valores ficticios y exclusión de completadas`() {
        val report = buildReport(ReportKind.PENDING, day.minusDays(4), day, students, listOf(eval), appointments, null, null, day)
        assertEquals(listOf("2025-06-01", "B1", "Beto Díaz", "A", "Atrasada"), report.rows.single())
        assertFalse(report.columns.contains("WCPM"))
    }
    @Test fun `xlsx grupal usa solo resultados reales y valores numericos`() {
        val report = buildReport(ReportKind.GROUP, day, day, students, listOf(eval), appointments, null, "A", day)
        assertEquals(listOf("A", 1, 1, 60.0, 30.0), report.rows.single())
        val out = ByteArrayOutputStream(); exportXlsx(report, out)
        assertEquals(listOf("A", "1", "1", "60.0", "30.0"), readTable(out.toByteArray().inputStream(), "report.xlsx").rows[1])
    }
    @Test fun `evolucion resta la medicion anterior dentro del periodo`() {
        val result = buildReport(ReportKind.EVOLUTION, day, day.plusDays(1), students, listOf(eval.copy(id="e2", wcpm=45.0, createdAt=timestamp+86_400_000),eval), appointments, "A1", null)
        assertNull(result.rows[0].last()); assertEquals(15.0, result.rows[1].last())
    }
}
