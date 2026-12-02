package gt.lectorometro.app.ui

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import gt.lectorometro.app.SchoolModel
import gt.lectorometro.app.data.*
import gt.lectorometro.core.words
import kotlinx.coroutines.CancellationException

@Composable internal fun Library(vm: SchoolModel, data: Snapshot) {
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    val document = data.documents.find { it.id == selected }
    val launch = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.action("PDF importado en el dispositivo.") { selected = vm.library.import(uri).id }
    }
    if (document != null) key(document.id) { DocumentScreen(vm, document, data.passages.filter { it.documentId == document.id }) { selected = null } }
    else Page {
        Intro("MATERIAL DE LECTURA", "Biblioteca PDF", "Importe documentos, revise sus páginas y prepare fragmentos para evaluar.")
        Button(onClick = { launch.launch(arrayOf("application/pdf")) }, enabled = !vm.busy) { Text("Importar PDF") }
        if (data.documents.isEmpty()) Empty("La biblioteca está vacía. Importe un PDF para comenzar.")
        Pages(data.documents) { d -> Panel(d.title, "${d.pages} páginas · ${data.passages.count { it.documentId == d.id }} fragmentos") {
            TextButton(onClick = { selected = d.id }) { Text("Abrir PDF") }
        } }
    }
}

@Composable private fun DocumentScreen(vm: SchoolModel, doc: Document, passages: List<Passage>, back: () -> Unit) = Page {
    var page by rememberSaveable { mutableIntStateOf(1) }
    var from by rememberSaveable { mutableStateOf("1") }
    var to by rememberSaveable { mutableStateOf("1") }
    var jump by rememberSaveable { mutableStateOf("") }
    var title by rememberSaveable { mutableStateOf(doc.title) }
    var passageTitle by rememberSaveable { mutableStateOf("") }
    var source by remember { mutableStateOf("") }
    var excerpt by remember { mutableStateOf("") }
    var ocr by rememberSaveable { mutableStateOf(false) }
    var deleted by remember { mutableStateOf(false) }
    var removable by remember { mutableStateOf<Passage?>(null) }
    var edit by remember { mutableStateOf<Passage?>(null) }
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var error by remember { mutableStateOf(false) }
    LaunchedEffect(doc.id, page) {
        bitmap = null; error = false
        try { bitmap = vm.library.image(doc, page) } catch (e: CancellationException) { throw e } catch (_: Exception) { error = true }
    }
    TextButton(onClick = back) { Text("Volver a biblioteca") }
    Intro("DOCUMENTO · ${doc.pages} PÁGINAS", doc.title, "La imagen muestra el PDF original; el extractor y el OCR generan texto editable por separado.")
    Panel("Visor", "Página $page de ${doc.pages}") {
        val image = bitmap
        when {
            image != null -> Image(image.asImageBitmap(), "Vista del PDF, página $page", Modifier.fillMaxWidth().heightIn(max = 520.dp), contentScale = ContentScale.Fit)
            error -> Empty("No se pudo representar esta página.")
            else -> LinearProgressIndicator(Modifier.fillMaxWidth())
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = { --page }, enabled = page > 1) { Text("Anterior") }
            TextButton(onClick = { ++page }, enabled = page < doc.pages) { Text("Siguiente") }
        }
        Field(jump, { jump = it }, "Ir a página", number = true, max = 4)
        TextButton(onClick = { jump.toIntOrNull()?.let { page = it; jump = "" } }, enabled = (jump.toIntOrNull() ?: 0) in 1..doc.pages) { Text("Mostrar página") }
    }
    Panel("Extraer texto", "Seleccione de 1 a 12 páginas. El OCR local se usa solo si una página no tiene texto incrustado.") {
        TextButton(onClick = { from = page.toString(); to = from }) { Text("Usar la página visible") }
        Field(from, { from = it }, "Desde la página", number = true, max = 4)
        Field(to, { to = it }, "Hasta la página", number = true, max = 4)
        Row { Checkbox(ocr, { ocr = it }); Text("Aplicar OCR a páginas escaneadas", Modifier.padding(top = 12.dp)) }
        Button(onClick = { vm.action {
            source = vm.library.text(doc, from.toInt(), to.toInt(), ocr)
            excerpt = source.take(12000)
            if (source.isBlank()) vm.notice = "No se obtuvo texto. Pruebe el OCR o escriba el fragmento."
        } }, enabled = !vm.busy && validRange(from, to, doc.pages)) { Text("Extraer texto") }
        if (source.isNotBlank()) {
            Text("Mantenga pulsado el texto para copiar un fragmento al campo editable.", style = MaterialTheme.typography.labelMedium)
            SelectionContainer { Text(source.take(24000)) }
        }
    }
    val count = remember(excerpt) { words(excerpt).size }
    Panel(if (edit == null) "Preparar fragmento" else "Editar fragmento", "Ajuste el texto a la lectura exacta. Máximo 500 palabras.") {
        Field(passageTitle, { passageTitle = it }, "Título del fragmento")
        Field(excerpt, { excerpt = it }, "Texto que se leerá", single = false, max = 12000)
        Text("$count palabras")
        if (edit != null) TextButton(onClick = { edit = null; passageTitle = ""; excerpt = "" }) { Text("Cancelar edición") }
        Button(onClick = { vm.action("Fragmento guardado.") {
            vm.repo.dao.savePassage(Passage(edit?.id ?: newId(), doc.id, passageTitle.trim(), excerpt.trim(), from.toInt(), to.toInt())); edit = null; passageTitle = ""; excerpt = ""
        } }, enabled = !vm.busy && count in 1..500 && passageTitle.isNotBlank() && validRange(from, to, doc.pages)) { Text("Guardar fragmento") }
    }
    if (passages.isNotEmpty()) Panel("Fragmentos guardados") { Pages(passages, 8) { p ->
        Text("${p.title} · pp. ${p.pageStart}–${p.pageEnd}")
        Row { TextButton(onClick = { edit = p; passageTitle = p.title; excerpt = p.text; from = p.pageStart.toString(); to = p.pageEnd.toString(); vm.notice = "Edite el fragmento en el formulario de arriba." }) { Text("Editar") }
            TextButton(onClick = { removable = p }) { Text("Eliminar") } }
    } }
    Panel("Organizar documento") {
        Field(title, { title = it }, "Nombre en biblioteca")
        OutlinedButton(onClick = { vm.action("Título actualizado.") { vm.repo.dao.renameDocument(doc.id, title.trim()) } }, enabled = title.isNotBlank() && title.trim() != doc.title && !vm.busy) { Text("Renombrar PDF") }
        TextButton(onClick = { deleted = true }) { Text("Eliminar PDF", color = MaterialTheme.colorScheme.error) }
    }
    if (deleted) Confirm("¿Eliminar PDF?", "Se borrará su copia local y sus fragmentos. Se conservarán las evaluaciones y el texto usado en el historial.", { deleted = false }) {
        vm.action("PDF eliminado.") { vm.repo.deleteDocument(doc.id); back() }
    }
    removable?.let { p -> Confirm("¿Eliminar fragmento?", "Las evaluaciones guardadas no cambiarán.", { removable = null }) { vm.action("Fragmento eliminado.") { vm.repo.dao.deletePassage(p) } } }
}
private fun validRange(a: String, b: String, pages: Int): Boolean {
    val first = a.toIntOrNull() ?: return false
    val last = b.toIntOrNull() ?: return false
    return first in 1..pages && last in first..pages && last - first < 12
}
