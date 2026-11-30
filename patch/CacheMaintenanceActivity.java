package com.booster.ram.ramcleaner;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Build;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.io.File;
import java.util.Locale;

/** Optional cache screen styled to match the original RAM Cleaner interface. */
public final class CacheMaintenanceActivity extends Activity {
    private static final int BACKGROUND = 0xFF101820;
    private static final int PRIMARY = 0xFFFFFFFF;
    private static final int SECONDARY = 0xFFE0E7EF;
    private static final int MUTED = 0xFF9EADB9;
    private static final int BUTTON = 0xFF263746;
    private TextView result;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(BACKGROUND);
        getWindow().setNavigationBarColor(BACKGROUND);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(BACKGROUND);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setPadding(dp(28), dp(26), dp(28), dp(24));
        scroll.addView(root, new ScrollView.LayoutParams(
                ScrollView.LayoutParams.MATCH_PARENT, ScrollView.LayoutParams.MATCH_PARENT));

        TextView title = text("ОБСЛУЖИВАНИЕ КЭША", 25, PRIMARY, true);
        root.addView(title, matchWrap());

        TextView intro = text("Дополнительный инструмент RAM Cleaner 7", 15, SECONDARY, false);
        LinearLayout.LayoutParams introParams = matchWrap();
        introParams.topMargin = dp(12);
        root.addView(intro, introParams);

        TextView description = text(
                "Здесь можно удалить временные файлы кэша самого RAM Cleaner. Настройки, личные данные и пользовательские файлы не затрагиваются.",
                14, MUTED, false);
        LinearLayout.LayoutParams descParams = matchWrap();
        descParams.topMargin = dp(22);
        root.addView(description, descParams);

        TextView clean = button("ОЧИСТИТЬ КЭШ RAM CLEANER");
        LinearLayout.LayoutParams cleanParams = matchWrap();
        cleanParams.topMargin = dp(24);
        root.addView(clean, cleanParams);
        clean.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View view) { clearOwnCache(); }
        });

        result = text("Ожидание действия", 14, SECONDARY, false);
        LinearLayout.LayoutParams resultParams = matchWrap();
        resultParams.topMargin = dp(14);
        root.addView(result, resultParams);

        TextView limitation = text(
                "Ограничение Android: обычное приложение не может самостоятельно удалять приватный кэш других приложений. Для этого модуля такая операция недоступна; разрешение «Доступ ко всем файлам» не решает эту задачу.",
                13, MUTED, false);
        LinearLayout.LayoutParams limitationParams = matchWrap();
        limitationParams.topMargin = dp(26);
        root.addView(limitation, limitationParams);

        TextView storage = button("ОТКРЫТЬ НАСТРОЙКИ ХРАНИЛИЩА");
        LinearLayout.LayoutParams storageParams = matchWrap();
        storageParams.topMargin = dp(22);
        root.addView(storage, storageParams);
        storage.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View view) {
                try {
                    startActivity(new Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS));
                } catch (Exception first) {
                    try { startActivity(new Intent(Settings.ACTION_SETTINGS)); }
                    catch (Exception ignored) {
                        result.setText("Не удалось открыть настройки Android.");
                    }
                }
            }
        });

        TextView back = button("НАЗАД");
        LinearLayout.LayoutParams backParams = matchWrap();
        backParams.topMargin = dp(12);
        root.addView(back, backParams);
        back.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View view) { finish(); }
        });

        setContentView(scroll);
    }

    private void clearOwnCache() {
        long removed = deleteContents(getCacheDir());
        if (Build.VERSION.SDK_INT >= 19) {
            File[] external = getExternalCacheDirs();
            if (external != null) {
                for (File directory : external) removed += deleteContents(directory);
            }
        } else {
            removed += deleteContents(getExternalCacheDir());
        }
        result.setText("Готово. Удалено временных данных: " + formatBytes(removed));
    }

    private long deleteContents(File directory) {
        if (directory == null || !directory.exists()) return 0L;
        long bytes = 0L;
        File[] children = directory.listFiles();
        if (children == null) return 0L;
        for (File child : children) {
            if (child.isDirectory()) bytes += deleteContents(child);
            long length = child.length();
            if (child.delete()) bytes += length;
        }
        return bytes;
    }

    private String formatBytes(long bytes) {
        if (bytes < 1024L) return bytes + " Б";
        if (bytes < 1024L * 1024L)
            return String.format(Locale.getDefault(), "%.1f КБ", bytes / 1024d);
        return String.format(Locale.getDefault(), "%.1f МБ", bytes / (1024d * 1024d));
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setGravity(Gravity.CENTER);
        if (bold) view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return view;
    }

    private TextView button(String value) {
        TextView view = text(value, 15, PRIMARY, true);
        view.setFocusable(true);
        view.setFocusableInTouchMode(true);
        view.setClickable(true);
        view.setMinHeight(dp(58));
        view.setPadding(dp(14), dp(10), dp(14), dp(10));
        GradientDrawable normal = new GradientDrawable();
        normal.setColor(BUTTON);
        normal.setCornerRadius(dp(6));
        normal.setStroke(dp(1), 0xFF4E6578);
        GradientDrawable focused = new GradientDrawable();
        focused.setColor(0xFF394F63);
        focused.setCornerRadius(dp(6));
        focused.setStroke(dp(2), 0xFFADC4D8);
        android.graphics.drawable.StateListDrawable states =
                new android.graphics.drawable.StateListDrawable();
        states.addState(new int[] { android.R.attr.state_focused }, focused);
        states.addState(new int[] { android.R.attr.state_pressed }, focused);
        states.addState(new int[0], normal);
        view.setBackground(states);
        return view;
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }
}
