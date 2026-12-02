package gt.lectorometro.app

import android.app.Application
import android.net.Uri
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import gt.lectorometro.app.data.*
import gt.lectorometro.app.platform.*
import gt.lectorometro.core.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

class SchoolModel(app: Application) : AndroidViewModel(app) {
    val repo = (app as LectorApp).repository
    val library = PdfLibrary(app, repo)
    val students = repo.dao.students().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val documents = repo.dao.documents().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val passages = repo.dao.passages().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val evaluations = repo.dao.evaluations().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val plans = repo.dao.plans().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val appointments = repo.dao.appointments().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    var busy by mutableStateOf(false); private set
    var notice by mutableStateOf<String?>(null)
    var table by mutableStateOf<Tabular?>(null)
    var today by mutableStateOf(LocalDate.now()); private set
    var assessment: Assessment? by mutableStateOf(null); private set
    private val resolver = app.contentResolver
    private val prefs = app.getSharedPreferences("reminders", 0)
    var reminders by mutableStateOf(prefs.getBoolean("enabled", false)); private set
    var language by mutableStateOf(prefs.getString("language", "es-GT") ?: "es-GT"); private set
    var timer: ReadingTimer? = null; private set
    private var timerJob: Job? = null
    private var alignJob: Job? = null
    private var voice: AutoCloseable? = null
    private var transcript: Transcript? = null

    fun action(success: String? = null, body: suspend () -> Unit) {
        if (busy) return
        busy = true
        viewModelScope.launch {
            try { body(); success?.let { notice = it } }
            catch (e: CancellationException) { throw e }
            catch (e: Exception) { notice = "No se completó la acción. ${if (e is IllegalArgumentException || e is IllegalStateException) e.message?.take(200).orEmpty() else "Compruebe el archivo, el espacio disponible o vuelva a intentarlo."}" }
            finally { busy = false }
        }
    }
    fun read(uri: Uri) = action {
        table = withContext(Dispatchers.IO) {
            val name = getApplication<Application>().fileName(uri)
            requireNotNull(resolver.openInputStream(uri)).use { readTable(it, name) }
        }
    }
    fun refresh() {
        today = LocalDate.now()
        viewModelScope.launch {
            try { repo.expandPlans(today) } catch (e: CancellationException) { throw e }
            catch (_: Exception) { notice = "No se pudo actualizar la agenda." }
        }
    }
    fun reminders(enabled: Boolean) { reminders = enabled; prefs.edit { putBoolean("enabled", enabled) } }
    fun language(value: String) { language = value; prefs.edit { putString("language", value) } }
    fun saveBackup(uri: Uri) = action("Respaldo guardado.") {
        withContext(Dispatchers.IO) { requireNotNull(resolver.openOutputStream(uri, "wt")).use { Backup.export(repo.db, it) } }
    }
    fun restoreBackup(uri: Uri) = action("Respaldo restaurado.") {
        withContext(Dispatchers.IO) { requireNotNull(resolver.openInputStream(uri)).use { Backup.restore(repo.db, it) } }
        discardAssessment(); repo.expandPlans(today)
    }
    fun export(report: Report, uri: Uri, pdf: Boolean) = action("Informe guardado.") {
        withContext(Dispatchers.IO) { requireNotNull(resolver.openOutputStream(uri, "wt")).use { if (pdf) exportPdf(report, it) else exportXlsx(report, it) } }
    }
    fun begin(student: Student, doc: Document, passage: Passage, appointment: Appointment?, seconds: Int, provider: VoiceProvider?) {
        if (assessment != null || busy) return
        val reference = words(passage.text)
        if (seconds !in 1..3600 || reference.size !in 1..500) return
        val clock = ReadingTimer(seconds, SystemClock::elapsedRealtime)
        timer = clock
        transcript = Transcript()
        assessment = Assessment(student, doc, passage, appointment, seconds, reference, marks = List(reference.size) { Mark.UNREAD }, status = if (provider == null) "Modo manual" else "Escuchando en español…")
        timerJob = viewModelScope.launch {
            while (true) {
                val state = assessment ?: break
                if (clock.remainingMs == 0L) { finish(); break }
                assessment = state.copy(elapsedMs = clock.elapsedMs)
                delay(80)
            }
        }
        if (provider != null) try {
            voice = provider.open(getApplication<Application>(), language) { event ->
                val state = assessment
                val tx = transcript
                if (state == null || !state.running || clock.remainingMs == 0L || tx == null) return@open
                when (event) {
                    is SpeechEvent.Partial -> { tx.partial(event.text); assessment = state.copy(status = "Escuchando… · avance provisional") }
                    is SpeechEvent.Final -> { tx.finish(event.text); assessment = state.copy(status = "Escuchando…") }
                    is SpeechEvent.Problem -> { if (event.retrying) tx.discardPartial(); assessment = state.copy(status = event.message) }
                }
                val spoken = tx.current()
                alignJob?.cancel()
                alignJob = viewModelScope.launch {
                    val match = withContext(Dispatchers.Default) { align(reference, spoken) }
                    assessment?.takeIf { it.running }?.let { assessment = it.copy(marks = match.marks, detectedExtras = match.extras, extras = match.extras.size) }
                }
            }
        } catch (_: Exception) { assessment = assessment?.copy(status = "Servicio no disponible. Continúe de forma manual.") }
    }
    fun finish() {
        val state = assessment?.takeIf { it.running } ?: return
        val elapsed = timer?.stop() ?: return
        val spoken = transcript?.current().orEmpty()
        alignJob?.cancel(); stopVoice()
        assessment = state.copy(running = false, elapsedMs = elapsed, status = "Preparando revisión…", preparing = true)
        alignJob = viewModelScope.launch {
            val match = withContext(Dispatchers.Default) { align(state.reference, spoken) }
            assessment?.takeIf { it.preparing }?.let {
                assessment = it.copy(preparing = false, status = "Verifique los resultados antes de guardar.", marks = match.marks, detectedExtras = match.extras, extras = match.extras.size)
            }
        }
    }
    fun mark(index: Int, mark: Mark) { assessment?.takeIf { !it.running && !it.preparing }?.let { assessment = it.copy(marks = it.marks.toMutableList().apply { this[index] = mark }) } }
    fun extras(count: Int) { assessment?.let { assessment = it.copy(extras = count.coerceIn(0, 1200)) } }
    fun markFirst(count: Int) { assessment?.let { a -> assessment = a.copy(marks = a.reference.indices.map { if (it < count) Mark.CORRECT else Mark.UNREAD }) } }
    fun saveAssessment(notes: String) {
        val a = assessment?.takeIf { !it.running && !it.preparing } ?: return
        val metrics = Metrics.from(a.marks, a.elapsedMs, a.extras)
        if (a.elapsedMs <= 0) { notice = "El tiempo efectivo debe ser mayor que cero."; return }
        action("Evaluación guardada en el expediente.") {
            repo.saveEvaluation(Evaluation(newId(), a.student.key, a.doc.id, a.doc.title, a.passage.title, a.passage.text, a.appointment?.id,
                System.currentTimeMillis(), a.seconds, a.elapsedMs, metrics.attempted, metrics.correct, metrics.errors, metrics.ppm, metrics.wcpm,
                a.marks.joinToString("") { it.ordinal.toString() }, a.extras, notes.take(4000)))
            discardAssessment()
        }
    }
    private fun stopVoice() { runCatching { voice?.close() }; voice = null }
    fun discardAssessment() { stopVoice(); timerJob?.cancel(); alignJob?.cancel(); timer = null; transcript = null; assessment = null }
    override fun onCleared() { discardAssessment(); super.onCleared() }
}
data class Assessment(val student: Student, val doc: Document, val passage: Passage, val appointment: Appointment?, val seconds: Int,
    val reference: List<String>, val marks: List<Mark>, val elapsedMs: Long = 0L, val extras: Int = 0,
    val detectedExtras: List<String> = emptyList(), val status: String, val running: Boolean = true, val preparing: Boolean = false)
