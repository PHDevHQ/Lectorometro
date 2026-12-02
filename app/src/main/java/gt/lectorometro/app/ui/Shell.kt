package gt.lectorometro.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import gt.lectorometro.app.R
import gt.lectorometro.app.SchoolModel
import gt.lectorometro.app.data.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

internal val Pine = Color(0xFF135F53)
internal val Ink = Color(0xFF172F29)
internal val Muted = Color(0xFF526860)
internal val Paper = Color(0xFFF7F8F2)
internal val Mist = Color(0xFFE4F0E8)
internal val Lime = Color(0xFFE7EFBF)
private val colors = lightColorScheme(primary = Pine, onPrimary = Color.White, primaryContainer = Mist, onPrimaryContainer = Ink,
    secondary = Color(0xFF4A634E), secondaryContainer = Lime, background = Paper, surface = Paper, onSurface = Ink,
    onBackground = Ink, onSurfaceVariant = Muted, surfaceVariant = Mist, outline = Color(0xFF70847C), error = Color(0xFF9E3027))

internal enum class Screen(val title: String, val icon: ImageVector) {
    HOME("Inicio", Icons.Default.Home), STUDENTS("Estudiantes", Icons.Default.Person), LIBRARY("Biblioteca", Icons.AutoMirrored.Filled.List),
    ASSESS("Evaluación", Icons.Default.PlayArrow), FOLLOW("Seguimiento", Icons.Default.DateRange), REPORTS("Informes", Icons.Default.Share), SETTINGS("Configuración", Icons.Default.Settings)
}
internal data class Snapshot(val students: List<Student>, val documents: List<Document>, val passages: List<Passage>,
    val evaluations: List<Evaluation>, val plans: List<Plan>, val appointments: List<Appointment>, val today: LocalDate) {
    val active get() = students.filterNot { it.archived }
    val completed get() = evaluations.mapNotNull { it.appointmentId }.toSet()
    val pending get(): List<Appointment> {
        val saved = completed
        val keys = active.map { it.key }.toSet()
        return appointments.filter { !it.cancelled && it.id !in saved && it.studentKey in keys }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable fun Lectorometro(initial: String?, vm: SchoolModel = viewModel()) {
    val drawer = rememberDrawerState(DrawerValue.Closed)
    val snack = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var screen by rememberSaveable { mutableStateOf(Screen.entries.find { it.title == initial } ?: Screen.HOME) }
    var assessmentKey by rememberSaveable { mutableStateOf<String?>(null) }
    var appointmentId by rememberSaveable { mutableStateOf<String?>(null) }
    val students by vm.students.collectAsStateWithLifecycle()
    val docs by vm.documents.collectAsStateWithLifecycle()
    val passages by vm.passages.collectAsStateWithLifecycle()
    val evals by vm.evaluations.collectAsStateWithLifecycle()
    val plans by vm.plans.collectAsStateWithLifecycle()
    val appts by vm.appointments.collectAsStateWithLifecycle()
    val data = Snapshot(students, docs, passages, evals, plans, appts, vm.today)
    fun open(next: Screen) {
        if (vm.assessment?.running == true && next != Screen.ASSESS) { vm.notice = "Finalice la evaluación antes de cambiar de sección."; return }
        screen = next
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { vm.refresh() }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { if (vm.assessment?.running == true) vm.finish() }
    val message = vm.notice
    LaunchedEffect(message) { if (message != null) { snack.showSnackbar(message); if (vm.notice == message) vm.notice = null } }
    MaterialTheme(colorScheme = colors) {
        ModalNavigationDrawer(drawerState = drawer, gesturesEnabled = vm.assessment?.running != true, drawerContent = {
            ModalDrawerSheet(drawerContainerColor = Paper) {
                Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Image(painterResource(R.drawable.ic_lector), null, Modifier.size(38.dp)); Text("Lectorómetro", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(24.dp))
                    Screen.entries.forEach { item -> NavigationDrawerItem(label = { Text(item.title) }, selected = item == screen,
                        onClick = { open(item); scope.launch { drawer.close() } }, icon = { Icon(item.icon, null) }) }
                }
            }
        }) {
            Scaffold(containerColor = Paper, snackbarHost = { SnackbarHost(snack) }, topBar = {
                Column {
                    TopAppBar(title = { Text("Lectorómetro", fontWeight = FontWeight.SemiBold) },
                        navigationIcon = { IconButton(onClick = { scope.launch { drawer.open() } }) { Icon(Icons.Default.Menu, "Abrir navegación") } },
                        actions = { if (screen != Screen.HOME) Text(screen.title, modifier = Modifier.padding(end = 16.dp), style = MaterialTheme.typography.labelMedium, color = Pine) },
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = Paper))
                    if (vm.busy) LinearProgressIndicator(Modifier.fillMaxWidth()) else HorizontalDivider(color = Mist)
                }
            }, bottomBar = {
                if (vm.assessment?.running != true) NavigationBar(containerColor = Mist, tonalElevation = 0.dp) {
                    listOf(Screen.HOME, Screen.STUDENTS, Screen.LIBRARY, Screen.ASSESS).forEach { item ->
                        NavigationBarItem(selected = screen == item, onClick = { open(item) }, label = { Text(item.title) }, icon = { Icon(item.icon, null) })
                    }
                }
            }) { padding ->
                Box(Modifier.fillMaxSize().padding(padding)) {
                    when (screen) {
                        Screen.HOME -> Home(data, ::open)
                        Screen.STUDENTS -> Students(vm, data) { assessmentKey = it; appointmentId = null; open(Screen.ASSESS) }
                        Screen.LIBRARY -> Library(vm, data)
                        Screen.ASSESS -> EvaluationScreen(vm, data, assessmentKey, appointmentId)
                        Screen.FOLLOW -> Follow(vm, data) { key, id -> assessmentKey = key; appointmentId = id; open(Screen.ASSESS) }
                        Screen.REPORTS -> Reports(vm, data)
                        Screen.SETTINGS -> Settings(vm)
                    }
                }
            }
        }
    }
}

@Composable internal fun Page(content: @Composable ColumnScope.() -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = 760.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp), content = content)
    }
}
@Composable internal fun Intro(kicker: String, title: String, message: String) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(kicker, color = Pine, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
        Text(title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text(message, style = MaterialTheme.typography.bodyMedium, color = Muted)
    }
}
@Composable internal fun Panel(title: String, caption: String? = null, content: @Composable ColumnScope.() -> Unit) {
    OutlinedCard(Modifier.fillMaxWidth(), colors = CardDefaults.outlinedCardColors(containerColor = Color(0xFFFEFFFA)),
        border = androidx.compose.foundation.BorderStroke(1.dp, Mist)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            if (caption != null) Text(caption, style = MaterialTheme.typography.bodyMedium, color = Muted)
            content()
        }
    }
}
@Composable internal fun Empty(message: String) { Text(message, modifier = Modifier.fillMaxWidth().background(Mist, MaterialTheme.shapes.medium).padding(14.dp), color = Muted) }
@Composable internal fun Field(value: String, change: (String) -> Unit, label: String, modifier: Modifier = Modifier, single: Boolean = true, enabled: Boolean = true, number: Boolean = false, max: Int = if (single) 240 else 4000) {
    OutlinedTextField(value, { change(it.take(max)) }, modifier.fillMaxWidth(), label = { Text(label) }, singleLine = single, enabled = enabled,
        maxLines = if (single) 1 else 10, keyboardOptions = if (number) androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number) else androidx.compose.foundation.text.KeyboardOptions.Default)
}
@Composable internal fun <T> Pick(label: String, value: T?, items: List<T>, title: (T) -> String, select: (T) -> Unit) {
    var open by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    Box(Modifier.fillMaxWidth()) {
        OutlinedButton(onClick = { query = ""; open = true }, enabled = items.isNotEmpty(), modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.small,
            contentPadding = PaddingValues(14.dp)) {
            Text("$label · ${value?.let(title) ?: "Seleccionar"}", Modifier.weight(1f)); Icon(Icons.Default.ArrowDropDown, null)
        }
        DropdownMenu(open, { open = false }, modifier = Modifier.heightIn(max = 320.dp)) {
            if (items.size > 40) Field(query, { query = it }, "Buscar opción", Modifier.width(220.dp).padding(horizontal = 8.dp))
            val filtered = items.asSequence().filter { gt.lectorometro.core.normalized(title(it)).contains(gt.lectorometro.core.normalized(query)) }.take(50).toList()
            filtered.forEach { item -> DropdownMenuItem(text = { Text(title(item)) }, onClick = { select(item); open = false }) }
            if (filtered.isEmpty()) Text("No hay coincidencias", Modifier.padding(12.dp))
        }
    }
}
@Composable internal fun Confirm(title: String, message: String, close: () -> Unit, run: () -> Unit) {
    AlertDialog(onDismissRequest = close, title = { Text(title) }, text = { Text(message) },
        confirmButton = { Button(onClick = { close(); run() }) { Text("Confirmar") } }, dismissButton = { TextButton(onClick = close) { Text("Cancelar") } })
}
@Composable internal fun <T> Pages(items: List<T>, size: Int = 15, render: @Composable (T) -> Unit) {
    var page by rememberSaveable { mutableIntStateOf(0) }
    val last = ((items.size - 1) / size).coerceAtLeast(0)
    val index = page.coerceAtMost(last)
    items.drop(index * size).take(size).forEach { render(it) }
    if (last > 0) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        TextButton(onClick = { page = index - 1 }, enabled = index > 0) { Text("Anterior") }
        Text("${index + 1} de ${last + 1}", style = MaterialTheme.typography.labelMedium)
        TextButton(onClick = { page = index + 1 }, enabled = index < last) { Text("Siguiente") }
    }
}
internal fun niceDate(day: LocalDate) = day.format(DateTimeFormatter.ofPattern("d MMM uuuu", Locale.forLanguageTag("es-GT")))
internal fun dec(value: Double) = String.format(Locale.forLanguageTag("es-GT"), "%.2f", value)

@Composable private fun Home(data: Snapshot, open: (Screen) -> Unit) = Page {
    Text("AULA · ${niceDate(data.today)}", style = MaterialTheme.typography.labelMedium, color = Pine, fontWeight = FontWeight.Bold)
    Card(colors = CardDefaults.cardColors(containerColor = Pine, contentColor = Color.White), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Fluidez lectora", style = MaterialTheme.typography.labelLarge, color = Lime)
            Text("Cada lectura cuenta", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
            Text("Evalúe a sus estudiantes y consulte su progreso en un solo espacio.", color = Color(0xFFE4F0E8))
            Button(onClick = { open(Screen.ASSESS) }, colors = ButtonDefaults.buttonColors(containerColor = Lime, contentColor = Ink)) { Text("Iniciar evaluación") }
        }
    }
    val late = data.pending.count { it.day < data.today.toEpochDay() }
    Panel("Resumen del aula") {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Estudiantes" to data.active.size, "Realizadas" to data.evaluations.size, "Pendientes" to data.pending.size).forEach { (name,n) ->
                Column(Modifier.weight(1f)) { Text("$n", style = MaterialTheme.typography.headlineSmall, color = Pine, fontWeight = FontWeight.Bold); Text(name, style = MaterialTheme.typography.labelSmall) }
            }
        }
        Text("Atrasadas: $late  ·  WCPM promedio: ${if (data.evaluations.isEmpty()) "—" else dec(data.evaluations.map { it.wcpm }.average())}")
    }
    Panel("Próximas evaluaciones") {
        val next = data.pending.filter { it.day >= data.today.toEpochDay() }.take(4)
        if (next.isEmpty()) Text("Aún no hay próximas fechas.", color = Muted)
        next.forEach { a -> Text("${niceDate(LocalDate.ofEpochDay(a.day))} · ${data.students.find { it.key == a.studentKey }?.name ?: a.studentKey}") }
        OutlinedButton(onClick = { open(Screen.FOLLOW) }) { Text("Abrir seguimiento") }
    }
    Panel("Accesos rápidos") { listOf(Screen.STUDENTS, Screen.LIBRARY, Screen.REPORTS, Screen.SETTINGS).forEach { item ->
        TextButton(onClick = { open(item) }) { Icon(item.icon, null); Spacer(Modifier.width(10.dp)); Text(item.title) }
    } }
}
