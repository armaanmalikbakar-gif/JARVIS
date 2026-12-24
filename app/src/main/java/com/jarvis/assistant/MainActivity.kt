package com.jarvis.assistant

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import org.json.JSONArray

class MainActivity : Activity(), TextToSpeech.OnInitListener {
    private var speech: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private lateinit var status: TextView
    private lateinit var chat: LinearLayout
    private lateinit var input: EditText
    private lateinit var scroll: ScrollView
    private val navy = 0xFF050C19.toInt()
    private val blue = 0xFF69BEFF.toInt()
    private val pale = 0xFFD0D8E2.toInt()
    // Local persistent memory stays on this device until the user clears app data or asks JARVIS to forget it.
    private lateinit var memory: SharedPreferences
    private val recentMessages = mutableListOf<String>()
    private val savedNotes = mutableListOf<String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = navy
        window.navigationBarColor = navy
        tts = TextToSpeech(this, this)
        memory = getSharedPreferences("jarvis_memory", MODE_PRIVATE)
        loadMemory()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20, 24, 20, 16)
            setBackgroundColor(navy)
        }
        root.addView(TextView(this).apply {
            text = "J.A.R.V.I.S."
            textSize = 30f
            gravity = Gravity.CENTER
            setTextColor(blue)
        })
        root.addView(TextView(this).apply {
            text = "PERSONAL ASSISTANT  •  VERSION 0.4"
            textSize = 10f
            gravity = Gravity.CENTER
            setTextColor(0xFF9FB2C8.toInt())
            setPadding(0, 2, 0, 12)
        })
        status = TextView(this).apply {
            text = "SYSTEM ONLINE"
            textSize = 12f
            gravity = Gravity.CENTER
            setTextColor(0xFF72D6A0.toInt())
            setPadding(0, 8, 0, 12)
        }
        root.addView(status)
        scroll = ScrollView(this)
        chat = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(4, 8, 4, 8)
        }
        scroll.addView(chat)
        root.addView(scroll, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        addMessage("JARVIS", "Hello. Main JARVIS hoon. Aap text ya voice se baat kar sakte hain. Aapki local memory mein ${savedNotes.size} saved notes hain.")
        input = EditText(this).apply {
            hint = "Message JARVIS…"
            setHintTextColor(0xFF8292A6.toInt())
            setTextColor(-1)
            textSize = 16f
            setSingleLine(true)
            setPadding(14, 10, 14, 10)
            setBackgroundColor(0xFF142238.toInt())
        }
        root.addView(input, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        actions.addView(Button(this).apply {
            text = "SEND"
            setOnClickListener {
                val message = input.text.toString().trim()
                if (message.isNotEmpty()) { input.text.clear(); handleMessage(message) }
            }
        }, LinearLayout.LayoutParams(0, -2, 1f))
        actions.addView(Button(this).apply {
            text = "VOICE"
            setOnClickListener { listenNow() }
        }, LinearLayout.LayoutParams(0, -2, 1f))
        root.addView(actions)
        val shortcuts = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        listOf("YouTube", "Camera", "Settings").forEach { label ->
            shortcuts.addView(Button(this).apply {
                text = label
                textSize = 10f
                setOnClickListener { runCommand(label) }
            }, LinearLayout.LayoutParams(0, -2, 1f))
        }
        root.addView(shortcuts)
        setContentView(root)
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 10)
        }
        if (SpeechRecognizer.isRecognitionAvailable(this)) {
            speech = SpeechRecognizer.createSpeechRecognizer(this)
            speech?.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) { status.text = "LISTENING…" }
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() { status.text = "THINKING…" }
                override fun onError(error: Int) { status.text = "READY • Tap voice to retry" }
                override fun onResults(results: Bundle?) {
                    val words = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                    if (words.isNotBlank()) handleMessage(words)
                    status.text = "SYSTEM ONLINE"
                }
                override fun onPartialResults(partialResults: Bundle?) {}
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
        }
    }

    private fun addMessage(who: String, message: String) {
        val bubble = TextView(this).apply {
            text = "$who\n$message"
            textSize = 14f
            setTextColor(if (who == "JARVIS") pale else -1)
            setPadding(14, 10, 14, 10)
            setBackgroundColor(if (who == "JARVIS") 0xFF142238.toInt() else 0xFF173B5A.toInt())
        }
        chat.addView(bubble, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 5, 0, 5) })
        scroll.post { scroll.fullScroll(View.FOCUS_DOWN) }
    }

    private fun handleMessage(message: String) {
        addMessage("YOU", message)
        recentMessages.add(message)
        if (recentMessages.size > 12) recentMessages.removeAt(0)
        saveMemory()
        val reply = respond(message)
        addMessage("JARVIS", reply)
        status.text = "SYSTEM ONLINE"
        tts?.speak(reply, TextToSpeech.QUEUE_FLUSH, null, "JARVIS_REPLY")
    }

    private fun respond(raw: String): String {
        val c = raw.lowercase(Locale.ROOT)
        return when {
            c.contains("time") || c.contains("samay") || c.contains("waqt") ->
                "Abhi time ${SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date())} hai."
            c.contains("date") || c.contains("tareekh") || c.contains("today") || c.contains("aaj") ->
                "Aaj ${SimpleDateFormat("EEEE, d MMMM yyyy", Locale.getDefault()).format(Date())} hai."
            c.contains("hello") || c.contains("hi") || c.contains("salam") || c.contains("namaste") ->
                "Hello! Bataiye, main aapki kya madad kar sakta hoon?"
            (c.contains("remember") || c.contains("yaad rakh")) && (c.contains("that") || c.contains("ki")) -> {
                val note = raw.substringAfter("that", raw.substringAfter("ki", "")).trim().trim('.', '!', '?')
                if (note.isNotBlank()) {
                    savedNotes.add(note)
                    if (savedNotes.size > 20) savedNotes.removeAt(0)
                    saveMemory()
                    "Theek hai. Is device par save kar liya: $note"
                } else "Jo baat yaad rakhni hai, use remember that ... ke baad likhiye."
            }
            c.contains("forget everything") || c.contains("sab bhool") || c.contains("memory clear") -> {
                savedNotes.clear()
                recentMessages.clear()
                saveMemory()
                "Theek hai. JARVIS ki local saved memory clear kar di hai."
            }
            c.contains("what do you remember") || c.contains("kya yaad") || c.contains("meri baat") -> {
                if (savedNotes.isEmpty() && recentMessages.size <= 1) "Abhi koi saved note nahi hai."
                else {
                    val notes = if (savedNotes.isEmpty()) "Koi alag saved note nahi." else savedNotes.joinToString("\\n")
                    val recent = recentMessages.dropLast(1).takeLast(5).joinToString("\\n")
                    "Session memory:\\n$notes\\nRecent messages:\\n" + if (recent.isBlank()) "Abhi koi purani baat nahi." else recent
                }
            }
            c.contains("your name") || c.contains("tumhara naam") || c.contains("who are you") ->
                "Mera naam JARVIS hai. Main aapka Android personal assistant hoon."
            c.contains("youtube") || c.contains("whatsapp") || c.contains("camera") || c.contains("wifi") ||
                c.contains("wi-fi") || c.contains("bluetooth") || c.contains("setting") -> {
                runCommand(raw)
                "Aapki request ke mutabiq phone ka supported feature open kar raha hoon."
            }
            c.contains("help") || c.contains("kya kar") ->
                "Main time/date bata sakta hoon, session memory rakh sakta hoon, remember that ... se note save kar sakta hoon, aur YouTube/WhatsApp, Camera, Wi-Fi, Bluetooth ya Settings open kar sakta hoon. General AI answers ke liye online AI connection abhi configure nahi hua."
            else ->
                "Maine aapka message suna: \"$raw\". Is version mein offline basic assistant active hai; general sawalon ke smart jawab dene ke liye AI service connection abhi baaki hai."
        }
    }


    private fun loadMemory() {
        try {
            val notes = JSONArray(memory.getString("saved_notes", "[]"))
            for (i in 0 until notes.length()) savedNotes.add(notes.getString(i))
            val recent = JSONArray(memory.getString("recent_messages", "[]"))
            for (i in 0 until recent.length()) recentMessages.add(recent.getString(i))
        } catch (_: Exception) {
            savedNotes.clear()
            recentMessages.clear()
        }
    }

    private fun saveMemory() {
        val notes = JSONArray()
        savedNotes.takeLast(20).forEach { notes.put(it) }
        val recent = JSONArray()
        recentMessages.takeLast(12).forEach { recent.put(it) }
        memory.edit()
            .putString("saved_notes", notes.toString())
            .putString("recent_messages", recent.toString())
            .apply()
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
        try { speech?.startListening(intent) } catch (_: Exception) { status.text = "MICROPHONE UNAVAILABLE" }
    }

    private fun runCommand(raw: String) {
        val c = raw.lowercase(Locale.ROOT)
        when {
            "youtube" in c -> launch("com.google.android.youtube")
            "whatsapp" in c -> launch("com.whatsapp")
            "wifi" in c || "wi-fi" in c -> openSettings(android.provider.Settings.ACTION_WIFI_SETTINGS)
            "bluetooth" in c -> openSettings(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS)
            "setting" in c -> openSettings(android.provider.Settings.ACTION_SETTINGS)
            "camera" in c -> try { startActivity(Intent("android.media.action.IMAGE_CAPTURE")) } catch (_: Exception) { addMessage("JARVIS", "Camera app open nahi ho paya.") }
        }
    }

    private fun openSettings(action: String) {
        try { startActivity(Intent(action)) } catch (_: Exception) { addMessage("JARVIS", "Ye settings screen is device par available nahi hai.") }
    }

    private fun launch(packageName: String) {
        val intent = packageManager.getLaunchIntentForPackage(packageName)
        if (intent == null) addMessage("JARVIS", "Ye app installed nahi hai.") else startActivity(intent)
    }

    override fun onInit(code: Int) {
        if (code == TextToSpeech.SUCCESS) {
            val result = tts?.setLanguage(Locale("hi", "IN"))
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) tts?.language = Locale("en", "IN")
        }
    }

    override fun onDestroy() {
        speech?.destroy()
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}
