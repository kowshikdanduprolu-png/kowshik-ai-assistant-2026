package com.kowshik.ai

import android.app.Activity
import android.os.Bundle
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.speech.RecognizerIntent
import android.graphics.Color
import android.view.Gravity
import android.widget.*
import android.view.ViewGroup
import android.net.Uri

class MainActivity : Activity() {

    private lateinit var resultText: TextView
    private val REQUEST_MIC = 101
    private val REQUEST_SPEECH = 102
    private var selectedLanguage = "en-IN"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this)
        layout.orientation = LinearLayout.VERTICAL
        layout.gravity = Gravity.CENTER
        layout.setPadding(30, 30, 30, 30)
        layout.setBackgroundColor(Color.rgb(16, 29, 58))

        val title = TextView(this)
        title.text = "KOWSHIK AI"
        title.textSize = 34f
        title.setTextColor(Color.WHITE)
        title.gravity = Gravity.CENTER

        val subtitle = TextView(this)
        subtitle.text = "Your Personal AI Assistant"
        subtitle.textSize = 18f
        subtitle.setTextColor(Color.LTGRAY)
        subtitle.gravity = Gravity.CENTER

        resultText = TextView(this)
        resultText.text = "Hello! What can I do for you?"
        resultText.textSize = 20f
        resultText.setTextColor(Color.WHITE)
        resultText.gravity = Gravity.CENTER
        resultText.setPadding(10, 40, 10, 40)

        val englishButton = Button(this)
        englishButton.text = "🎙 Speak English"
        englishButton.setOnClickListener {
            selectedLanguage = "en-IN"
            startListening()
        }

        val teluguButton = Button(this)
        teluguButton.text = "🎙 తెలుగులో మాట్లాడండి"
        teluguButton.setOnClickListener {
            selectedLanguage = "te-IN"
            startListening()
        }

        layout.addView(title)
        layout.addView(subtitle)
        layout.addView(resultText)
        layout.addView(englishButton)
        layout.addView(teluguButton)

        setContentView(layout)
    }

    private fun startListening() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(
                arrayOf(Manifest.permission.RECORD_AUDIO),
                REQUEST_MIC
            )
            return
        }

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
        intent.putExtra(
            RecognizerIntent.EXTRA_LANGUAGE_MODEL,
            RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
        )
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, selectedLanguage)
        intent.putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to KOWSHIK AI")

        try {
            startActivityForResult(intent, REQUEST_SPEECH)
        } catch (e: Exception) {
            resultText.text = "Speech recognition unavailable."
        }
    }

    private fun openApp(packageName: String, appName: String) {
        val launchIntent = packageManager.getLaunchIntentForPackage(packageName)

        if (launchIntent != null) {
            resultText.text = "Opening $appName..."
            startActivity(launchIntent)
        } else {
            resultText.text = "$appName is not installed."
        }
    }

    private fun handleCommand(command: String) {
        val text = command.lowercase()

        when {
            text.contains("youtube") ->
                openApp("com.google.android.youtube", "YouTube")

            text.contains("whatsapp") ->
                openApp("com.whatsapp", "WhatsApp")

            text.contains("chrome") ->
                openApp("com.android.chrome", "Chrome")

            text.contains("google") || text.contains("search") -> {
                val query = text
                    .replace("search for", "")
                    .replace("search", "")
                    .replace("google", "")
                    .trim()

                val intent = Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("https://www.google.com/search?q=" +
                        Uri.encode(query))
                )
                startActivity(intent)
            }

            else -> resultText.text =
                "I heard: $command. I don't know that command yet."
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(
            requestCode, permissions, grantResults
        )

        if (requestCode == REQUEST_MIC &&
            grantResults.isNotEmpty() &&
            grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            startListening()
        }
    }

    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == REQUEST_SPEECH && resultCode == RESULT_OK) {
            val results = data?.getStringArrayListExtra(
                RecognizerIntent.EXTRA_RESULTS
            )

            val command = results?.firstOrNull()

            if (command != null) {
                resultText.text = "You said: $command"
                handleCommand(command)
            }
        }
    }
}
