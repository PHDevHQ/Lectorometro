package gt.lectorometro.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import gt.lectorometro.app.SchoolModel
import gt.lectorometro.app.data.*
import java.time.LocalDate

private enum class Agenda(val label: String) { ALL("Todas"), FUTURE("Próximas"), LATE("Atrasadas"), DONE("Realizadas") }
private enum class Frequency(val label: String, val days: Int) { WEEK("Semanal",7), BIWEEK("Quincenal (14 días)",14), MONTH("Mensual calendario",30), CUSTOM("Intervalo personalizado",0) }
internal fun parseDate(text: String): LocalDate? = runCatching { LocalDate.parse(text).takeIf { it.year in 1900..2400 } }.getOrNull()

@Composable internal fun Follow(vm: SchoolModel, data: Snapshot, assess: (String, String) -> Unit) = Page {
    var filter by rememberSaveable { mutableStateOf(Agenda.ALL) }
    var form by rememberSaveable { mutableStateOf(false) }
    var stopping by remember { mutableStateOf<Plan?>(null) }
    val day = data.today.toEpochDay()
    Intro("PLANIFICACIÓN", "Seguimiento", "Consulte pendientes y realizados sin mezclar las citas con los resultados de lectura.")
    Button(onClick = { form = !form }) { Text(if (form) "Cerrar formulario" else "Crear planificación") }
    if (form) PlanForm(vm, data) { form = false }
    Pick("Estado", filter, Agenda.entries, { it.label }) { filter = it }
    val pendingIds = data.pending.map { it.id }.toSet()
    val items = data.appointments.filter { a ->
        when (filter) {
            Agenda.ALL -> a.id in pendingIds || a.id in data.completed
            Agenda.FUTURE -> a.id in pendingIds && a.day >= day
            Agenda.LATE -> a.id in pendingIds && a.day < day
            Agenda.DONE -> a.id in data.completed
        }
    }.sortedWith(compareBy<Appointment> { it.id in data.completed }.thenBy { kotlin.math.abs(it.day-day) })
    if (items.isEmpty()) Empty("No hay citas para este estado.")
    Pages(items, 12) { a ->
        val s = data.students.find { it.key == a.studentKey }
        val state = when { a.id in data.completed -> "Realizada"; a.day < day -> "Atrasada"; a.day == day -> "Hoy · pendiente"; else -> "Programada" }
        Panel(s?.name ?: a.studentKey, "${niceDate(LocalDate.ofEpochDay(a.day))} · $state") {
            if (a.id in pendingIds) TextButton(onClick = { assess(a.studentKey, a.id) }) { Text("Abrir evaluación") }
        }
    }
    if (data.plans.isNotEmpty()) Panel("Reglas de planificación") {
        Pages(data.plans, 8) { p ->
            val name = if (p.studentKey != null) data.students.find { it.key == p.studentKey }?.name ?: p.studentKey else "Grupo ${p.groupName}"
            Text("$name · ${if (p.monthly) "mensual" else "cada ${p.intervalDays} días"} · ${if (p.active) "activa" else "cancelada"}")
            if (p.active) TextButton(onClick = { stopping = p }) { Text("Cancelar planificación") }
        }
    }
    stopping?.let { p -> Confirm("¿Cancelar planificación?", "Se cancelarán sus citas sin evaluación. Las evaluaciones guardadas no se borran.", { stopping = null }) {
        vm.action("Planificación cancelada.") { vm.repo.stopPlan(p) }
    } }
}

@Composable private fun PlanForm(vm: SchoolModel, data: Snapshot, close: () -> Unit) {
    var groupMode by rememberSaveable { mutableStateOf(false) }
    var student by rememberSaveable { mutableStateOf<String?>(null) }
    var group by rememberSaveable { mutableStateOf<String?>(null) }
    var frequency by rememberSaveable { mutableStateOf(Frequency.WEEK) }
    var custom by rememberSaveable { mutableStateOf("10") }
    var start by rememberSaveable { mutableStateOf(data.today.toString()) }
    val date = parseDate(start)
    val days = frequency.days.takeUnless { it == 0 } ?: custom.toIntOrNull() ?: 0
    val groups = data.active.map { it.groupName }.filter(String::isNotBlank).distinct().sorted()
    Panel("Nueva regla de repetición", "Las próximas citas se generan hasta 35 días por adelantado.") {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(!groupMode,{groupMode=false},{Text("Individual")}); FilterChip(groupMode,{groupMode=true},{Text("Por grupo")})
        }
        if (groupMode) Pick("Grupo", group, groups, { it }) { group = it }
        else Pick("Estudiante", data.active.find { it.key == student }, data.active, { "${it.name} · ${it.key}" }) { student = it.key }
        Pick("Frecuencia", frequency, Frequency.entries, { it.label }) { frequency = it }
        if (frequency == Frequency.CUSTOM) Field(custom, { custom = it }, "Intervalo (1 a 365 días)", number = true, max = 3)
        Field(start, { start = it }, "Primera cita (AAAA-MM-DD)", max = 10)
        if (date == null) Text("Ingrese una fecha válida, por ejemplo ${data.today}.", color = MaterialTheme.colorScheme.error)
        Button(onClick = { vm.action("Planificación guardada.") {
            vm.repo.dao.addPlan(Plan(newId(), student.takeUnless { groupMode }, group.takeIf { groupMode }, requireNotNull(date).toEpochDay(), days, frequency == Frequency.MONTH))
            vm.repo.expandPlans(vm.today); close()
        } }, enabled = !vm.busy && date != null && days in 1..365 && (if (groupMode) group in groups else data.active.any { it.key == student })) { Text("Guardar planificación") }
    }
}
