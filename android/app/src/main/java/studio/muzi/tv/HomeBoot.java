package studio.muzi.tv;

import android.app.Activity;
import android.app.AlarmManager;
import android.app.AlertDialog;
import android.app.PendingIntent;
import android.content.ComponentName;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.Build;
import android.os.SystemClock;
import android.provider.Settings;
import android.util.Log;
import android.widget.Toast;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

/** Boot start for the launcher. The off switch is the existing disable-home-redirect file, so a missing file means on. */
public final class HomeBoot {
    static final String FLAG = "disable-home-redirect";
    static final String REDIRECT = "studio.muzi.tv/studio.muzi.tv.HomeRedirectService";
    private static final String TAG = "MuziHome";
    private static boolean claimAttempted;
    private static boolean redirectAttempted;

    private HomeBoot() {}

    static boolean enabled(File filesDir) {
        return filesDir != null && !new File(filesDir, FLAG).exists();
    }

    static boolean bootAction(String action) {
        return Intent.ACTION_BOOT_COMPLETED.equals(action)
            || "android.intent.action.QUICKBOOT_POWERON".equals(action)
            || "com.htc.intent.action.QUICKBOOT_POWERON".equals(action);
    }

    /** After the stock launcher covers an API 22 boot. Newer Android can become the default home, so it launches once. */
    static long[] followDelays(int sdk) {
        return sdk <= 22 ? new long[]{2500L, 8000L, 20000L} : new long[0];
    }

    static Intent desktopIntent(Context c) {
        return new Intent().setClassName(c.getPackageName(), "studio.muzi.tv.MainActivity")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
    }

    static void scheduleFollow(Context c) {
        if (c == null || !enabled(c.getFilesDir())) return;
        long[] delays = followDelays(Build.VERSION.SDK_INT);
        if (delays.length == 0) return;
        AlarmManager alarms = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (alarms == null) return;
        for (int i = 0; i < delays.length; i++) {
            Intent signal = new Intent(c, BootFollowReceiver.class);
            PendingIntent pending = PendingIntent.getBroadcast(c, 7900 + i, signal, PendingIntent.FLAG_UPDATE_CURRENT);
            alarms.setExact(AlarmManager.ELAPSED_REALTIME, SystemClock.elapsedRealtime() + delays[i], pending);
        }
    }

    static String withRedirect(String current) {
        if (current != null && current.contains(REDIRECT)) return current;
        if (current == null || current.trim().isEmpty()) return REDIRECT;
        return current + ":" + REDIRECT;
    }

    static boolean redirectListed(String enabled) {
        return enabled != null && enabled.contains(REDIRECT);
    }

    static boolean needsRedirectPrompt(int sdk, boolean bootOn, boolean defaultHome, boolean redirectOn, boolean asked) {
        return sdk <= 22 && bootOn && !defaultHome && !redirectOn && !asked;
    }

    static boolean isDefaultHome(Context c) {
        Intent home = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);
        ResolveInfo info = c.getPackageManager().resolveActivity(home, PackageManager.MATCH_DEFAULT_ONLY);
        return info != null && info.activityInfo != null && c.getPackageName().equals(info.activityInfo.packageName);
    }

    /** SET_PREFERRED_APPLICATIONS is signature-or-system on Android 5.1, so stock television firmware rejects this. */
    static boolean tryClaimHome(PackageManager pm, ComponentName mine) {
        try {
            Intent home = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);
            List<ResolveInfo> all = pm.queryIntentActivities(home, 0);
            ArrayList<ComponentName> names = new ArrayList<ComponentName>();
            boolean found = false;
            if (all != null) for (ResolveInfo info : all) {
                if (info.activityInfo == null) continue;
                ComponentName name = new ComponentName(info.activityInfo.packageName, info.activityInfo.name);
                names.add(name);
                if (name.equals(mine)) found = true;
            }
            if (!found) names.add(mine);
            IntentFilter filter = new IntentFilter(Intent.ACTION_MAIN);
            filter.addCategory(Intent.CATEGORY_HOME);
            filter.addCategory(Intent.CATEGORY_DEFAULT);
            pm.addPreferredActivity(filter, IntentFilter.MATCH_CATEGORY_EMPTY, names.toArray(new ComponentName[names.size()]), mine);
            return true;
        } catch (Throwable t) {
            Log.i(TAG, "default home not writable", t);
            return false;
        }
    }

    /** WRITE_SECURE_SETTINGS is not held by a sideloaded launcher, so this returns false on the television. */
    static boolean tryEnableRedirect(ContentResolver resolver) {
        try {
            String next = withRedirect(Settings.Secure.getString(resolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES));
            if (!Settings.Secure.putString(resolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES, next)) return false;
            Settings.Secure.putInt(resolver, Settings.Secure.ACCESSIBILITY_ENABLED, 1);
            return redirectListed(Settings.Secure.getString(resolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES));
        } catch (Throwable t) {
            Log.i(TAG, "home redirect not writable", t);
            return false;
        }
    }

    static void prepare(final Activity a) {
        if (a == null || a.isFinishing() || Build.VERSION.SDK_INT > 22) return;
        if (!claimAttempted) {
            claimAttempted = true;
            tryClaimHome(a.getPackageManager(), new ComponentName(a.getPackageName(), "studio.muzi.tv.MainActivity"));
        }
        boolean redirectOn = redirectListed(Settings.Secure.getString(a.getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES));
        if (!redirectOn && !redirectAttempted) {
            redirectAttempted = true;
            redirectOn = tryEnableRedirect(a.getContentResolver());
        }
        final android.content.SharedPreferences prefs = a.getSharedPreferences("home-boot", 0);
        if (!needsRedirectPrompt(Build.VERSION.SDK_INT, enabled(a.getFilesDir()), isDefaultHome(a), redirectOn, prefs.getBoolean("asked", false))) return;
        prefs.edit().putBoolean("asked", true).apply();
        a.getWindow().getDecorView().post(new Runnable() {
            @Override public void run() {
                if (a.isFinishing()) return;
                new AlertDialog.Builder(a).setTitle("开机进入木子桌面")
                    .setMessage("开机自启已经打开。这台系统不让第三方桌面写成默认桌面，开机后会再把木子桌面拉到前面。如果原桌面仍盖住画面，请打开「木子桌面」的 HOME 键转跳。")
                    .setPositiveButton("打开 HOME 键转跳", (d, w) -> openRedirectSettings(a))
                    .setNegativeButton("以后再说", null).show();
            }
        });
    }

    static void openRedirectSettings(Activity a) {
        try {
            a.startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
        } catch (Exception e) {
            Toast.makeText(a, "请到系统设置的无障碍中打开木子桌面", Toast.LENGTH_LONG).show();
        }
    }
}
