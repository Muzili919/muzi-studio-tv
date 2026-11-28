package studio.muzi.tv;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Explicit, non-exported follow-up so an API 22 desktop can come forward after the stock launcher. */
public class BootFollowReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent i) {
        if (c == null || !HomeBoot.enabled(c.getFilesDir())) return;
        try {
            c.startActivity(HomeBoot.desktopIntent(c));
        } catch (RuntimeException e) {
            android.util.Log.w("MuziHome", "boot follow-up failed", e);
        }
    }
}
