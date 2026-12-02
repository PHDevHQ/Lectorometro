package gt.lectorometro.core

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.Normalizer
import java.util.Locale

private const val wordPart = "[\\p{L}\\p{N}][\\p{L}\\p{N}\\p{M}]*"
private val wordPattern = Regex("$wordPart(?:[’'-]$wordPart)*")
fun wordMatches(text: String): List<MatchResult> = wordPattern.findAll(text).toList()
fun words(text: String): List<String> = wordMatches(text).map { it.value }
fun normalized(text: String): String = Normalizer.normalize(text.lowercase(Locale.ROOT), Normalizer.Form.NFC)
    .replace('á','a').replace('é','e').replace('í','i').replace('ó','o').replace('ú','u').replace('’','\'')

enum class Mark(val label: String) {
    UNREAD("Sin evaluar"), CORRECT("Correcta"), OMISSION("Omisión"), SUBSTITUTION("Sustitución")
}
data class Alignment(val marks: List<Mark>, val extras: List<String> = emptyList())

/** Edit distance against a prefix: unread suffixes do not count as omissions. */
fun align(reference: List<String>, transcript: List<String>): Alignment {
    require(reference.size <= 500 && transcript.size <= 1200)
    val n = reference.size
    val m = transcript.size
    val a = reference.map(::normalized)
    val b = transcript.map(::normalized)
    val stride = m + 1
    val cost = IntArray((n + 1) * stride)
    val trace = ByteArray(cost.size)
    // Cost first, then maximize exact matches. One edit outweighs all possible matching bonuses.
    val edit = 1500
    for (i in 1..n) { cost[i * stride] = edit * i; trace[i * stride] = 1 }
    for (j in 1..m) { cost[j] = edit * j; trace[j] = 2 }
    for (i in 1..n) for (j in 1..m) {
        val at = i * stride + j
        val d = cost[at - stride - 1] + if (a[i-1] == b[j-1]) -1 else edit
        val o = cost[at - stride] + edit
        val x = cost[at - 1] + edit
        when {
            d <= o && d <= x -> { cost[at] = d; trace[at] = 0 }
            o <= x -> { cost[at] = o; trace[at] = 1 }
            else -> { cost[at] = x; trace[at] = 2 }
        }
    }
    var i = (0..n).minWithOrNull(compareBy<Int> { cost[it * stride + m] }.thenBy { kotlin.math.abs(it - m) }) ?: 0
    var j = m
    val marks = MutableList(n) { Mark.UNREAD }
    val extras = mutableListOf<String>()
    while (i > 0 || j > 0) {
        when (trace[i * stride + j].toInt()) {
            0 -> { --i; --j; marks[i] = if (a[i] == b[j]) Mark.CORRECT else Mark.SUBSTITUTION }
            1 -> { --i; marks[i] = Mark.OMISSION }
            else -> { --j; extras += transcript[j] }
        }
    }
    return Alignment(marks, extras.asReversed())
}

/** One final callback per segment; partial callbacks replace their own preview only. */
class Transcript {
    private val committed = mutableListOf<String>()
    private var preview = emptyList<String>()
    fun partial(text: String) { preview = words(text).take(1200 - committed.size) }
    fun finish(text: String) { partial(text); committed += preview; preview = emptyList() }
    fun discardPartial() { preview = emptyList() }
    fun current(): List<String> = committed + preview
}

class ReadingTimer(val configuredSeconds: Int, private val monotonicMs: () -> Long) {
    init { require(configuredSeconds in 1..3600) }
    private val start = monotonicMs()
    private var stopped: Long? = null
    val limitMs = configuredSeconds * 1000L
    val elapsedMs: Long get() = stopped ?: (monotonicMs() - start).coerceIn(0L, limitMs)
    val remainingMs: Long get() = limitMs - elapsedMs
    fun stop(): Long = elapsedMs.also { stopped = it }
}

data class Metrics(val attempted: Int, val correct: Int, val errors: Int, val ppm: Double, val wcpm: Double) {
    val accuracy: Double get() = if (attempted == 0) 0.0 else rounded(correct.toLong() * 100, attempted.toLong())
    companion object {
        fun from(marks: List<Mark>, elapsedMs: Long, extraCount: Int = 0): Metrics {
            require(elapsedMs >= 0 && extraCount >= 0)
            val attempted = marks.count { it != Mark.UNREAD } + extraCount
            val correct = marks.count { it == Mark.CORRECT }
            return Metrics(attempted, correct, attempted - correct, rounded(attempted * 60_000L, elapsedMs), rounded(correct * 60_000L, elapsedMs))
        }
    }
}
private fun rounded(n: Long, d: Long): Double = if (d == 0L) 0.0 else BigDecimal.valueOf(n)
    .divide(BigDecimal.valueOf(d), 2, RoundingMode.HALF_UP).toDouble()
