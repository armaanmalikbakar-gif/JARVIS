package com.jarvis.assistant;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.speech.tts.TextToSpeech;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.Locale;

public class MainActivity extends Activity {
    private TextView status, transcript;
    private TextToSpeech tts;
    private static final int SPEECH_REQUEST = 42;
    private static final int AUDIO_PERMISSION = 7;

    @Override public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        status = findViewById(R.id.status);
        transcript = findViewById(R.id.transcript);
        Button listen = findViewById(R.id.listen);
        tts = new TextToSpeech(this, result -> {
            if (result == TextToSpeech.SUCCESS) {
                tts.setLanguage(new Locale("en", "IN"));
                tts.setSpeechRate(0.94f);
            }
        });
        listen.setOnClickListener(v -> startListening());
        status.setText("JARVIS is ready");
    }

    private void startListening() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, AUDIO_PERMISSION);
            return;
        }
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN");
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "hi-IN");
        intent.putExtra(RecognizerIntent.EXTRA_PROMPT, "JARVIS is listening...");
        try {
            startActivityForResult(intent, SPEECH_REQUEST);
            status.setText("Listening...");
        } catch (Exception e) {
            Toast.makeText(this, "Speech recognition service is not available.", Toast.LENGTH_LONG).show();
        }
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == SPEECH_REQUEST && resultCode == RESULT_OK && data != null) {
            ArrayList<String> results = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if (results != null && !results.isEmpty()) {
                String command = results.get(0);
                transcript.setText("You: " + command);
                handleCommand(command);
            }
        }
    }

    private void handleCommand(String command) {
        String c = command.toLowerCase(Locale.ROOT);
        String reply;
        if (c.contains("youtube")) {
            reply = "Opening YouTube.";
            openApp("com.google.android.youtube");
        } else if (c.contains("camera")) {
            reply = "Opening camera.";
            Intent camera = new Intent("android.media.action.IMAGE_CAPTURE");
            try { startActivity(camera); } catch (Exception ignored) { reply = "Camera app is not available."; }
        } else if (c.contains("battery")) {
            int level = getBatteryLevel();
            reply = "Battery is at " + level + " percent.";
        } else if (c.contains("hello") || c.contains("namaste") || c.contains("salam")) {
            reply = "Hello Sir. Main JARVIS hoon. How can I help you?";
        } else {
            reply = "I heard you say: " + command + ". Is command ke liye abhi integration add karni baaki hai.";
        }
        status.setText("JARVIS: " + reply);
        if (tts != null) tts.speak(reply, TextToSpeech.QUEUE_FLUSH, null, "jarvis_reply");
    }

    private void openApp(String packageName) {
        Intent launch = getPackageManager().getLaunchIntentForPackage(packageName);
        if (launch != null) startActivity(launch);
        else Toast.makeText(this, "App not found.", Toast.LENGTH_SHORT).show();
    }

    private int getBatteryLevel() {
        android.content.IntentFilter filter = new android.content.IntentFilter(Intent.ACTION_BATTERY_CHANGED);
        android.content.Intent battery = registerReceiver(null, filter);
        if (battery == null) return -1;
        int level = battery.getIntExtra("level", -1);
        int scale = battery.getIntExtra("scale", -1);
        return (level >= 0 && scale > 0) ? Math.round(level * 100f / scale) : -1;
    }

    @Override public void onDestroy() {
        if (tts != null) { tts.stop(); tts.shutdown(); }
        super.onDestroy();
    }
}
