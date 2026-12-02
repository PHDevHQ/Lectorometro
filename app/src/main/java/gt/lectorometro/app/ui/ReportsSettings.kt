package gt.lectorometro.app.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import gt.lectorometro.app.SchoolModel
import gt.lectorometro.app.platform.Report
import gt.lectorometro.app.platform.ReportKind
import gt.lectorometro.app.platform.buildReport

private enum class Period(val label: String, val days: Long) { WEEK("Últimos 7 días",7), BIWEEK("Últimos 14 días",14), MONTH("Mes actual",0), CUSTOM("Personalizado",0) }
@Composable internal fun Reports(vm: SchoolModel, data: Snapshot) {
    var kind by rememberSaveable { mutableStateOf(ReportKind.HISTORY) }
    var preset by rememberSaveable { mutableStateOf(Period.MONTH) }
    var start by rememberSaveable { mutableStateOf(data.today.withDayOfMonth(1).toString()) }
    var end by rememberSaveable { mutableStateOf(data.today.toString()) }
    var student by rememberSaveable { mutableStateOf<String?>(null) }
    var group by rememberSaveable { mutableStateOf<String?>(null) }
    var prepared by remember { mutableStateOf<Report?>(null) }
    val pdf = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        prepared?.let { r -> uri?.let { vm.export(r, it, true) } }; prepared = null
    }
    val xlsx = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")) { uri ->
        prepared?.let { r -> uri?.let { vm.export(r, it, false) } }; prepared = null
    }
    val from = parseDate(start)
    val to = parseDate(end)
    val groups = data.students.map { it.groupName }.filter(String::isNotBlank).distinct().sorted()
    val report = remember(kind, from, to, student, group, data.students, data.evaluations, data.appointments, data.today) {
        if (from != null && to != null && from <= to && (kind != ReportKind.INDIVIDUAL || student != null))
            buildReport(kind, from, to, data.students, data.evaluations, data.appointments, student, group, data.today) else null
    }
    Page {
        Intro("DOCUMENTOS Y DATOS", "Informes", "Exporte datos reales en PDF o Excel. Los pendientes se muestran por separado.")
        Panel("Tipo y alcance") {
            Pick("Informe", kind, ReportKind.entries, { it.label }) { kind = it; if (kind == ReportKind.GROUP) student = null }
            if (kind != ReportKind.GROUP) {
                Pick("Estudiante", data.students.find { it.key == student }, data.students, { "${it.name} · ${it.key}" }) { student = it.key; group = null }
                if (student != null && kind != ReportKind.INDIVIDUAL) TextButton(onClick = { student = null }) { Text("Quitar filtro de estudiante") }
                if (kind == ReportKind.INDIVIDUAL && student == null) Text("Seleccione un estudiante para generar este informe.")
            }
            if (kind != ReportKind.INDIVIDUAL) {
                Pick("Grupo", group, groups, { it }) { group = it; student = null }
                if (group != null) TextButton(onClick = { group = null }) { Text("Quitar filtro de grupo") }
            }
        }
        Panel("Período") {
            Pick("Rango", preset, Period.entries, { it.label }) { p ->
                preset = p
                if (p != Period.CUSTOM) {
                    start = (if (p == Period.MONTH) data.today.withDayOfMonth(1) else data.today.minusDays(p.days - 1)).toString()
                    end = (if (p == Period.MONTH && kind == ReportKind.PENDING) data.today.withDayOfMonth(data.today.lengthOfMonth()) else data.today).toString()
                }
            }
            Field(start, { start = it; preset = Period.CUSTOM }, "Desde (AAAA-MM-DD)", max = 10)
            Field(end, { end = it; preset = Period.CUSTOM }, "Hasta (AAAA-MM-DD)", max = 10)
            if (from == null || to == null || from > to) Text("Verifique las fechas y su orden.", color = MaterialTheme.colorScheme.error)
        }
        Panel("Vista previa", report?.let { "${it.rows.size} registros · ${it.scope}" }) {
            if (report == null) Text("Complete los filtros para continuar.")
            else if (report.rows.isEmpty()) Text("No hay registros para los filtros seleccionados.", color = Muted)
            else report.rows.take(3).forEach { row -> Text(row.take(5).joinToString(" · ") { it?.toString().orEmpty() }) }
            Button(onClick = { prepared = report; pdf.launch("Lectorometro-${kind.name.lowercase()}.pdf") }, enabled = report != null && !vm.busy) { Text("Guardar PDF") }
            OutlinedButton(onClick = { prepared = report; xlsx.launch("Lectorometro-${kind.name.lowercase()}.xlsx") }, enabled = report != null && !vm.busy) { Text("Guardar Excel") }
        }
    }
}

@Composable internal fun Settings(vm: SchoolModel) {
    val context = LocalContext.current
    var confirm by remember { mutableStateOf<android.net.Uri?>(null) }
    val out = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { it?.let(vm::saveBackup) }
    val input = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { confirm = it }
    val notify = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed ->
        vm.reminders(allowed); if (!allowed) vm.notice = "No se concedió el permiso de notificaciones."
    }
    Page {
        Intro("PRIVACIDAD Y PREFERENCIAS", "Configuración", "Los expedientes y documentos se guardan en este dispositivo.")
        Panel("Recordatorios de planificación", "Android decide el momento de envío; no son alarmas exactas.") {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Notificaciones", Modifier.padding(top = 12.dp))
                Switch(checked = vm.reminders, onCheckedChange = { on ->
                    if (on && Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
                        notify.launch(Manifest.permission.POST_NOTIFICATIONS) else vm.reminders(on)
                })
            }
        }
        Panel("Idioma de reconocimiento", "El modelo de español depende del servicio instalado en Android.") {
            Pick("Variante", vm.language, listOf("es-GT", "es-MX", "es-ES", "es-US", "es-419"), { it }) { vm.language(it) }
        }
        Panel("Respaldo y restauración", "Incluye expedientes, lecturas, agenda y PDF. El respaldo no se cifra: guárdelo en un lugar seguro.") {
            Button(onClick = { out.launch("Lectorometro-respaldo.zip") }, enabled = !vm.busy) { Text("Crear respaldo") }
            OutlinedButton(onClick = { input.launch(arrayOf("application/zip", "application/octet-stream")) }, enabled = !vm.busy) { Text("Restaurar respaldo") }
        }
        Panel("Sobre la privacidad", "Sin publicidad ni telemetría. El modo manual y el OCR local no necesitan Internet.") {
            Text("Un proveedor de voz externo solo se usa si lo elige y autoriza en esa sesión. No se guardan grabaciones.")
        }
    }
    confirm?.let { uri -> Confirm("¿Reemplazar los datos locales?", "La restauración sustituye los datos actuales. Conserve primero un respaldo si necesita recuperarlos. Si el archivo no pasa la validación, se conservan los datos actuales.", { confirm = null }) { vm.restoreBackup(uri) } }
}
