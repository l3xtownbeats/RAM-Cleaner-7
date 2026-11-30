package com.booster.ram.ramcleaner;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.PopupMenu;
import android.widget.TextView;

/**
 * Compact overlay control. Long-pressing OK on Android TV opens the extra-functions menu.
 * Original MainActivity and its RAM-cleaning implementation are not modified.
 */
public final class CacheMaintenanceLauncher {
    private static final String TAG = "ramcleaner.cash.cleaner.button";
    private CacheMaintenanceLauncher() {}

    public static void install(final Activity activity) {
        try {
            View contentView = activity.findViewById(android.R.id.content);
            if (!(contentView instanceof FrameLayout)) return;
            final FrameLayout content = (FrameLayout) contentView;
            if (content.findViewWithTag(TAG) != null) return;

            final TextView button = new TextView(activity);
            button.setTag(TAG);
            button.setText("Cash Cleaner");
            button.setTextSize(13);
            button.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
            button.setTextColor(Color.WHITE);
            button.setGravity(Gravity.CENTER);
            button.setSingleLine(true);
            button.setPadding(dp(activity, 14), 0, dp(activity, 14), 0);
            button.setFocusable(true);
            button.setClickable(true);

            GradientDrawable shape = new GradientDrawable();
            shape.setColor(Color.rgb(31, 126, 82));
            shape.setCornerRadius(dp(activity, 20));
            shape.setStroke(dp(activity, 1), Color.rgb(115, 220, 160));
            button.setBackground(shape);

            // Short OK/click retains the one-tap cleaner behavior.
            button.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View view) {
                    launchCashKiller(activity);
                }
            });

            // Hold OK on the TV remote to reveal additional functions.
            button.setOnLongClickListener(new View.OnLongClickListener() {
                @Override public boolean onLongClick(View view) {
                    showExtraFunctions(activity, button);
                    return true;
                }
            });

            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, dp(activity, 40),
                    Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
            lp.bottomMargin = dp(activity, 8);
            content.addView(button, lp);
        } catch (Throwable ignored) {
            // Optional cache UI must never interfere with the original RAM cleaner.
        }
    }

    private static void showExtraFunctions(final Activity activity, View anchor) {
        PopupMenu menu = new PopupMenu(activity, anchor);
        android.view.MenuItem item = menu.getMenu().add("Cash Killer — очистка кэша");
        item.setOnMenuItemClickListener(new android.view.MenuItem.OnMenuItemClickListener() {
            @Override public boolean onMenuItemClick(android.view.MenuItem selected) {
                launchCashKiller(activity);
                return true;
            }
        });
        menu.show();
    }

    private static void launchCashKiller(Activity activity) {
        activity.startActivity(new Intent(activity, CacheMaintenanceActivity.class));
    }

    private static int dp(Activity activity, int value) {
        return (int) (value * activity.getResources().getDisplayMetrics().density + 0.5f);
    }
}
