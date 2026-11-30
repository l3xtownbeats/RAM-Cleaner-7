package com.booster.ram.ramcleaner;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.File;
import java.util.Locale;

/**
 * Compact dialog-style Cash Killer Cleaner screen.
 * Visual tokens intentionally match CacheMaintenanceLauncher.
 */
public final class CacheMaintenanceActivity extends Activity {
    private static final int BACKGROUND = 0xFF101820;
    private static final int PRIMARY = Color.WHITE;
    private static final int SECONDARY = 0xFFCFD8E0;
    private static final int MUTED = 0xFF9EADB9;
    private static final int BUTTON = 0xFF253645;
    private TextView result;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        Window window = getWindow();
        window.setBackgroundDrawableResource(android.R.color.transparent);
        window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        WindowManager.LayoutParams attributes = window.getAttributes();
        attributes.dimAmount = 0.68f;
        window.setAttributes(attributes);
        if (Build.VERSION.SDK_INT >= 21) {
            window.setStatusBarColor(BACKGROUND);
            window.setNavigationBarColor(BACKGROUND);
        }

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(Color.TRANSPARENT);

        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(24), dp(22), dp(24), dp(22));
        GradientDrawable panelBg = new GradientDrawable();
        panelBg.setColor(BACKGROUND);
        panelBg.setCornerRadius(dp(10));
        panelBg.setStroke(dp(1), 0xFF3A4C5B);
        panel.setBackground(panelBg);
        if (Build.VERSION.SDK_INT >= 21) panel.setElevation(dp(14));

        TextView brand = text("RAM CLEANER", 15, PRIMARY, true);
        panel.addView(brand, matchWrap());

        TextView heading = text("CASH KILLER CLEANER", 21, PRIMARY, true);
        LinearLayout.LayoutParams headingParams = matchWrap();
        headingParams.topMargin = dp(24);
        panel.addView(heading, headingParams);

        TextView description = text(
                "Очистка временных файлов кэша приложения RAM Cleaner.",
                14, SECONDARY, false);
        LinearLayout.LayoutParams descriptionParams = matchWrap();
        descriptionParams.topMargin = dp(9);
        panel.addView(description, descriptionParams);

        View accent = new View(this);
        GradientDrawable accentBg = new GradientDrawable();
        accentBg.setColor(0xFF6F97B5);
        accentBg.setCornerRadius(dp(2));
        accent.setBackground(accentBg);
        LinearLayout.LayoutParams accentParams = new LinearLayout.LayoutParams(dp(54), dp(3));
        accentParams.topMargin = dp(20);
        panel.addView(accent, accentParams);

        TextView clean = button("ОЧИСТИТЬ КЭШ RAM CLEANER");
        LinearLayout.LayoutParams cleanParams = matchWrap();
        cleanParams.topMargin = dp(22);
        panel.addView(clean, cleanParams);
        clean.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View view) {
                view.setEnabled(false);
                clearOwnCache();
                view.setEnabled(true);
            }
        });

        result = text("Ожидание действия", 13, SECONDARY, false);
        LinearLayout.LayoutParams resultParams = matchWrap();
        resultParams.topMargin = dp(13);
        panel.addView(result, resultParams);

        TextView limitation = text(
                "Android не разрешает обычным приложениям удалять приватный кэш других приложений. Здесь очищается только кэш RAM Cleaner; настройки и пользовательские данные не затрагиваются.",
                12, MUTED, false);
        LinearLayout.LayoutParams limitationParams = matchWrap();
        limitationParams.topMargin = dp(22);
        panel.addView(limitation, limitationParams);

        TextView storage = button("НАСТРОЙКИ ХРАНИЛИЩА ANDROID");
        LinearLayout.LayoutParams storageParams = matchWrap();
        storageParams.topMargin = dp(18);
        panel.addView(storage, storageParams);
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

        TextView back = button("ЗАКРЫТЬ");
        LinearLayout.LayoutParams backParams = matchWrap();
        backParams.topMargin = dp(10);
        panel.addView(back, backParams);
        back.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View view) { finish(); }
        });

        scroll.addView(panel, new ScrollView.LayoutParams(
                ScrollView.LayoutParams.MATCH_PARENT, ScrollView.LayoutParams.WRAP_CONTENT));
        setContentView(scroll);

        int screenWidth = getResources().getDisplayMetrics().widthPixels;
        int availableWidth = Math.max(dp(240), screenWidth - dp(36));
        int dialogWidth = Math.min(availableWidth, dp(560));
        window.setLayout(dialogWidth, WindowManager.LayoutParams.WRAP_CONTENT);
        window.setGravity(Gravity.CENTER);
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
        result.setText("Очистка завершена. Удалено: " + formatBytes(removed));
    }

    private long deleteContents(File directory) {
        if (directory == null || !directory.exists()) return 0L;
        long bytes = 0L;
        File[] children = directory.listFiles();
        if (children == null) return 0L;
        for (File child : children) {
            if (child.isDirectory()) bytes += deleteContents(child);
            long length = child.isFile() ? child.length() : 0L;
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
        TextView view = text(value, 14, PRIMARY, true);
        view.setFocusable(true);
        view.setFocusableInTouchMode(true);
        view.setClickable(true);
        view.setMinHeight(dp(54));
        view.setPadding(dp(12), dp(9), dp(12), dp(9));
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
