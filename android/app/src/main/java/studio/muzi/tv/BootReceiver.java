package studio.muzi.tv;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent i) {
        if (c == null || i == null || !HomeBoot.bootAction(i.getAction()) || !HomeBoot.enabled(c.getFilesDir())) return;
        try {
            c.startActivity(HomeBoot.desktopIntent(c));
        } catch (RuntimeException e) {
            android.util.Log.w("MuziHome", "boot start failed", e);
        }
        HomeBoot.scheduleFollow(c);
    }
}
