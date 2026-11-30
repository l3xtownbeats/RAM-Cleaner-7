package com.booster.ram.ramcleaner;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.Settings;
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

public class CacheMaintenanceActivity extends Activity {
    private LinearLayout appList;
    private EditText search;
    private final List<ApplicationInfo> installed = new ArrayList<>();
    private PackageManager pm;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        pm = getPackageManager();
        buildScreen();
        loadApps();
    }

    private void buildScreen() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(24, 20, 24, 20);
        root.setBackgroundColor(0xFF101820);

        TextView title = text("ОБСЛУЖИВАНИЕ КЭША", 25, 0xFFFFFFFF);
        root.addView(title, params());

        TextView info = text("Android ограничивает автоматическое удаление приватного кэша других приложений. Выберите приложение, чтобы открыть его системную страницу.", 15, 0xFFCFD8E0);
        LinearLayout.LayoutParams ip = params(); ip.topMargin = 10; root.addView(info, ip);

        search = new EditText(this);
        search.setSingleLine(true);
        search.setHint("Поиск приложения");
        search.setTextColor(0xFFFFFFFF);
        search.setHintTextColor(0xFF9EADB9);
        LinearLayout.LayoutParams sp = params(); sp.topMargin = 12; root.addView(search, sp);
        search.addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence s, int st, int c, int a) {}
            public void onTextChanged(CharSequence s, int st, int before, int count) { renderApps(s.toString()); }
            public void afterTextChanged(android.text.Editable e) {}
        });

        Button clearOwn = button("ОЧИСТИТЬ КЭШ RAM CLEANER");
        LinearLayout.LayoutParams cp = params(); cp.topMargin = 10; root.addView(clearOwn, cp);
        clearOwn.setOnClickListener(v -> {
            long bytes = deleteContents(getCacheDir());
            File external = getExternalCacheDir();
            if (external != null) bytes += deleteContents(external);
            Toast.makeText(this, "Удалено данных кэша: " + format(bytes), Toast.LENGTH_LONG).show();
        });

        Button clearAll = button("ЗАПРОСИТЬ ОЧИСТКУ ОБЩЕГО КЭША");
        LinearLayout.LayoutParams ap = params(); ap.topMargin = 8; root.addView(clearAll, ap);
        clearAll.setOnClickListener(v -> requestSystemCacheClear());

        ScrollView scroll = new ScrollView(this);
        appList = new LinearLayout(this);
        appList.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(appList);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, 0, 1f);
        lp.topMargin = 14;
        root.addView(scroll, lp);
        setContentView(root);
    }

    private void loadApps() {
        installed.clear();
        installed.addAll(pm.getInstalledApplications(PackageManager.GET_META_DATA));
        Collections.sort(installed, new Comparator<ApplicationInfo>() {
            public int compare(ApplicationInfo a, ApplicationInfo b) {
                return pm.getApplicationLabel(a).toString().compareToIgnoreCase(pm.getApplicationLabel(b).toString());
            }
        });
        renderApps(search.getText().toString());
    }

    private void renderApps(String filter) {
        if (appList == null) return;
        appList.removeAllViews();
        String q = filter == null ? "" : filter.toLowerCase(Locale.ROOT);
        for (ApplicationInfo app : installed) {
            String name = pm.getApplicationLabel(app).toString();
            if (!name.toLowerCase(Locale.ROOT).contains(q) && !app.packageName.toLowerCase(Locale.ROOT).contains(q)) continue;
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.VERTICAL);
            row.setPadding(10, 8, 10, 8);
            TextView title = text(name, 18, 0xFFFFFFFF);
            row.addView(title, params());
            TextView pkg = text(app.packageName, 12, 0xFF9EADB9);
            row.addView(pkg, params());
            Button open = button("ОТКРЫТЬ НАСТРОЙКИ И ОЧИСТИТЬ КЭШ");
            LinearLayout.LayoutParams bp = params(); bp.topMargin = 4; row.addView(open, bp);
            open.setOnClickListener(v -> openAppInfo(app.packageName));
            appList.addView(row, params());
        }
    }

    private void openAppInfo(String packageName) {
        Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + packageName));
        try { startActivity(intent); }
        catch (Exception e) { Toast.makeText(this, "Не удалось открыть настройки приложения", Toast.LENGTH_SHORT).show(); }
    }

    private void requestSystemCacheClear() {
        if (Build.VERSION.SDK_INT < 30) {
            Toast.makeText(this, "Общая очистка кэша недоступна на этой версии Android. Откройте настройки нужного приложения.", Toast.LENGTH_LONG).show();
            return;
        }
        if (!Environment.isExternalStorageManager()) {
            try {
                Intent permission = new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                        Uri.parse("package:" + getPackageName()));
                startActivity(permission);
            } catch (Exception e) {
                startActivity(new Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION));
            }
            Toast.makeText(this, "Разрешите доступ к управлению всеми файлами и повторите запрос.", Toast.LENGTH_LONG).show();
            return;
        }
        try {
            Intent clear = new Intent("android.intent.action.CLEAR_APP_CACHE");
            startActivity(clear);
        } catch (Exception e) {
            Toast.makeText(this, "Система не предоставила экран общей очистки кэша.", Toast.LENGTH_LONG).show();
        }
    }

    private long deleteContents(File dir) {
        if (dir == null || !dir.exists()) return 0;
        long bytes = 0;
        File[] children = dir.listFiles();
        if (children == null) return 0;
        for (File child : children) {
            if (child.isDirectory()) bytes += deleteContents(child);
            long length = child.length();
            if (child.delete()) bytes += length;
        }
        return bytes;
    }

    private String format(long bytes) {
        if (bytes < 1024) return bytes + " Б";
        if (bytes < 1024 * 1024) return String.format(Locale.getDefault(), "%.1f КБ", bytes / 1024d);
        return String.format(Locale.getDefault(), "%.1f МБ", bytes / (1024d * 1024d));
    }

    private TextView text(String value, int size, int color) {
        TextView v = new TextView(this); v.setText(value); v.setTextSize(size); v.setTextColor(color); return v;
    }
    private Button button(String value) {
        Button b = new Button(this); b.setText(value); b.setAllCaps(false); b.setTextSize(14); b.setMinHeight(54); return b;
    }
    private LinearLayout.LayoutParams params() {
        return new LinearLayout.LayoutParams(-1, -2);
    }
}
