package gt.lectorometro.app.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import gt.lectorometro.app.Assessment
import gt.lectorometro.app.SchoolModel
import gt.lectorometro.app.platform.AndroidVoice
import gt.lectorometro.core.Mark
import gt.lectorometro.core.Metrics
import gt.lectorometro.core.wordMatches

private enum class Mode(val title: String) { LOCAL("Voz local"), EXTERNAL("Servicio del dispositivo (puede enviar audio)"), MANUAL("Manual, sin micrófono") }

@Composable internal fun EvaluationScreen(vm: SchoolModel, data: Snapshot, studentKey: String?, appointmentId: String?) {
    val assessment = vm.assessment
    if (assessment != null) { EvaluationRun(vm, assessment); return }
    val context = LocalContext.current
    val local = remember(context) { AndroidVoice(true).available(context) }
    val system = remember(context) { AndroidVoice(false).available(context) }
    var student by rememberSaveable(studentKey, appointmentId) { mutableStateOf(studentKey) }
    var docId by rememberSaveable { mutableStateOf<String?>(null) }
    var passageId by rememberSaveable { mutableStateOf<String?>(null) }
    var min by rememberSaveable { mutableStateOf("1") }
    var sec by rememberSaveable { mutableStateOf("00") }
    var mode by rememberSaveable { mutableStateOf(if (local) Mode.LOCAL else Mode.MANUAL) }
    var consent by remember { mutableStateOf(false) }
    var ignoreAppointment by rememberSaveable(appointmentId) { mutableStateOf(false) }
    val chosen = data.active.find { it.key == student }
    val doc = data.documents.find { it.id == docId }
    val passages = data.passages.filter { it.documentId == docId }
    val passage = passages.find { it.id == passageId }
    val appointment = data.pending.find { it.id == appointmentId && it.studentKey == student && !ignoreAppointment }
    val duration = (min.toIntOrNull() ?: -1) * 60 + (sec.toIntOrNull() ?: -1)
    val validDuration = (min.toIntOrNull() ?: -1) in 0..60 && (sec.toIntOrNull() ?: -1) in 0..59 && duration in 1..3600
    fun start(useMic: Boolean) {
        if (chosen != null && doc != null && passage != null && validDuration) {
            vm.begin(chosen, doc, passage, appointment, duration, if (useMic) AndroidVoice(mode == Mode.LOCAL) else null)
        }
    }
    val startMic by rememberUpdatedState<(Boolean) -> Unit>({ granted ->
        if (granted) start(true) else vm.notice = "Permiso denegado. Seleccione modo manual para comenzar sin micrófono."
    })
    val mic = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { startMic(it) }
    fun request() {
        when {
            mode == Mode.MANUAL -> start(false)
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED -> start(true)
            else -> mic.launch(Manifest.permission.RECORD_AUDIO)
        }
    }
    Page {
        Intro("FLUIDEZ LECTORA", "Nueva evaluación", "Seleccione el material, configure el cronómetro y revise cada resultado antes de guardarlo.")
        if (data.active.isEmpty() || data.passages.isEmpty()) Empty("Necesita un estudiante activo y un fragmento guardado en la Biblioteca PDF.")
        if (appointment != null) Panel("Vinculada a planificación", "Fecha prevista: ${niceDate(java.time.LocalDate.ofEpochDay(appointment.day))}") {
            TextButton(onClick = { ignoreAppointment = true }) { Text("Desvincular cita") }
        }
        Panel("Participante y lectura") {
            Pick("Estudiante", chosen, data.active, { "${it.name} · ${it.key}" }) { student = it.key }
            Pick("PDF", doc, data.documents, { it.title }) { docId = it.id; passageId = null }
            Pick("Fragmento", passage, passages, { it.title }) { passageId = it.id }
            if (passage != null) SelectionContainer { Text(passage.text.take(360)) }
        }
        Panel("Cronómetro", "Desde 00:01 hasta 60:00. El micrófono se cierra al finalizar.") {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Field(min, { min = it.filter(Char::isDigit) }, "Minutos", Modifier.weight(1f), number = true, max = 2)
                Field(sec, { sec = it.filter(Char::isDigit) }, "Segundos", Modifier.weight(1f), number = true, max = 2)
            }
            if (!validDuration) Text("Ingrese una duración válida y segundos entre 00 y 59.", color = MaterialTheme.colorScheme.error)
        }
        Panel("Reconocimiento en español", "Idioma: ${vm.language}. Las sugerencias de voz pueden equivocarse; el docente confirma las palabras.") {
            Pick("Modo", mode, listOfNotNull(Mode.LOCAL.takeIf { local }, Mode.EXTERNAL.takeIf { system }, Mode.MANUAL), { it.title }) { mode = it }
            if (!local) Text("Este dispositivo no ofrece un reconocedor local compatible. El modo manual funciona sin conexión.", color = Muted)
            if (mode == Mode.EXTERNAL) Text("El servicio del dispositivo puede enviar audio fuera del dispositivo. No se envían nombres ni expedientes desde la app.", color = MaterialTheme.colorScheme.error)
        }
        Button(onClick = { if (mode == Mode.EXTERNAL) consent = true else request() }, enabled = chosen != null && doc != null && passage != null && validDuration && !vm.busy) { Text("Comenzar evaluación") }
    }
    if (consent) AlertDialog(onDismissRequest = { consent = false }, title = { Text("¿Autorizar el servicio de voz?") }, text = {
        Text("El proveedor de reconocimiento de Android podría enviar audio a sus servidores y aplicar sus propias políticas de privacidad. Lectorómetro no guarda ni sube grabaciones. Puede usar el modo manual sin compartir audio.")
    }, confirmButton = { Button(onClick = { consent = false; request() }) { Text("Autorizar e iniciar") } }, dismissButton = { TextButton(onClick = { consent = false }) { Text("Cancelar") } })
}

@OptIn(ExperimentalLayoutApi::class)
@Composable private fun EvaluationRun(vm: SchoolModel, a: Assessment) = Page {
    var edit by remember { mutableStateOf<Int?>(null) }
    var confirm by remember { mutableStateOf(false) }
    var confirmZero by remember { mutableStateOf(false) }
    var notes by rememberSaveable { mutableStateOf("") }
    var markCount by rememberSaveable { mutableStateOf("") }
    var page by rememberSaveable { mutableIntStateOf(0) }
    val pages = (a.reference.size - 1) / 45
    val current = a.reference.indices.lastOrNull { a.marks[it] != Mark.UNREAD } ?: 0
    val visiblePage = if (a.running) current / 45 else page.coerceIn(0, pages)
    LaunchedEffect(a.running) { if (!a.running) page = current / 45 }
    val elapsed = a.elapsedMs
    val total = a.seconds * 1000L
    val countdown = ((total - elapsed + 999L) / 1000L).coerceAtLeast(0L)
    val metrics = remember(a.marks, elapsed, a.extras) { Metrics.from(a.marks, elapsed, a.extras) }
    val original = remember(a.passage.text) { wordMatches(a.passage.text) }
    Intro(if (a.running) "EN CURSO" else "REVISIÓN DOCENTE", a.passage.title, "${a.student.name} · ${a.doc.title}")
    Panel(if (a.running) "Tiempo restante" else "Tiempo efectivo", a.status) {
        Text(if (a.running) "%02d:%02d".format(countdown / 60, countdown % 60) else "${dec(elapsed / 1000.0)} s", style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.Bold, color = Pine)
        if (a.running) {
            LinearProgressIndicator(progress = { (elapsed.toFloat() / total).coerceIn(0f,1f) }, modifier = Modifier.fillMaxWidth())
            Button(onClick = vm::finish) { Text("Finalizar ahora") }
        }
    }
    if (a.preparing) { LinearProgressIndicator(Modifier.fillMaxWidth()); return@Page }
    Panel("Seguimiento de palabras", "Correcta · omisión · sustitución · sin evaluar. ${if (a.running) "El resaltado puede cambiar." else "Toque una palabra para corregirla."}") {
        val range = a.reference.indices.drop(visiblePage * 45).take(45)
        if (a.running) Text(buildAnnotatedString {
            range.forEach { i ->
                val mark = a.marks[i]
                val match = original[i]
                if (i == 0) append(a.passage.text.substring(0, match.range.first))
                withStyle(SpanStyle(color = markInk(mark), background = markColor(mark), fontWeight = if (i == current) FontWeight.Bold else FontWeight.Normal)) { append(match.value) }
                append(a.passage.text.substring(match.range.last + 1, original.getOrNull(i+1)?.range?.first ?: a.passage.text.length))
            }
        }, style = MaterialTheme.typography.headlineSmall)
        else FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            range.forEach { i ->
                val mark = a.marks[i]
                AssistChip(onClick = { edit = i }, label = { Text("${i+1}. ${a.reference[i]}", color = markInk(mark)) },
                    trailingIcon = { Text(when (mark) { Mark.CORRECT -> "C"; Mark.OMISSION -> "O"; Mark.SUBSTITUTION -> "S"; else -> "—" }, color = markInk(mark)) },
                    colors = AssistChipDefaults.assistChipColors(containerColor = markColor(mark)))
            }
        }
        if (!a.running && pages > 0) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = { page = visiblePage - 1 }, enabled = visiblePage > 0) { Text("Anterior") }
            Text("${visiblePage+1} de ${pages+1}", Modifier.padding(top = 12.dp))
            TextButton(onClick = { page = visiblePage + 1 }, enabled = visiblePage < pages) { Text("Siguiente") }
        }
    }
    if (!a.running) {
        Panel("Ajustar recuento") {
            Field(markCount, { markCount = it }, "Primeras N palabras correctas", number = true, max = 3)
            OutlinedButton(onClick = { vm.markFirst(markCount.toInt()) }, enabled = (markCount.toIntOrNull() ?: -1) in 0..a.reference.size) { Text("Aplicar a todo el fragmento") }
            if (a.detectedExtras.isNotEmpty()) Text("Posibles palabras ajenas detectadas: ${a.detectedExtras.take(25).joinToString()}")
            Field(a.extras.toString(), { vm.extras(it.toIntOrNull() ?: 0) }, "Palabras adicionales", number = true, max = 4)
        }
        Panel("Resultado revisado") {
            Text("${metrics.attempted} intentadas · ${metrics.correct} correctas · ${metrics.errors} errores")
            Text("${dec(metrics.ppm)} PPM · ${dec(metrics.wcpm)} WCPM · ${dec(metrics.accuracy)} % precisión", fontWeight = FontWeight.Bold)
            Field(notes, { notes = it }, "Observaciones", single = false)
            Button(onClick = { if (metrics.attempted == 0) confirmZero = true else vm.saveAssessment(notes) }, enabled = !vm.busy && elapsed > 0) { Text("Guardar evaluación") }
            TextButton(onClick = { confirm = true }, enabled = !vm.busy) { Text("Descartar evaluación") }
        }
    }
    edit?.let { i -> AlertDialog(onDismissRequest = { edit = null }, title = { Text("Palabra ${i+1}: ${a.reference[i]}") }, text = {
        Column { Mark.entries.forEach { mark -> TextButton(onClick = { vm.mark(i, mark); edit = null }) { Text(mark.label) } } }
    }, confirmButton = { TextButton(onClick = { edit = null }) { Text("Cancelar") } }) }
    if (confirmZero) Confirm("¿Registrar cero palabras?", "Confirme solo si el estudiante realmente no intentó leer ninguna palabra. Esta evaluación quedará como realizada.", { confirmZero = false }) { vm.saveAssessment(notes) }
    if (confirm) Confirm("¿Descartar la evaluación?", "Los cambios no guardados se perderán.", { confirm = false }, vm::discardAssessment)
}
private fun markColor(mark: Mark) = when (mark) { Mark.CORRECT -> Color(0xFFD5EFE1); Mark.OMISSION -> Color(0xFFF9EDC7); Mark.SUBSTITUTION -> Color(0xFFF9DFDB); else -> Paper }
private fun markInk(mark: Mark) = when (mark) { Mark.CORRECT -> Pine; Mark.OMISSION -> Color(0xFF684E00); Mark.SUBSTITUTION -> Color(0xFF8E3026); else -> Ink }
