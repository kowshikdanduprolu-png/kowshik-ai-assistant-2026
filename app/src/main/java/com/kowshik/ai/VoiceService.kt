package com.kowshik.ai

import android.app.Service
import android.content.Intent
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import android.os.IBinder
import android.os.Handler
import android.os.Looper
import android.net.Uri
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import org.vosk.Model
import org.vosk.Recognizer
import org.vosk.android.StorageService
import org.vosk.android.SpeechService
import org.vosk.android.RecognitionListener
import org.json.JSONObject
import java.io.IOException
import java.util.Locale

class VoiceService : Service(), RecognitionListener {

    companion object {
        const val CHANNEL_ID = "kowshik_voice_channel"
    }

    private var model: Model? = null
    private var recognizer: Recognizer? = null
    private var speechService: SpeechService? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var wakeDetected = false

    private val handler = Handler(Looper.getMainLooper())

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()

        tts = TextToSpeech(this) { status ->
            ttsReady = status == TextToSpeech.SUCCESS

            if (ttsReady) {
                tts?.language = Locale("en", "IN")
                tts?.setSpeechRate(0.95f)
            }
        }
    }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int
    ): Int {

        val notification = Notification.Builder(this, CHANNEL_ID)
            .setContentTitle("KOWSHIK AI is active")
            .setContentText("Listening for Hey Kowshik")
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setOngoing(true)
            .build()

        startForeground(1, notification)
        loadModel()

        return START_STICKY
    }

    private fun loadModel() {
        StorageService.unpack(
            this,
            "vosk-model-small-en-in-0.4",
            "model",
            { loadedModel: Model ->
                model = loadedModel

                try {
                    recognizer = Recognizer(model, 16000.0f)
                    speechService = SpeechService(recognizer, 16000.0f)
                    speechService?.startListening(this)
                } catch (e: Exception) {
                    stopSelf()
                }
            },
            { error: IOException ->
                stopSelf()
            }
        )
    }

    override fun onResult(hypothesis: String) {
        processSpeech(hypothesis)
    }

    override fun onFinalResult(hypothesis: String) {
        processSpeech(hypothesis)
    }

    override fun onPartialResult(hypothesis: String) {}

    override fun onError(exception: Exception) {
        stopSelf()
    }

    override fun onTimeout() {}

    private fun processSpeech(result: String) {
        try {
            val text = JSONObject(result)
                .optString("text")
                .lowercase()
                .trim()

            if (text.isBlank()) return

            if (text.contains("hey kowshik") ||
                text.contains("hey koshik") ||
                text.contains("hey kaushik")) {

                wakeDetected = true

                val remaining = text
                    .replace("hey kowshik", "")
                    .replace("hey koshik", "")
                    .replace("hey kaushik", "")
                    .trim()

                if (remaining.isNotBlank()) {
                    wakeDetected = false
                    handleCommand(remaining)
                } else {
                    speak("Yes, how can I help?")
                }

                return
            }

            if (wakeDetected) {
                wakeDetected = false
                handleCommand(text)
            }

        } catch (e: Exception) {
            // Ignore invalid recognition results
        }
    }

    private fun speak(
        message: String,
        afterSpeak: (() -> Unit)? = null
    ) {
        if (!ttsReady || tts == null) {
            afterSpeak?.invoke()
            return
        }

        speechService?.stop()

        tts?.setOnUtteranceProgressListener(
            object : UtteranceProgressListener() {

                override fun onStart(id: String?) {}

                override fun onDone(id: String?) {
                    handler.post {
                        afterSpeak?.invoke()
                        speechService?.startListening(this@VoiceService)
                    }
                }

                override fun onError(id: String?) {
                    handler.post {
                        afterSpeak?.invoke()
                        speechService?.startListening(this@VoiceService)
                    }
                }
            }
        )

        tts?.speak(
            message,
            TextToSpeech.QUEUE_FLUSH,
            null,
            "kowshik_reply"
        )
    }

    private fun handleCommand(command: String) {

        when {
            command.contains("youtube") -> {
                speak("Opening YouTube") {
                    openApp("com.google.android.youtube")
                }
            }

            command.contains("whatsapp") -> {
                speak("Opening WhatsApp") {
                    openApp("com.whatsapp")
                }
            }

            command.contains("chrome") -> {
                speak("Opening Chrome") {
                    openApp("com.android.chrome")
                }
            }

            command.startsWith("search") ||
            command.startsWith("google") -> {

                val query = command
                    .removePrefix("search for")
                    .removePrefix("search")
                    .removePrefix("google")
                    .trim()

                if (query.isNotBlank()) {
                    speak("Searching Google") {
                        val intent = Intent(
                            Intent.ACTION_VIEW,
                            Uri.parse(
                                "https://www.google.com/search?q=" +
                                Uri.encode(query)
                            )
                        )

                        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        startActivity(intent)
                    }
                }
            }

            command.contains("hello") ||
            command.contains("hi") -> {
                speak("Hello! I am Kowshik AI. How can I help you?")
            }

            else -> {
                speak("Sorry, I did not understand that command.")
            }
        }
    }

    private fun openApp(packageName: String) {
        val intent = packageManager
            .getLaunchIntentForPackage(packageName)

        if (intent != null) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(intent)
        } else {
            speak("Sorry, this application is not installed.")
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "KOWSHIK AI Voice Assistant",
                NotificationManager.IMPORTANCE_LOW
            )

            getSystemService(NotificationManager::class.java)
                .createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        speechService?.stop()
        speechService?.shutdown()
        recognizer?.close()
        model?.close()
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
