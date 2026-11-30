package com.booster.ram.ramcleaner;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.Settings;
import android.widget.Toast;

import java.io.File;

/**
 * One-button cache cleaner.
 * Android itself displays the mandatory confirmation before clearing shared app caches.
 * This activity is transparent and never replaces the original RAM-cleaning screen.
 */
public class CacheMaintenanceActivity extends Activity {
    private static final int REQUEST_CLEAR_CACHE = 701;
    private static final String ACTION_CLEAR_APP_CACHE =
            "android.os.storage.action.CLEAR_APP_CACHE";
    private boolean permissionSettingsOpened;
    private boolean clearIntentLaunched;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);

        // Always clear this app's own private cache, which needs no special permission.
        long removed = deleteContents(getCacheDir());
        if (Build.VERSION.SDK_INT >= 19) {
            File[] external = getExternalCacheDirs();
            if (external != null) {
                for (File directory : external) removed += deleteContents(directory);
            }
        } else {
            File external = getExternalCacheDir();
            removed += deleteContents(external);
        }

        if (Build.VERSION.SDK_INT >= 30) {
            continueModernClearFlow(removed);
        } else {
            // Android 10 and earlier do not expose a public all-app-cache clearing API.
            Toast.makeText(this,
                    "Кэш Cash Cleaner очищен (" + formatBytes(removed)
                    + "). Полная очистка кэша других приложений этой версией Android не поддерживается.",
                    Toast.LENGTH_LONG).show();
            finish();
        }
    }

    private void continueModernClearFlow(long removed) {
        if (Environment.isExternalStorageManager()) {
            launchSystemCacheClear();
            return;
        }

        permissionSettingsOpened = true;
        Toast.makeText(this,
                "Для общей очистки кэша Android один раз запросит разрешение «Доступ ко всем файлам».",
                Toast.LENGTH_LONG).show();
        try {
            Intent permission = new Intent(
                    Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                    Uri.parse("package:" + getPackageName()));
            startActivity(permission);
        } catch (ActivityNotFoundException error) {
            try {
                startActivity(new Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION));
            } catch (Exception unavailable) {
                Toast.makeText(this,
                        "На этом устройстве системная очистка кэша недоступна.",
                        Toast.LENGTH_LONG).show();
                finish();
            }
        }
    }

    private void launchSystemCacheClear() {
        if (clearIntentLaunched) return;
        clearIntentLaunched = true;
        try {
            // Android shows its own confirmation dialog. User consent is mandatory.
            startActivityForResult(new Intent(ACTION_CLEAR_APP_CACHE), REQUEST_CLEAR_CACHE);
        } catch (Exception error) {
            Toast.makeText(this,
                    "Android не смог запустить общую очистку кэша.",
                    Toast.LENGTH_LONG).show();
            finish();
        }
    }

    @Override protected void onResume() {
        super.onResume();
        if (permissionSettingsOpened && !clearIntentLaunched && Build.VERSION.SDK_INT >= 30) {
            if (Environment.isExternalStorageManager()) {
                launchSystemCacheClear();
            } else {
                Toast.makeText(this,
                        "Разрешение не предоставлено. Очищен только кэш Cash Cleaner.",
                        Toast.LENGTH_LONG).show();
                finish();
            }
        }
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_CLEAR_CACHE) {
            Toast.makeText(this,
                    resultCode == RESULT_OK
                            ? "Cash Cleaner: очистка кэша завершена."
                            : "Очистка отменена или не выполнена.",
                    Toast.LENGTH_LONG).show();
            finish();
        }
    }

    private long deleteContents(File directory) {
        if (directory == null || !directory.exists()) return 0L;
        long bytes = 0L;
        File[] children = directory.listFiles();
        if (children == null) return 0L;
        for (File child : children) {
            if (child.isDirectory()) bytes += deleteContents(child);
            long size = child.length();
            if (child.delete()) bytes += size;
        }
        return bytes;
    }

    private String formatBytes(long bytes) {
        if (bytes < 1024L) return bytes + " Б";
        if (bytes < 1024L * 1024L)
            return String.format(java.util.Locale.getDefault(), "%.1f КБ", bytes / 1024.0);
        return String.format(java.util.Locale.getDefault(), "%.1f МБ", bytes / (1024.0 * 1024.0));
    }
}
