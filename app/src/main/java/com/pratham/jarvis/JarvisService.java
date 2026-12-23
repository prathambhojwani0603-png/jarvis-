package com.pratham.jarvis;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.IBinder;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;

import org.json.JSONObject;
import org.vosk.Model;
import org.vosk.Recognizer;
import org.vosk.android.RecognitionListener;
import org.vosk.android.SpeechService;
import org.vosk.android.StorageService;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class JarvisService extends Service implements RecognitionListener {

    // CHANGE YOUR ROUTINE HERE
    private static final String ROUTINE =
            "Here is your routine. 7 A M, wake up. 9 A M, study. "
            + "6 P M, exercise. 11 P M, sleep.";

    private TextToSpeech tts;
    private SpeechService speech;
    private boolean started = false;
    private boolean ttsReady = false;
    private long awakeUntil = 0;

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        showNotification();
        if (!started) {
            started = true;
            setupVoice();
            loadModel();
        }
        return START_NOT_STICKY;
    }

    private void showNotification() {
        NotificationManager manager = getSystemService(NotificationManager.class);
        manager.createNotificationChannel(new NotificationChannel(
                "jarvis", "Jarvis", NotificationManager.IMPORTANCE_LOW));
        Notification n = new Notification.Builder(this, "jarvis")
                .setContentTitle("Jarvis is listening")
                .setSmallIcon(android.R.drawable.ic_btn_speak_now)
                .build();
        if (Build.VERSION.SDK_INT >= 30) {
            startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE);
        } else {
            startForeground(1, n);
        }
    }

    private void setupVoice() {
        tts = new TextToSpeech(this, result -> {
            if (result != TextToSpeech.SUCCESS) return;
            tts.setLanguage(new Locale("en", "IN"));
            tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
                @Override public void onStart(String id) { }
                @Override public void onDone(String id) { listen(); }
                @Override public void onError(String id) { listen(); }
            });
            ttsReady = true;
        });
    }

    private void loadModel() {
        StorageService.unpack(this, "model-en-in", "model",
                (Model model) -> {
                    try {
                        speech = new SpeechService(
                                new Recognizer(model, 16000.0f), 16000.0f);
                        speech.startListening(this);
                        say("Jarvis is online");
                    } catch (Exception e) {
                        say("Microphone problem");
                    }
                },
                error -> say("I could not load my voice model"));
    }

    private void listen() {
        if (speech != null) speech.setPause(false);
    }

    private void say(String words) {
        if (!ttsReady) return;
        if (speech != null) speech.setPause(true);
        tts.speak(words, TextToSpeech.QUEUE_FLUSH, null, "jarvis");
    }

    @Override
    public void onResult(String json) {
        String text;
        try {
            text = new JSONObject(json).optString("text");
        } catch (Exception e) {
            return;
        }
        if (text.isEmpty()) return;

        boolean called = text.contains("jarvis");
        boolean awake = System.currentTimeMillis() < awakeUntil;
        if (!called && !awake) return;

        if (text.contains("routine")) {
            say(ROUTINE);
        } else if (text.contains("insta")) {
            openInstagram();
        } else if (text.contains("time")) {
            say("It is " + new SimpleDateFormat("h:mm a", Locale.US)
                    .format(new Date()));
        } else if (text.contains("stop listening")) {
            stopSelf();
            return;
        } else if (called) {
            awakeUntil = System.currentTimeMillis() + 10000;
            say("Yes sir");
            return;
        } else {
            return;
        }
        awakeUntil = 0;
    }

    private void openInstagram() {
        Intent app = getPackageManager()
                .getLaunchIntentForPackage("com.instagram.android");
        if (app == null) {
            say("Instagram is not installed");
            return;
        }
        app.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(app);
        say("Opening Instagram");
    }

    @Override public void onPartialResult(String json) { }
    @Override public void onFinalResult(String json) { }
    @Override public void onTimeout() { }
    @Override public void onError(Exception e) { say("I had a hearing problem"); }

    @Override
    public void onDestroy() {
        if (speech != null) {
            speech.stop();
            speech.shutdown();
        }
        if (tts != null) tts.shutdown();
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
