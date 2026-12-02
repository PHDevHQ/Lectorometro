package gt.lectorometro.app.platform

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer

interface VoiceProvider {
    fun available(context: Context): Boolean
    fun open(context: Context, locale: String, events: (SpeechEvent) -> Unit): AutoCloseable
}
sealed interface SpeechEvent {
    data class Partial(val text: String) : SpeechEvent
    data class Final(val text: String) : SpeechEvent
    data class Problem(val message: String, val retrying: Boolean) : SpeechEvent
}

class AndroidVoice(private val local: Boolean) : VoiceProvider {
    override fun available(context: Context) = if (local) Build.VERSION.SDK_INT >= 31 && SpeechRecognizer.isOnDeviceRecognitionAvailable(context)
        else SpeechRecognizer.isRecognitionAvailable(context)

    override fun open(context: Context, locale: String, events: (SpeechEvent) -> Unit): AutoCloseable {
        require(available(context)) { "El servicio de voz seleccionado no está disponible." }
        val handler = Handler(Looper.getMainLooper())
        val engine = if (local && Build.VERSION.SDK_INT >= 31) SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
            else SpeechRecognizer.createSpeechRecognizer(context)
        val request = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, locale)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            if (local) putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
        }
        var closed = false
        var delivered = false
        var generation = 0
        var start: () -> Unit = {}
        fun restart() { handler.postDelayed({ if (!closed) start() }, 450) }
        fun Bundle?.first() = this?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
        start = {
            val current = ++generation
            delivered = false
            engine.setRecognitionListener(object : RecognitionListener {
                private fun valid() = !closed && generation == current && !delivered
                override fun onResults(results: Bundle?) {
                    if (!valid()) return
                    delivered = true; events(SpeechEvent.Final(results.first())); restart()
                }
                override fun onPartialResults(results: Bundle?) {
                    if (valid()) events(SpeechEvent.Partial(results.first()))
                }
                override fun onError(error: Int) {
                    if (!valid()) return
                    delivered = true
                    val retry = error in setOf(SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT)
                    val message = when (error) {
                        SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED, SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE -> "El servicio no tiene este modelo de español. Puede continuar de forma manual."
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "No hay permiso de micrófono. Continúe de forma manual."
                        else -> if (retry) "Sin voz detectada; reintentando…" else "El servicio de voz se interrumpió (código $error). Continúe de forma manual."
                    }
                    events(SpeechEvent.Problem(message, retry)); if (retry) restart()
                }
                override fun onReadyForSpeech(params: Bundle?) = Unit
                override fun onBeginningOfSpeech() = Unit
                override fun onRmsChanged(rmsdB: Float) = Unit
                override fun onBufferReceived(buffer: ByteArray?) = Unit
                override fun onEndOfSpeech() = Unit
                override fun onEvent(eventType: Int, params: Bundle?) = Unit
            })
            try { engine.startListening(request) } catch (_: Exception) {
                events(SpeechEvent.Problem("No se pudo iniciar el micrófono. Continúe de forma manual.", false))
            }
        }
        start()
        return AutoCloseable {
            closed = true; handler.removeCallbacksAndMessages(null); engine.cancel(); engine.destroy()
        }
    }
}
