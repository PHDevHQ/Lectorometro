package gt.lectorometro.app.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import gt.lectorometro.app.SchoolModel
import gt.lectorometro.app.data.*
import gt.lectorometro.app.platform.dateOf
import gt.lectorometro.core.*

@Composable internal fun Students(vm: SchoolModel, data: Snapshot, assess: (String) -> Unit) {
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    var editing by rememberSaveable { mutableStateOf(false) }
    var archiveConfirm by remember { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var group by rememberSaveable { mutableStateOf("Todos") }
    var grade by rememberSaveable { mutableStateOf("Todos") }
    var section by rememberSaveable { mutableStateOf("Todas") }
    var archived by rememberSaveable { mutableStateOf(false) }
    val student = data.students.find { it.key == selected }
    val import = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { it?.let(vm::read) }
    val table = vm.table
    when {
        table != null -> ImportStudents(vm, data, table)
        editing -> EditStudent(vm, student) { editing = false }
        student != null -> Page {
            TextButton(onClick = { selected = null }) { Text("Volver a estudiantes") }
            Intro("EXPEDIENTE · ${student.key}", student.name, listOf(student.grade, student.section, student.groupName).filter(String::isNotBlank).joinToString(" · ").ifBlank { "Sin grado, sección ni grupo asignados" })
            if (student.archived) Empty("Este expediente está archivado. Su historial se conserva.")
            if (student.notes.isNotBlank()) Text(student.notes)
            if (!student.archived) Button(onClick = { assess(student.key) }) { Text("Evaluar estudiante") }
            OutlinedButton(onClick = { editing = true }) { Text("Editar ficha") }
            TextButton(onClick = { archiveConfirm = true }) { Text(if (student.archived) "Reactivar estudiante" else "Archivar estudiante") }
            History(data.evaluations.filter { it.studentKey == student.key })
        }
        else -> Page {
            Intro("GESTIÓN DEL AULA", "Estudiantes", "Registre, importe y consulte los expedientes por clave permanente.")
            Button(onClick = { selected = null; editing = true }) { Text("Registrar estudiante") }
            OutlinedButton(onClick = { import.launch(arrayOf("text/*", "application/vnd.ms-excel", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", "application/octet-stream")) }, enabled = !vm.busy) { Text("Importar CSV / XLSX / XLS") }
            Field(query, { query = it }, "Buscar por nombre o clave")
            Pick("Grupo", group, listOf("Todos") + data.students.map { it.groupName }.filter(String::isNotBlank).distinct().sorted(), { it }) { group = it }
            Pick("Grado", grade, listOf("Todos") + data.students.map { it.grade }.filter(String::isNotBlank).distinct().sorted(), { it }) { grade = it }
            Pick("Sección", section, listOf("Todas") + data.students.map { it.section }.filter(String::isNotBlank).distinct().sorted(), { it }) { section = it }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(!archived, { archived = false }, { Text("Activos") }); FilterChip(archived, { archived = true }, { Text("Archivados") })
            }
            val matches = data.students.filter { s -> s.archived == archived && (group == "Todos" || group == s.groupName) && (grade == "Todos" || grade == s.grade) && (section == "Todas" || section == s.section) && normalized("${s.name} ${s.key}").contains(normalized(query.trim())) }
            if (matches.isEmpty()) Empty("No hay estudiantes para esta búsqueda.")
            Pages(matches) { s -> Panel(s.name, "${s.key} · ${s.groupName.ifBlank { "Sin grupo" }}") {
                TextButton(onClick = { selected = s.key }) { Text("Abrir expediente") }
            } }
        }
    }
    if (archiveConfirm && student != null) Confirm(if (student.archived) "¿Reactivar estudiante?" else "¿Archivar estudiante?", "El expediente y todas sus evaluaciones se conservan.", { archiveConfirm = false }) {
        vm.action("Estado actualizado.") { vm.repo.saveStudents(listOf(student.asRow()), !student.archived); vm.repo.expandPlans(vm.today) }
    }
}

@Composable private fun EditStudent(vm: SchoolModel, student: Student?, back: () -> Unit) = Page {
    var id by rememberSaveable { mutableStateOf(student?.key.orEmpty()) }
    var first by rememberSaveable { mutableStateOf(student?.first.orEmpty()) }
    var last by rememberSaveable { mutableStateOf(student?.last.orEmpty()) }
    var grade by rememberSaveable { mutableStateOf(student?.grade.orEmpty()) }
    var section by rememberSaveable { mutableStateOf(student?.section.orEmpty()) }
    var group by rememberSaveable { mutableStateOf(student?.groupName.orEmpty()) }
    var notes by rememberSaveable { mutableStateOf(student?.notes.orEmpty()) }
    TextButton(onClick = back) { Text("Cancelar edición") }
    Intro("ESTUDIANTES", if (student == null) "Nuevo estudiante" else "Editar ficha", "La clave identifica el expediente y no puede modificarse después del registro.")
    Field(id, { id = it }, "Clave única *", enabled = student == null, max = 80)
    Field(first, { first = it }, "Nombres *", max = 160)
    Field(last, { last = it }, "Apellidos *", max = 160)
    Field(grade, { grade = it }, "Grado", max = 100); Field(section, { section = it }, "Sección", max = 100); Field(group, { group = it }, "Grupo", max = 100)
    Field(notes, { notes = it }, "Observaciones", single = false)
    Button(onClick = {
        vm.action("Estudiante guardado.") {
            val record = Student(canonicalKey(id), first, last, grade, section, group, notes)
            if (student == null) vm.repo.register(record) else vm.repo.saveStudents(listOf(record.asRow()))
            vm.repo.expandPlans(vm.today); back()
        }
    }, enabled = !vm.busy && listOf(id,first,last).none(String::isBlank)) { Text("Guardar estudiante") }
}

@Composable private fun ImportStudents(vm: SchoolModel, data: Snapshot, table: Tabular) = Page {
    val detected = remember(table) { detectHeader(table) }
    var header by remember(table) { mutableStateOf(detected.isNotEmpty()) }
    var mapping by remember(table) { mutableStateOf(detected) }
    var update by remember { mutableStateOf(true) }
    val known = remember(data.students) { data.students.map { it.key }.toSet() }
    val check = remember(table, mapping, header, known) { preview(table, mapping, header, known) }
    Intro("IMPORTACIÓN", "Revisar listado", "Mapee las columnas y corrija las filas inválidas antes de confirmar.")
    Row { Checkbox(header, { header = it }); Text("La primera fila contiene encabezados", Modifier.padding(top = 12.dp)) }
    Column.entries.forEach { c ->
        Pick(c.title, mapping[c] ?: -1, listOf(-1) + (0 until table.width), { index ->
            if (index == -1) "Sin asignar" else "Columna ${index + 1}${if (header) ": ${table.rows.firstOrNull()?.getOrNull(index).orEmpty().take(70)}" else ""}"
        }) { index -> mapping = if (index == -1) mapping - c else mapping + (c to index) }
    }
    Panel("Vista previa", "${check.records.size} válidos · ${check.updates} ya existen · ${check.errors.size} incidencias") {
        table.rows.drop(if (header) 1 else 0).take(2).forEach { Text(it.take(8).joinToString(" | ") { cell -> cell.take(45) }) }
        check.records.take(5).forEach { Text("${it.key} · ${it.first} ${it.last}") }
        check.errors.take(10).forEach { Text(it, color = MaterialTheme.colorScheme.error) }
    }
    Row { Checkbox(update, { update = it }); Text("Actualizar claves existentes (sin borrar historial)", Modifier.padding(top = 12.dp)) }
    TextButton(onClick = { vm.table = null }) { Text("Cancelar importación") }
    Button(onClick = { vm.action("Listado importado.") {
        vm.repo.saveStudents(check.records, updates = update); vm.repo.expandPlans(vm.today); vm.table = null
    } }, enabled = !vm.busy && check.errors.isEmpty() && (check.records.size - (if (update) 0 else check.updates)) > 0) { Text("Confirmar importación") }
}

@Composable private fun History(evaluations: List<Evaluation>) {
    var detail by remember { mutableStateOf<Evaluation?>(null) }
    Panel("Evolución de la fluidez", "WCPM por evaluación · hasta las últimas 12 mediciones") {
        if (evaluations.isEmpty()) Text("Aún no hay evaluaciones guardadas.", color = Muted)
        else {
            val points = evaluations.take(12).reversed().map { it.wcpm }
            val max = points.maxOrNull()?.coerceAtLeast(1.0) ?: 1.0
            Canvas(Modifier.fillMaxWidth().height(104.dp).semantics { contentDescription = "Gráfica WCPM en orden cronológico: ${points.joinToString { dec(it) }}" }) {
                val pad = 7.dp.toPx()
                for (j in 0..3) { val y = pad + (size.height - pad*2) * j / 3; drawLine(Mist, Offset(0f,y), Offset(size.width,y), 1.dp.toPx()) }
                val coords = points.mapIndexed { i,n -> Offset(if (points.size == 1) size.width/2 else pad + (size.width-pad*2)*i/(points.size-1), size.height-pad-(size.height-pad*2)*(n/max).toFloat()) }
                coords.zipWithNext().forEach { (a,b) -> drawLine(Pine, a,b, 2.dp.toPx()) }
                coords.forEach { drawCircle(Pine, 4.dp.toPx(), it) }
            }
            Text("Última: ${dec(points.last())} WCPM${if (points.size > 1) " · Variación: ${dec(points.last() - points[points.lastIndex-1])}" else ""}", fontWeight = FontWeight.SemiBold)
        }
    }
    Pages(evaluations, 10) { e -> Panel(niceDate(dateOf(e.createdAt)), "${e.documentTitle} · ${e.passageTitle}") {
        Text("${dec(e.ppm)} PPM · ${dec(e.wcpm)} WCPM · ${e.errors} errores")
        TextButton(onClick = { detail = e }) { Text("Ver evaluación") }
    } }
    detail?.let { e -> AlertDialog(onDismissRequest = { detail = null }, title = { Text("Evaluación · ${niceDate(dateOf(e.createdAt))}") }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(e.documentTitle); Text("Configurado: ${e.configuredSeconds} s · efectivo: ${dec(e.elapsedMs / 1000.0)} s")
            Text("${e.attempted} intentadas · ${e.correct} correctas · ${e.errors} errores")
            Text("${dec(e.ppm)} PPM · ${dec(e.wcpm)} WCPM")
            Text(e.notes.take(400).ifBlank { "Sin observaciones" })
        }
    }, confirmButton = { TextButton(onClick = { detail = null }) { Text("Cerrar") } }) }
}
