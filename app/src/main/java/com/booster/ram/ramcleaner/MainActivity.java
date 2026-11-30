package com.booster.ram.ramcleaner;

import android.app.Activity;
import android.app.ActivityManager;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {
    private ActivityManager activityManager;
    private TextView memoryText;
    private ProgressBar memoryProgress;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        activityManager = (ActivityManager) getSystemService(ACTIVITY_SERVICE);
        buildScreen();
        updateMemory();
    }

    private void buildScreen() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setPadding(36, 28, 36, 28);
        root.setBackgroundColor(0xFF101820);

        TextView title = label("RAM CLEANER 7", 28, 0xFFFFFFFF);
        root.addView(title, matchWrap());

        memoryText = label("Загрузка информации о памяти…", 20, 0xFFE0E7EF);
        LinearLayout.LayoutParams gap = matchWrap();
        gap.topMargin = 24;
        root.addView(memoryText, gap);

        memoryProgress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        memoryProgress.setMax(100);
        LinearLayout.LayoutParams progressParams = matchWrap();
        progressParams.topMargin = 12;
        root.addView(memoryProgress, progressParams);

        Button cleanRam = button("ОЧИСТИТЬ ОПЕРАТИВНУЮ ПАМЯТЬ");
        LinearLayout.LayoutParams buttonParams = matchWrap();
        buttonParams.topMargin = 28;
        root.addView(cleanRam, buttonParams);
        cleanRam.setOnClickListener(v -> cleanRam());

        Button cache = button("ОБСЛУЖИВАНИЕ КЭША");
        LinearLayout.LayoutParams cacheParams = matchWrap();
        cacheParams.topMargin = 14;
        root.addView(cache, cacheParams);
        cache.setOnClickListener(v -> startActivity(new Intent(this, CacheMaintenanceActivity.class)));

        TextView note = label("Очистка RAM завершает фоновые процессы. Android может запускать их повторно.", 14, 0xFF9EADB9);
        LinearLayout.LayoutParams noteParams = matchWrap();
        noteParams.topMargin = 22;
        root.addView(note, noteParams);
        setContentView(root);
    }

    private void cleanRam() {
        int stopped = 0;
        PackageManager pm = getPackageManager();
        List<ApplicationInfo> apps = pm.getInstalledApplications(PackageManager.GET_META_DATA);
        for (ApplicationInfo app : apps) {
            if (!getPackageName().equals(app.packageName)) {
                try {
                    activityManager.killBackgroundProcesses(app.packageName);
                    stopped++;
                } catch (SecurityException ignored) { }
            }
        }
        updateMemory();
        Toast.makeText(this, "Команда очистки отправлена: " + stopped + " приложений", Toast.LENGTH_LONG).show();
    }

    private void updateMemory() {
        ActivityManager.MemoryInfo info = new ActivityManager.MemoryInfo();
        activityManager.getMemoryInfo(info);
        long total = info.totalMem;
        long available = info.availMem;
        long used = Math.max(0, total - available);
        int percent = total == 0 ? 0 : (int) (used * 100L / total);
        memoryProgress.setProgress(percent);
        memoryText.setText(String.format(Locale.getDefault(),
                "Занято: %s из %s\nСвободно: %s (%d%% занято)",
                formatBytes(used), formatBytes(total), formatBytes(available), percent));
    }

    private String formatBytes(long bytes) {
        return String.format(Locale.getDefault(), "%.1f ГБ", bytes / (1024d * 1024d * 1024d));
    }

    private TextView label(String text, int size, int color) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setGravity(Gravity.CENTER);
        return view;
    }

    private Button button(String text) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextSize(17);
        b.setAllCaps(false);
        b.setFocusable(true);
        b.setMinHeight(64);
        return b;
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
    }

    @Override protected void onResume() {
        super.onResume();
        if (memoryText != null) updateMemory();
    }
}
