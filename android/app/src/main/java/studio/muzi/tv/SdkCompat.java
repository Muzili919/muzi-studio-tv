package studio.muzi.tv;

import android.app.Activity;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.graphics.drawable.Drawable;
import android.view.View;

/**
 * Platform calls that do not exist on API 22. Each class is loaded only after
 * a Build.VERSION.SDK_INT check so ART does not verify the newer method on
 * Android 5.1. Official API 23+ behavior stays in these same methods.
 */
@android.annotation.TargetApi(23)
final class Sdk23 {
    private Sdk23() {}

    static boolean hasWriteStorage(Activity activity) {
        return activity.checkSelfPermission(android.Manifest.permission.WRITE_EXTERNAL_STORAGE)
                == PackageManager.PERMISSION_GRANTED;
    }

    static void requestWriteStorage(Activity activity) {
        activity.requestPermissions(
                new String[] { android.Manifest.permission.WRITE_EXTERNAL_STORAGE },
                Updater.REQUEST_STORAGE);
    }

    static void setForeground(View view, Drawable drawable) {
        view.setForeground(drawable);
    }
}

@android.annotation.TargetApi(24)
final class Sdk24 {
    private Sdk24() {}

    static boolean apkRequiresNewerSdk(PackageInfo candidate, int sdk) {
        return candidate.applicationInfo != null && candidate.applicationInfo.minSdkVersion > sdk;
    }
}

@android.annotation.TargetApi(26)
final class Sdk26 {
    private Sdk26() {}

    static boolean canRequestPackageInstalls(Activity activity) {
        return activity.getPackageManager().canRequestPackageInstalls();
    }
}
