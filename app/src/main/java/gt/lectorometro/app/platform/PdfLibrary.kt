package gt.lectorometro.app.platform

import android.content.Context
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import androidx.core.graphics.createBitmap
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import gt.lectorometro.app.data.Document
import gt.lectorometro.app.data.Repository
import gt.lectorometro.app.data.newId
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.roundToInt

fun Context.fileName(uri: Uri): String = contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
    if (it.moveToFirst()) it.getString(0) else null
} ?: "documento"

class PdfLibrary(private val context: Context, private val repo: Repository) {
    private fun temp() = File.createTempFile("lectura-", ".pdf", context.cacheDir)
    suspend fun import(uri: Uri) = withContext(Dispatchers.IO) {
        val file = temp()
        try {
            requireNotNull(context.contentResolver.openInputStream(uri)).use { input ->
                file.outputStream().use { output ->
                    val buffer = ByteArray(8192)
                    var total = 0
                    while (true) {
                        val n = input.read(buffer)
                        if (n == -1) break
                        total += n
                        require(total <= 32 * 1024 * 1024) { "Límite de PDF: 32 MiB." }
                        output.write(buffer, 0, n)
                    }
                }
            }
            val pages = PDDocument.load(file, com.tom_roush.pdfbox.io.MemoryUsageSetting.setupTempFileOnly().setTempDir(context.cacheDir)).use { d ->
                require(!d.isEncrypted && d.numberOfPages in 1..1500) { "PDF cifrado, vacío o de más de 1 500 páginas." }
                d.numberOfPages
            }
            val name = context.fileName(uri).take(240)
            val doc = Document(newId(), name.substringBeforeLast('.').ifBlank { "PDF sin título" }, name, pages)
            repo.saveDocument(doc, file)
            doc
        } finally { file.delete() }
    }
    private suspend fun <T> open(doc: Document, block: suspend (File) -> T): T = withContext(Dispatchers.IO) {
        val file = temp()
        try { repo.copyDocument(doc.id, file); block(file) } finally { file.delete() }
    }
    private fun raster(file: File, pageNumber: Int, edge: Int): Bitmap = PdfRenderer(ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)).use { renderer ->
        renderer.openPage(pageNumber - 1).use { page ->
            val scale = edge.toFloat() / maxOf(page.width, page.height)
            createBitmap((page.width * scale).roundToInt().coerceAtLeast(1), (page.height * scale).roundToInt().coerceAtLeast(1), Bitmap.Config.ARGB_8888).apply {
                eraseColor(android.graphics.Color.WHITE)
                page.render(this, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            }
        }
    }
    suspend fun image(doc: Document, page: Int): Bitmap = open(doc) { raster(it, page, 1200) }
    suspend fun text(doc: Document, from: Int, to: Int, useOcr: Boolean): String = open(doc) { file ->
        require(from in 1..doc.pages && to in from..doc.pages && to - from < 12) { "Seleccione entre 1 y 12 páginas válidas." }
        val extracted = PDDocument.load(file, com.tom_roush.pdfbox.io.MemoryUsageSetting.setupTempFileOnly().setTempDir(context.cacheDir)).use { d ->
            (from..to).map { page -> PDFTextStripper().apply { startPage = page; endPage = page; sortByPosition = true }.getText(d).trim() }
        }
        extracted.mapIndexed { i, embedded ->
            if (!useOcr || embedded.any(Char::isLetterOrDigit)) embedded
            else ocr(raster(file, from + i, 2200)).trim()
        }.joinToString("\n\n").trim().take(200_000)
    }
    private suspend fun ocr(bitmap: Bitmap): String = suspendCancellableCoroutine { continuation ->
        val client = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        client.process(InputImage.fromBitmap(bitmap, 0)).addOnCompleteListener { task ->
            try {
                if (continuation.isActive) {
                    if (task.isSuccessful) continuation.resume(task.result.text)
                    else continuation.resumeWithException(task.exception ?: IllegalStateException("No fue posible aplicar OCR."))
                }
            } finally { client.close(); bitmap.recycle() }
        }
    }
}
