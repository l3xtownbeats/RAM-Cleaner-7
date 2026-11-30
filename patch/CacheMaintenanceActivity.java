package com.booster.ram.ramcleaner;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Android-supported cache maintenance. Other apps' private caches are cleared in system settings. */
public class CacheMaintenanceActivity extends Activity {
    private PackageManager packageManager;
    private LinearLayout rows;
    private EditText search;
    private final List<ApplicationInfo> apps = new ArrayList<ApplicationInfo>();

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        packageManager = getPackageManager();
        createScreen();
        reloadApps();
    }

    private void createScreen() {
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(24), dp(18), dp(24), dp(18));
        page.setBackgroundColor(Color.rgb(16, 24, 32));

        TextView title = text("ОБСЛУЖИВАНИЕ КЭША", 25, Color.WHITE);
        title.setGravity(Gravity.CENTER);
        page.addView(title, params());

        TextView hint = text(
                "Выберите приложение. Android откроет его системную страницу: перейдите в «Хранилище» и нажмите «Очистить кэш». " +
                "Сторонние приложения не могут самостоятельно удалять приватный кэш других программ.",
                15, Color.rgb(215, 224, 232));
        LinearLayout.LayoutParams hintParams = params();
        hintParams.topMargin = dp(10);
        page.addView(hint, hintParams);

        search = new EditText(this);
        search.setSingleLine(true);
        search.setTextColor(Color.WHITE);
        search.setHintTextColor(Color.LTGRAY);
        search.setHint("Поиск приложения или пакета");
        LinearLayout.LayoutParams searchParams = params();
        searchParams.topMargin = dp(12);
        page.addView(search, searchParams);
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                renderApps(s == null ? "" : s.toString());
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        Button ownCache = button("ОЧИСТИТЬ КЭШ САМОГО RAM CLEANER");
        LinearLayout.LayoutParams ownParams = params();
        ownParams.topMargin = dp(8);
        page.addView(ownCache, ownParams);
        ownCache.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View view) {
                long removed = deleteContents(getCacheDir());
                File external = getExternalCacheDir();
                if (external != null) removed += deleteContents(external);
                Toast.makeText(CacheMaintenanceActivity.this,
                        "Удалено: " + formatBytes(removed), Toast.LENGTH_LONG).show();
            }
        });

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        rows = new LinearLayout(this);
        rows.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(rows, new ScrollView.LayoutParams(
                ScrollView.LayoutParams.MATCH_PARENT, ScrollView.LayoutParams.WRAP_CONTENT));
        LinearLayout.LayoutParams scrollParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1.0f);
        scrollParams.topMargin = dp(10);
        page.addView(scroll, scrollParams);

        setContentView(page);
    }

    private void reloadApps() {
        apps.clear();
        try {
            apps.addAll(packageManager.getInstalledApplications(0));
            Collections.sort(apps, new Comparator<ApplicationInfo>() {
                @Override public int compare(ApplicationInfo a, ApplicationInfo b) {
                    return packageManager.getApplicationLabel(a).toString()
                            .compareToIgnoreCase(packageManager.getApplicationLabel(b).toString());
                }
            });
            renderApps(search.getText().toString());
        } catch (RuntimeException error) {
            Toast.makeText(this, "Не удалось получить список приложений", Toast.LENGTH_LONG).show();
        }
    }

    private void renderApps(String filter) {
        if (rows == null) return;
        rows.removeAllViews();
        String query = filter == null ? "" : filter.toLowerCase(Locale.getDefault());
        for (final ApplicationInfo app : apps) {
            final String appName = packageManager.getApplicationLabel(app).toString();
            final String packageName = app.packageName;
            if (!appName.toLowerCase(Locale.getDefault()).contains(query)
                    && !packageName.toLowerCase(Locale.getDefault()).contains(query)) continue;

            LinearLayout item = new LinearLayout(this);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setPadding(dp(8), dp(7), dp(8), dp(7));

            TextView name = text(appName, 18, Color.WHITE);
            item.addView(name, params());

            TextView pkg = text(packageName, 12, Color.LTGRAY);
            item.addView(pkg, params());

            Button open = button("ОТКРЫТЬ НАСТРОЙКИ ПРИЛОЖЕНИЯ");
            LinearLayout.LayoutParams openParams = params();
            openParams.topMargin = dp(4);
            item.addView(open, openParams);
            open.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View view) {
                    openApplicationSettings(packageName);
                }
            });

            LinearLayout.LayoutParams itemParams = params();
            itemParams.bottomMargin = dp(4);
            rows.addView(item, itemParams);
        }
    }

    private void openApplicationSettings(String packageName) {
        try {
            Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:" + packageName));
            startActivity(intent);
        } catch (Exception error) {
            Toast.makeText(this, "Системные настройки этого приложения недоступны",
                    Toast.LENGTH_SHORT).show();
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
            return String.format(Locale.getDefault(), "%.1f КБ", bytes / 1024.0);
        return String.format(Locale.getDefault(), "%.1f МБ", bytes / (1024.0 * 1024.0));
    }

    private TextView text(String value, int size, int color) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        return view;
    }

    private Button button(String value) {
        Button view = new Button(this);
        view.setText(value);
        view.setTextSize(14);
        view.setAllCaps(false);
        view.setFocusable(true);
        view.setMinHeight(dp(52));
        return view;
    }

    private LinearLayout.LayoutParams params() {
        return new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    @Override protected void onResume() {
        super.onResume();
        if (packageManager != null && rows != null) reloadApps();
    }
}
