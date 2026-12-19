package com.jarvis.app;

import android.accessibilityservice.AccessibilityService;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.media.AudioManager;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.widget.Toast;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class Commands {

    // "connect tws" bolne par ye naam Bluetooth list mein dhoondha jayega.
    // Neeche TWS_KA_NAAM_YAHAN ki jagah apne earbuds ka naam likho
    // (bilkul waisa jaisa Bluetooth list mein dikhta hai).
    static final Map<String, String> ALIAS = new HashMap<>();
    static {
        ALIAS.put("tws", "TWS_KA_NAAM_YAHAN");
        ALIAS.put("earbuds", "TWS_KA_NAAM_YAHAN");
    }

    static void toast(Context c, String s) {
        Toast.makeText(c, s, Toast.LENGTH_SHORT).show();
    }

    static boolean needCs(Context c, ControlService cs) {
        if (cs == null) {
            toast(c, "Pehle Accessibility ON karo (Jarvis app mein button 1)");
            return true;
        }
        return false;
    }

    static void run(Context c, String text) {
        final String t = text.toLowerCase(Locale.ROOT).trim();
        if (t.isEmpty()) return;
        final ControlService cs = ControlService.inst;
        final Context ctx = cs != null ? cs : c;
        final Handler h = new Handler(Looper.getMainLooper());
        toast(c, "> " + t);

        // ----- Navigation -----
        if (t.equals("back") || t.contains("go back") || t.contains("peeche")) {
            if (needCs(c, cs)) return;
            cs.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK);
            return;
        }
        if (t.equals("home") || t.contains("go home") || t.contains("home screen")) {
            if (needCs(c, cs)) return;
            cs.performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME);
            return;
        }
        if (t.contains("recent")) {
            if (needCs(c, cs)) return;
            cs.performGlobalAction(AccessibilityService.GLOBAL_ACTION_RECENTS);
            return;
        }
        if (t.contains("notification")) {
            if (needCs(c, cs)) return;
            cs.performGlobalAction(AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS);
            return;
        }
        if (t.contains("quick settings")) {
            if (needCs(c, cs)) return;
            cs.performGlobalAction(AccessibilityService.GLOBAL_ACTION_QUICK_SETTINGS);
            return;
        }
        if (t.contains("lock screen") || t.equals("lock")) {
            if (needCs(c, cs)) return;
            cs.performGlobalAction(8); // GLOBAL_ACTION_LOCK_SCREEN
            return;
        }
        if (t.contains("screenshot")) {
            if (needCs(c, cs)) return;
            cs.performGlobalAction(9); // GLOBAL_ACTION_TAKE_SCREENSHOT
            return;
        }

        // ----- Volume -----
        if (t.contains("volume")) {
            AudioManager am = (AudioManager) c.getSystemService(Context.AUDIO_SERVICE);
            boolean up = t.contains("up") || t.contains("increase");
            am.adjustStreamVolume(AudioManager.STREAM_MUSIC,
                    up ? AudioManager.ADJUST_RAISE : AudioManager.ADJUST_LOWER,
                    AudioManager.FLAG_SHOW_UI);
            return;
        }

        // ----- Bluetooth device connect -----
        if (t.startsWith("connect")) {
            if (needCs(c, cs)) return;
            String n0 = t.replaceFirst("^connect\\s+(to\\s+)?(my\\s+)?", "").trim();
            final String name = ALIAS.containsKey(n0) ? ALIAS.get(n0) : n0;
            openSettings(ctx, Settings.ACTION_BLUETOOTH_SETTINGS);
            h.postDelayed(() -> cs.clickWithRetry(name, 6), 1500);
            return;
        }

        // ----- Bluetooth / WiFi on-off -----
        if (t.contains("bluetooth") || t.contains("wifi") || t.contains("wi-fi") || t.contains("wi fi")) {
            boolean bt = t.contains("bluetooth");
            openSettings(ctx, bt ? Settings.ACTION_BLUETOOTH_SETTINGS : Settings.ACTION_WIFI_SETTINGS);
            final boolean off = t.matches(".*\\b(off|disable|band)\\b.*");
            final boolean on = t.matches(".*\\b(on|enable|chalu|start)\\b.*");
            if ((on || off) && cs != null) {
                h.postDelayed(() -> cs.toggleSwitch(on, 5), 1500);
            }
            return;
        }

        // ----- Scroll / Swipe -----
        if (t.contains("scroll down")) {
            if (needCs(c, cs)) return;
            cs.scroll(true);
            return;
        }
        if (t.contains("scroll up")) {
            if (needCs(c, cs)) return;
            cs.scroll(false);
            return;
        }
        if (t.contains("swipe left")) {
            if (needCs(c, cs)) return;
            cs.swipeSide(true);
            return;
        }
        if (t.contains("swipe right")) {
            if (needCs(c, cs)) return;
            cs.swipeSide(false);
            return;
        }

        // ----- Click -----
        if (t.matches("^(click|tap|press|select)\\s+.+")) {
            if (needCs(c, cs)) return;
            String n = t.replaceFirst("^(click|tap|press|select)\\s+(on\\s+)?", "");
            cs.clickWithRetry(n, 2);
            return;
        }

        // ----- Type -----
        if (t.matches("^(type|write)\\s+.+")) {
            if (needCs(c, cs)) return;
            String s = t.replaceFirst("^(type|write)\\s+", "");
            if (!cs.typeText(s)) toast(c, "Text box nahi mila");
            return;
        }
        if (t.equals("enter") || t.equals("go") || t.equals("search it")) {
            if (needCs(c, cs)) return;
            cs.pressEnter();
            return;
        }

        // ----- Search / Play -----
        if (t.contains("search") || t.startsWith("play ")) {
            String q = t.contains("search")
                    ? t.substring(t.indexOf("search") + 6)
                    : t.substring(5);
            q = q.replaceFirst("^\\s*(for|about)\\s+", "")
                 .replaceFirst("\\s+(on|in)\\s+(youtube|google)\\s*$", "")
                 .trim();
            if (q.isEmpty()) {
                toast(c, "Kya search karun?");
                return;
            }
            final String query = q;
            if (t.contains("youtube") || t.startsWith("play ")) {
                web(ctx, "https://www.youtube.com/results?search_query=" + Uri.encode(query),
                        "com.google.android.youtube");
            } else if (t.contains("google") || cs == null || !cs.typeText(query)) {
                web(ctx, "https://www.google.com/search?q=" + Uri.encode(query), null);
            } else {
                h.postDelayed(cs::pressEnter, 600);
            }
            return;
        }

        // ----- Open app -----
        if (t.matches("^(open|launch|start)\\s+.+") || t.matches(".+\\s+(kholo|khol do)$")) {
            String name = t.replaceFirst("^(open|launch|start)\\s+", "")
                           .replaceFirst("\\s+(kholo|khol do)$", "")
                           .trim();
            if (!openApp(ctx, name)) toast(c, "App nahi mili: " + name);
            return;
        }

        toast(c, "Samajh nahi aaya: " + t);
    }

    static void openSettings(Context c, String action) {
        try {
            c.startActivity(new Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (Exception e) {
            toast(c, "Settings nahi khuli");
        }
    }

    static void web(Context c, String url, String pkg) {
        Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        if (pkg != null) i.setPackage(pkg);
        try {
            c.startActivity(i);
        } catch (Exception e) {
            i.setPackage(null);
            try {
                c.startActivity(i);
            } catch (Exception e2) {
                toast(c, "Open nahi hua");
            }
        }
    }

    static boolean openApp(Context c, String name) {
        try {
            PackageManager pm = c.getPackageManager();
            Intent main = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
            String n = name.toLowerCase(Locale.ROOT).replace(" ", "");
            if (n.length() < 2) return false;
            ResolveInfo best = null;
            for (ResolveInfo ri : pm.queryIntentActivities(main, 0)) {
                String label = ri.loadLabel(pm).toString().toLowerCase(Locale.ROOT).replace(" ", "");
                if (label.equals(n)) {
                    best = ri;
                    break;
                }
                if (best == null && label.contains(n)) best = ri;
            }
            if (best == null) return false;
            Intent i = pm.getLaunchIntentForPackage(best.activityInfo.packageName);
            if (i == null) return false;
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            c.startActivity(i);
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
