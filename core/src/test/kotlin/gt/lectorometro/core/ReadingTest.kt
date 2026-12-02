package gt.lectorometro.core

import org.junit.Assert.*
import org.junit.Test

class ReadingTest {
    @Test fun `redondeo y tiempo fraccionario`() {
        val m = Metrics.from(listOf(Mark.CORRECT, Mark.SUBSTITUTION, Mark.OMISSION, Mark.UNREAD), 17_321, 1)
        assertEquals(4, m.attempted); assertEquals(1, m.correct); assertEquals(3, m.errors)
        assertEquals(13.86, m.ppm, 0.001); assertEquals(3.46, m.wcpm, 0.001); assertEquals(25.0, m.accuracy, 0.001)
        assertEquals(0.0, Metrics.from(emptyList(), 0).ppm, 0.0)
    }
    @Test fun `limite y pausa usan el reloj monotono`() {
        var clock = 771_000L
        val timer = ReadingTimer(60) { clock }
        clock += 1890
        assertEquals(58_110L, timer.remainingMs)
        assertEquals(1890L, timer.stop())
        clock += 85_000
        assertEquals(1890L, timer.elapsedMs)
        val one = ReadingTimer(1) { clock }
        clock += 1500
        assertEquals(1000L, one.elapsedMs)
        assertEquals(0L, one.remainingMs)
        assertEquals(3_600_000L, ReadingTimer(3600) { clock }.remainingMs)
    }
    @Test(expected = IllegalArgumentException::class) fun `no admite mas de una hora`() { ReadingTimer(3601) { 0L } }
    @Test fun `secuencia parcial se reemplaza y no se suma dos veces`() {
        val tx = Transcript()
        tx.partial("el ni"); tx.partial("el niño"); tx.finish("el niño")
        tx.partial("lee"); tx.finish("lee cuentos")
        assertEquals(words("el niño lee cuentos"), tx.current())
    }
    @Test fun `alineacion detecta salto sin marcar el sufijo como omitido`() {
        assertEquals(listOf(Mark.CORRECT,Mark.OMISSION,Mark.CORRECT,Mark.CORRECT,Mark.UNREAD), align(words("La niña leyó ayer tranquila"), words("la leyó ayer")).marks)
    }
    @Test fun `sustituciones inserciones y tildes`() {
        val result = align(words("José miró una nube blanca"), words("jose eh miró una roca blanca"))
        assertEquals(listOf(Mark.CORRECT, Mark.CORRECT, Mark.CORRECT, Mark.SUBSTITUTION, Mark.CORRECT), result.marks)
        assertEquals(listOf("eh"), result.extras)
        assertNotEquals(normalized("niña"), normalized("nina"))
    }
    @Test fun `una palabra distinta es una sustitucion y no dos errores`() {
        assertEquals(Alignment(listOf(Mark.SUBSTITUTION, Mark.UNREAD)), align(words("vio azul"), words("verde")))
    }
}
