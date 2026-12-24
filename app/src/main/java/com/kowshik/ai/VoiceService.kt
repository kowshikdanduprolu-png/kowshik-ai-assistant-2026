package com.kowshik.ai

import android.app.Service
import android.content.Intent
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import android.os.IBinder
import android.net.Uri
import org.vosk.Model
import org.vosk.Recognizer
import org.vosk.android.StorageService
import org.vosk.android.SpeechService
import org.vosk.android.RecognitionListener
import org.json.JSONObject
import java.io.IOException

class VoiceService : Service(), RecognitionListener {

    companion object {
        const val CHANNEL_ID = "kowshik_voice_channel"
    }

    private var model: Model? = null
    private var recognizer: Recognizer? = null
    private var speechService: SpeechService? = null
    private var wakeDetected = false

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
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
                    handleCommand(remaining)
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

    private fun handleCommand(command: String) {
        when {
            command.contains("youtube") ->
                openApp("com.google.android.youtube")

            command.contains("whatsapp") ->
                openApp("com.whatsapp")

            command.contains("chrome") ->
                openApp("com.android.chrome")

            command.startsWith("search") ||
            command.startsWith("google") -> {

                val query = command
                    .removePrefix("search for")
                    .removePrefix("search")
                    .removePrefix("google")
                    .trim()

                if (query.isNotBlank()) {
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
    }

    private fun openApp(packageName: String) {
        val intent = packageManager
            .getLaunchIntentForPackage(packageName)

        if (intent != null) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(intent)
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
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
