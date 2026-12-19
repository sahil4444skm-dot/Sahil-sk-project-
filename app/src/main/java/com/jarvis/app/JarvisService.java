package com.jarvis.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;

import java.util.ArrayList;
import java.util.Locale;

public class JarvisService extends Service implements RecognitionListener {

    static final long ACTIVE_MS = 5 * 60 * 1000L; // 5 minute
    static final String WAKE = "(jarvis|jarvish|jarwis|javis|jaarvis|jarvas|जार्विस|जार्विश)";

    SpeechRecognizer sr;
    Intent recIntent;
    final Handler h = new Handler(Looper.getMainLooper());
    boolean active = false;
    boolean running = true;
    long activeUntil = 0;

    @Override
    public IBinder onBind(Intent i) {
        return null;
    }

    @Override
    public int onStartCommand(Intent i, int flags, int id) {
        if (i != null && "STOP".equals(i.getAction())) {
            stopSelf();
            return START_NOT_STICKY;
        }
        Notification n = notif("Standby: bolo 'Hello Jarvis'");
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE);
        } else {
            startForeground(1, n);
        }
        if (sr == null) initRec();
        return START_NOT_STICKY;
    }

    Notification notif(String text) {
        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel("jarvis", "Jarvis", NotificationManager.IMPORTANCE_LOW));
        PendingIntent pi = PendingIntent.getService(this, 0,
                new Intent(this, JarvisService.class).setAction("STOP"),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        return new Notification.Builder(this, "jarvis")
                .setContentTitle("Jarvis")
                .setContentText(text)
                .setSmallIcon(android.R.drawable.ic_btn_speak_now)
                .addAction(android.R.drawable.ic_delete, "STOP", pi)
                .setOngoing(true)
                .build();
    }

    void setStatus(String s) {
        getSystemService(NotificationManager.class).notify(1, notif(s));
    }

    void initRec() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            Commands.toast(this, "Is phone mein speech recognition nahi mila");
            stopSelf();
            return;
        }
        sr = SpeechRecognizer.createSpeechRecognizer(this);
        sr.setRecognitionListener(this);
        recIntent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        recIntent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        recIntent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-IN");
        recIntent.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3);
        recIntent.putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, getPackageName());
        listen(300);
    }

    void listen(long delay) {
        if (!running) return;
        h.postDelayed(() -> {
            try {
                sr.startListening(recIntent);
            } catch (Exception e) {
                // ignore
            }
        }, delay);
    }

    void tick() {
        if (active && System.currentTimeMillis() > activeUntil) {
            active = false;
            setStatus("Standby: bolo 'Hello Jarvis'");
            Commands.toast(this, "Jarvis 5 min poore, standby");
        }
    }

    void handle(ArrayList<String> all) {
        String t = all.get(0).toLowerCase(Locale.ROOT).trim();
        boolean wake = false;
        for (String s : all) {
            if (s.toLowerCase(Locale.ROOT).matches(".*" + WAKE + ".*")) {
                wake = true;
                break;
            }
        }

        // Poora band
        if (t.matches(".*(shutdown|quit|exit) " + WAKE + ".*")) {
            stopSelf();
            return;
        }
        // Turant standby
        if (t.matches(".*((off|of|stop) " + WAKE + "|" + WAKE + " (off|of|stop|band)).*")) {
            active = false;
            setStatus("Standby: bolo 'Hello Jarvis'");
            Commands.toast(this, "Jarvis OFF");
            return;
        }

        String cmd = t.replaceAll("(hello |hey |hi |ok |okay )?" + WAKE, "").trim();

        if (!active) {
            if (!wake) return;
            active = true;
            activeUntil = System.currentTimeMillis() + ACTIVE_MS;
            setStatus("ACTIVE (5 min): boliye");
            Commands.toast(this, "Jarvis ON, boliye");
        }
        if (!cmd.isEmpty()) Commands.run(this, cmd);
    }

    @Override
    public void onResults(Bundle b) {
        tick();
        ArrayList<String> r = b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
        if (r != null && !r.isEmpty()) handle(r);
        listen(300);
    }

    @Override
    public void onError(int e) {
        if (e == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) {
            Commands.toast(this, "Mic permission do");
            stopSelf();
            return;
        }
        tick();
        long d = 300;
        if (e == SpeechRecognizer.ERROR_RECOGNIZER_BUSY) {
            sr.cancel();
            d = 1500;
        } else if (e == SpeechRecognizer.ERROR_NETWORK
                || e == SpeechRecognizer.ERROR_NETWORK_TIMEOUT
                || e == SpeechRecognizer.ERROR_SERVER) {
            d = 3000;
        }
        listen(d);
    }

    @Override public void onReadyForSpeech(Bundle p) {}
    @Override public void onBeginningOfSpeech() {}
    @Override public void onRmsChanged(float v) {}
    @Override public void onBufferReceived(byte[] b) {}
    @Override public void onEndOfSpeech() {}
    @Override public void onPartialResults(Bundle b) {}
    @Override public void onEvent(int t, Bundle b) {}

    @Override
    public void onDestroy() {
        running = false;
        h.removeCallbacksAndMessages(null);
        if (sr != null) {
            sr.destroy();
            sr = null;
        }
        super.onDestroy();
    }
}
