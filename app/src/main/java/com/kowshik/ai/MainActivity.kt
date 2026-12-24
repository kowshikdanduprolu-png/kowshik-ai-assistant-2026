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
        resultText.text = "Hello! How can I help you?"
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
        layout.addView(
            englishButton,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )
        layout.addView(
            teluguButton,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )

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

        openSpeechRecognition()
    }

    private fun openSpeechRecognition() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
        intent.putExtra(
            RecognizerIntent.EXTRA_LANGUAGE_MODEL,
            RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
        )
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, selectedLanguage)
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, selectedLanguage)
        intent.putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to KOWSHIK AI")

        try {
            startActivityForResult(intent, REQUEST_SPEECH)
        } catch (e: Exception) {
            resultText.text = "Speech recognition is unavailable."
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)

        if (requestCode == REQUEST_MIC &&
            grantResults.isNotEmpty() &&
            grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            openSpeechRecognition()
        } else if (requestCode == REQUEST_MIC) {
            resultText.text = "Microphone permission is needed."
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

            resultText.text = results?.firstOrNull()
                ?: "I couldn't understand. Please try again."
        }
    }
}
