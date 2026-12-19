package com.jarvis.app;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        ScrollView sv = new ScrollView(this);
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(40, 40, 40, 40);

        TextView t = new TextView(this);
        t.setText("JARVIS\n\nPehle 1, 2, 3 step karo, phir START dabao.\nPhir bolo: Hello Jarvis\n");
        t.setTextSize(18);
        l.addView(t);

        l.addView(btn("1. Accessibility ON karo (Jarvis chuno)", v ->
                startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))));
        l.addView(btn("2. Display over other apps allow karo", v ->
                startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:" + getPackageName())))));
        l.addView(btn("3. Battery: Unrestricted karo", v ->
                startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))));
        l.addView(btn("START JARVIS", v -> start()));
        l.addView(btn("STOP JARVIS (mic poora band)", v -> {
            stopService(new Intent(this, JarvisService.class));
            Toast.makeText(this, "Jarvis band", Toast.LENGTH_SHORT).show();
        }));

        sv.addView(l);
        setContentView(sv);
    }

    private Button btn(String s, View.OnClickListener c) {
        Button b = new Button(this);
        b.setText(s);
        b.setOnClickListener(c);
        return b;
    }

    private void start() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            if (Build.VERSION.SDK_INT >= 33) {
                requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO,
                        "android.permission.POST_NOTIFICATIONS"}, 1);
            } else {
                requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, 1);
            }
            return;
        }
        startForegroundService(new Intent(this, JarvisService.class));
        Toast.makeText(this, "Jarvis start. Bolo: Hello Jarvis", Toast.LENGTH_LONG).show();
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] p, int[] r) {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            start();
        }
    }
}
