package com.ghazal.app

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer

/** Thin wrapper over the phone's own speech recogniser. Asks for offline first. */
class Mic(private val ctx: Context) {

    private var rec: SpeechRecognizer? = null

    var onText: ((String) -> Unit)? = null
    var onFail: ((Int) -> Unit)? = null

    /** true when this phone can recognise speech without a connection at all */
    fun onDeviceAvailable(): Boolean =
        Build.VERSION.SDK_INT >= 31 && SpeechRecognizer.isOnDeviceRecognitionAvailable(ctx)

    fun start() {
        stop()
        if (!SpeechRecognizer.isRecognitionAvailable(ctx)) {
            onFail?.invoke(ERR_NO_ENGINE)
            return
        }
        val r = SpeechRecognizer.createSpeechRecognizer(ctx)
        rec = r
        r.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
            override fun onError(error: Int) {
                onFail?.invoke(error)
            }

            override fun onResults(results: Bundle?) {
                val list = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                onText?.invoke(list?.firstOrNull() ?: "")
            }
        })
        val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-US")
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "en-US")
        i.putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, "en-US")
        i.putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
        i.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        i.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
        i.putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, ctx.packageName)
        try {
            r.startListening(i)
        } catch (e: Exception) {
            onFail?.invoke(ERR_NO_ENGINE)
        }
    }

    fun stop() {
        try {
            rec?.stopListening()
        } catch (_: Exception) {
        }
        try {
            rec?.destroy()
        } catch (_: Exception) {
        }
        rec = null
    }

    companion object {
        const val ERR_NO_ENGINE = -1
        const val ERR_NETWORK = SpeechRecognizer.ERROR_NETWORK
        const val ERR_NO_MATCH = SpeechRecognizer.ERROR_NO_MATCH
        const val ERR_TIMEOUT = SpeechRecognizer.ERROR_SPEECH_TIMEOUT
        const val ERR_PERMISSION = SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS
    }
}
