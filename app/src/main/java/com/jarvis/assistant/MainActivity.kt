package com.jarvis.assistant

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity(), TextToSpeech.OnInitListener {
    private var speech: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private lateinit var status: TextView
    private lateinit var transcript: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = 0xFF050C19.toInt()
        window.navigationBarColor = 0xFF050C19.toInt()
        tts = TextToSpeech(this, this)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(28, 40, 28, 40)
            setBackgroundColor(0xFF050C19.toInt())
        }
        root.addView(TextView(this).apply {
            text = "J.A.R.V.I.S."
            textSize = 36f
            gravity = Gravity.CENTER
            setTextColor(0xFF69BEFF.toInt())
        })
        root.addView(TextView(this).apply {
            text = "YOUR PERSONAL AI SYSTEM"
            textSize = 12f
            gravity = Gravity.CENTER
            setTextColor(0xFFB7C7D9.toInt())
        })
        status = TextView(this).apply {
            text = "Ready when you are"
            textSize = 19f
            gravity = Gravity.CENTER
            setTextColor(-1)
            setPadding(0, 48, 0, 18)
        }
        transcript = TextView(this).apply {
            text = "Tap the button and speak"
            textSize = 15f
            gravity = Gravity.CENTER
            setTextColor(0xFFD0D8E2.toInt())
            setPadding(0, 0, 0, 30)
        }
        val listen = Button(this).apply {
            text = "TAP TO TALK"
            setOnClickListener { listenNow() }
        }
        root.addView(status)
        root.addView(transcript)
        root.addView(listen)
        root.addView(TextView(this).apply {
            text = "Version 0.1 • Tap-to-talk foundation"
            textSize = 12f
            gravity = Gravity.CENTER
            setTextColor(0xFF8292A6.toInt())
            setPadding(0, 28, 0, 0)
        })
        setContentView(root)

        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 10)
        }
        if (SpeechRecognizer.isRecognitionAvailable(this)) {
            speech = SpeechRecognizer.createSpeechRecognizer(this)
            speech?.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) { status.text = "Listening…" }
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() { status.text = "Processing…" }
                override fun onError(error: Int) { status.text = "Didn't catch that. Try again." }
                override fun onResults(results: Bundle?) {
                    val words = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                    transcript.text = words
                    runCommand(words)
                }
                override fun onPartialResults(partialResults: Bundle?) {}
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
        } else {
            status.text = "Speech recognition service unavailable"
            listen.isEnabled = false
        }
    }

    private fun listenNow() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 10)
            return
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "JARVIS is listening")
        }
        try { speech?.startListening(intent) } catch (_: Exception) { status.text = "Unable to start microphone" }
    }

    private fun say(message: String) {
        status.text = message
        tts?.speak(message, TextToSpeech.QUEUE_FLUSH, null, "JARVIS_REPLY")
    }

    private fun runCommand(raw: String) {
        val c = raw.lowercase(Locale.ROOT)
        when {
            "youtube" in c -> launch("com.google.android.youtube", "YouTube is not installed.")
            "whatsapp" in c -> launch("com.whatsapp", "WhatsApp is not installed.")
            "wifi" in c || "wi-fi" in c -> { say("Opening Wi-Fi settings."); startActivity(Intent(android.provider.Settings.ACTION_WIFI_SETTINGS)) }
            "bluetooth" in c -> { say("Opening Bluetooth settings."); startActivity(Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS)) }
            "setting" in c -> { say("Opening settings."); startActivity(Intent(android.provider.Settings.ACTION_SETTINGS)) }
            "camera" in c -> { say("Opening camera."); startActivity(Intent("android.media.action.IMAGE_CAPTURE")) }
            "time" in c || "samay" in c || "waqt" in c -> say("The time is " + SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date()))
            "hello" in c || "salam" in c || "jarvis" in c -> say("Yes, I'm listening. How can I help you?")
            else -> say("I heard you. This command is not supported yet.")
        }
    }

    private fun launch(packageName: String, missing: String) {
        val intent = packageManager.getLaunchIntentForPackage(packageName)
        if (intent == null) say(missing) else { say("Opening app."); startActivity(intent) }
    }

    override fun onInit(code: Int) {
        if (code == TextToSpeech.SUCCESS) tts?.language = Locale("en", "IN")
    }

    override fun onDestroy() {
        speech?.destroy()
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}
