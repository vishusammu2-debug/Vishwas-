package com.example.voice

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.util.Log
import android.view.KeyEvent
import com.example.i18n.IndianLanguageOption
import com.example.i18n.NuetronLanguages
import java.util.Locale

private const val TAG = "VoiceAutomation"

sealed interface VoiceCommandResult {
    data class Executed(val summary: String) : VoiceCommandResult
    data class NeedsCallConfirmation(val phoneNumber: String) : VoiceCommandResult
    data class LanguageSwitched(val language: IndianLanguageOption) : VoiceCommandResult
    data class ReminderCreated(val title: String, val timeLabel: String) : VoiceCommandResult
    data class ForwardToAi(val prompt: String) : VoiceCommandResult
}

class NuetronVoiceEngine(private val context: Context) {
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var speechRecognizer: SpeechRecognizer? = null

    fun initTts(onReady: () -> Unit = {}) {
        if (tts != null) {
            onReady()
            return
        }
        tts = TextToSpeech(context.applicationContext) { status ->
            ttsReady = (status == TextToSpeech.SUCCESS)
            if (ttsReady) {
                onReady()
            } else {
                Log.w(TAG, "TextToSpeech init failed with status=$status")
            }
        }
    }

    fun speak(
        text: String,
        languageCode: String,
        preferMaleVoice: Boolean,
        onStart: () -> Unit = {},
        onDone: () -> Unit = {}
    ) {
        val engine = tts ?: run {
            initTts { speak(text, languageCode, preferMaleVoice, onStart, onDone) }
            return
        }
        if (!ttsReady || text.isBlank()) {
            onDone()
            return
        }

        val locale = NuetronLanguages.localeFor(languageCode)
        val langResult = engine.setLanguage(locale)
        if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
            engine.setLanguage(Locale.forLanguageTag("en-IN"))
        }

        // Select male voice if supported by the device TTS engine, and tune pitch naturally
        if (preferMaleVoice) {
            val maleCandidate = engine.voices?.firstOrNull { v ->
                v.locale.language == locale.language &&
                    (v.name.contains("male", ignoreCase = true) ||
                        v.name.contains("-m-", ignoreCase = true) ||
                        v.name.endsWith("m", ignoreCase = true))
            }
            if (maleCandidate != null) {
                engine.voice = maleCandidate
                engine.setPitch(0.92f)
            } else {
                engine.setPitch(0.84f)
            }
        } else {
            engine.setPitch(1.04f)
        }

        engine.setSpeechRate(1.0f)
        onStart()
        val utteranceId = "nuetron_${System.currentTimeMillis()}"
        engine.setOnUtteranceProgressListener(object : android.speech.tts.UtteranceProgressListener() {
            override fun onStart(id: String?) {}
            override fun onDone(id: String?) { onDone() }
            @Deprecated("Deprecated in Java")
            override fun onError(id: String?) { onDone() }
        })
        engine.speak(text.take(3500), TextToSpeech.QUEUE_FLUSH, null, utteranceId)
    }

    fun stopSpeaking() {
        tts?.stop()
    }

    fun startListening(
        languageCode: String,
        onPartial: (String) -> Unit,
        onResult: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            onError("Speech recognition service is not available on this device.")
            return
        }

        speechRecognizer?.destroy()
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
            setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {}
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {}
                override fun onError(error: Int) {
                    val msg = when (error) {
                        SpeechRecognizer.ERROR_AUDIO -> "Audio recording error."
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission required."
                        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Speech network unavailable."
                        SpeechRecognizer.ERROR_NO_MATCH -> "Could not hear clear speech. Please try again."
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Listening timed out."
                        else -> "Speech recognizer error ($error)."
                    }
                    onError(msg)
                }

                override fun onResults(results: Bundle?) {
                    val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                    if (text.isBlank()) onError("No speech detected.") else onResult(text)
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val text = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                    if (text.isNotBlank()) onPartial(text)
                }

                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
        }

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageCode)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        speechRecognizer?.startListening(intent)
    }

    fun stopListening() {
        speechRecognizer?.stopListening()
    }

    fun release() {
        speechRecognizer?.destroy()
        speechRecognizer = null
        tts?.stop()
        tts?.shutdown()
        tts = null
    }
}

object VoiceCommandRouter {

    fun route(context: Context, rawInput: String): VoiceCommandResult {
        val cleaned = rawInput
            .replace(Regex("(?i)^hey\\s+nuetron[,:\\s]*"), "")
            .trim()
        val lower = cleaned.lowercase()

        // 1. Voice-based language switching
        NuetronLanguages.detectVoiceLanguageSwitch(cleaned)?.let { lang ->
            return VoiceCommandResult.LanguageSwitched(lang)
        }

        // 2. Return to home screen
        if (lower == "go home" || lower == "home screen" || lower == "open home") {
            val homeIntent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_HOME)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(homeIntent)
            return VoiceCommandResult.Executed("Returned to Android Home screen.")
        }

        // 3. Open Android settings
        if (lower.contains("wifi settings") || lower.contains("wi-fi settings")) {
            launchSafe(context, Intent(Settings.ACTION_WIFI_SETTINGS))
            return VoiceCommandResult.Executed("Opened Wi-Fi Settings.")
        }
        if (lower.contains("bluetooth settings")) {
            launchSafe(context, Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
            return VoiceCommandResult.Executed("Opened Bluetooth Settings.")
        }
        if (lower.contains("display settings") || lower.contains("brightness settings")) {
            launchSafe(context, Intent(Settings.ACTION_DISPLAY_SETTINGS))
            return VoiceCommandResult.Executed("Opened Display Settings.")
        }
        if (lower == "open settings" || lower == "android settings" || lower == "device settings") {
            launchSafe(context, Intent(Settings.ACTION_SETTINGS))
            return VoiceCommandResult.Executed("Opened Android Device Settings.")
        }

        // 4. Media playback controls
        when {
            lower.contains("pause music") || lower.contains("play music") || lower.contains("play pause media") -> {
                dispatchMediaKey(context, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
                return VoiceCommandResult.Executed("Sent Play/Pause media command.")
            }
            lower.contains("next track") || lower.contains("next song") -> {
                dispatchMediaKey(context, KeyEvent.KEYCODE_MEDIA_NEXT)
                return VoiceCommandResult.Executed("Skipped to next media track.")
            }
            lower.contains("previous track") || lower.contains("previous song") -> {
                dispatchMediaKey(context, KeyEvent.KEYCODE_MEDIA_PREVIOUS)
                return VoiceCommandResult.Executed("Returned to previous media track.")
            }
        }

        // 5. Web search
        if (lower.startsWith("search web for ") || lower.startsWith("google ")) {
            val query = cleaned.replaceFirst(Regex("(?i)^(search web for|google)\\s+"), "").trim()
            if (query.isNotBlank()) {
                val webIntent = Intent(Intent.ACTION_WEB_SEARCH).apply {
                    putExtra("query", query)
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                val fallback = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=${Uri.encode(query)}")).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                try {
                    context.startActivity(webIntent)
                } catch (_: Exception) {
                    context.startActivity(fallback)
                }
                return VoiceCommandResult.Executed("Opened web search for \"$query\".")
            }
        }

        // 6. Phone call (ALWAYS requires confirmation before opening dialer)
        if (lower.startsWith("call ")) {
            val target = cleaned.substringAfter(" ").trim()
            val digits = target.filter { it.isDigit() || it == '+' }
            if (digits.length >= 3) {
                return VoiceCommandResult.NeedsCallConfirmation(digits)
            }
        }

        // 7. Set reminder
        if (lower.startsWith("remind me to ") || lower.startsWith("set reminder ")) {
            val body = cleaned.replaceFirst(Regex("(?i)^(remind me to|set reminder)\\s+"), "").trim()
            if (body.isNotBlank()) {
                return VoiceCommandResult.ReminderCreated(body, "Saved via Voice")
            }
        }

        // 8. Open installed app
        if (lower.startsWith("open ")) {
            val appQuery = cleaned.substringAfter(" ").trim()
            if (appQuery.isNotBlank() && launchInstalledApp(context, appQuery)) {
                return VoiceCommandResult.Executed("Launched $appQuery.")
            }
        }

        return VoiceCommandResult.ForwardToAi(cleaned.ifBlank { rawInput })
    }

    fun openDialer(context: Context, phoneNumber: String) {
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(phoneNumber)}")).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(intent)
    }

    private fun launchSafe(context: Context, intent: Intent) {
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
        context.startActivity(intent)
    }

    private fun dispatchMediaKey(context: Context, keyCode: Int) {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
        am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
    }

    private fun launchInstalledApp(context: Context, appQuery: String): Boolean {
        val pm = context.packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN, null).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps = pm.queryIntentActivities(mainIntent, PackageManager.MATCH_ALL)
        val target = apps.firstOrNull { resolveInfo ->
            val label = resolveInfo.loadLabel(pm).toString()
            label.equals(appQuery, ignoreCase = true) || label.contains(appQuery, ignoreCase = true)
        } ?: return false

        val launchIntent = pm.getLaunchIntentForPackage(target.activityInfo.packageName) ?: return false
        launchIntent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
        context.startActivity(launchIntent)
        return true
    }
}
