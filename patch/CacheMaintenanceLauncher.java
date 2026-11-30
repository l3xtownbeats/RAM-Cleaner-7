package com.booster.ram.ramcleaner;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.PopupWindow;
import android.widget.TextView;

/**
 * Compact overlay control. Holding OK/ENTER on Android TV opens a side panel.
 * Original MainActivity and its RAM-cleaning implementation are not modified.
 */
public final class CacheMaintenanceLauncher {
    private static final String TAG = "ramcleaner.cash.cleaner.button";
    private static final int KEY_LONG_PRESS = 1;
    private CacheMaintenanceLauncher() {}

    public static void install(final Activity activity) {
        try {
            View contentView = activity.findViewById(android.R.id.content);
            if (!(contentView instanceof FrameLayout)) return;
            final FrameLayout content = (FrameLayout) contentView;
            if (content.findViewWithTag(TAG) != null) return;

            final HoldMenuButton button = new HoldMenuButton(activity);
            button.setTag(TAG);
            button.setText("CC");
            button.setContentDescription("Cash Cleaner — очистка кэша");
            button.setTextSize(12);
            button.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
            button.setTextColor(Color.WHITE);
            button.setGravity(Gravity.CENTER);
            button.setSingleLine(true);
            button.setPadding(0, 0, 0, 0);
            button.setFocusable(true);
            button.setClickable(true);

            GradientDrawable shape = new GradientDrawable();
            shape.setColor(Color.rgb(31, 126, 82));
            shape.setCornerRadius(dp(activity, 22));
            shape.setStroke(dp(activity, 1), Color.rgb(115, 220, 160));
            button.setBackground(shape);

            button.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View view) {
                    // Short OK/click runs the cleaner directly.
                    launchCashKiller(activity);
                }
            });
            button.setOnLongClickListener(new View.OnLongClickListener() {
                @Override public boolean onLongClick(View view) {
                    showSideFunctions(activity, button);
                    return true;
                }
            });

            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                    dp(activity, 44), dp(activity, 44),
                    Gravity.BOTTOM | Gravity.RIGHT);
            lp.rightMargin = dp(activity, 10);
            lp.bottomMargin = dp(activity, 10);
            content.addView(button, lp);
        } catch (Throwable ignored) {
            // Optional cache UI must never interfere with the original RAM cleaner.
        }
    }

    /** Android TV remotes send repeated DPAD_CENTER/ENTER key-down events while held. */
    private static final class HoldMenuButton extends TextView {
        private boolean holdHandled;

        HoldMenuButton(Activity activity) { super(activity); }

        @Override public boolean onKeyDown(int keyCode, KeyEvent event) {
            if (isOkKey(keyCode) && event.getRepeatCount() > 0) {
                if (!holdHandled) {
                    holdHandled = true;
                    Object context = getContext();
                    if (context instanceof Activity) {
                        showSideFunctions((Activity) context, this);
                    }
                }
                return true;
            }
            return super.onKeyDown(keyCode, event);
        }

        @Override public boolean onKeyUp(int keyCode, KeyEvent event) {
            if (isOkKey(keyCode) && holdHandled) {
                holdHandled = false;
                return true;
            }
            return super.onKeyUp(keyCode, event);
        }

        @Override public boolean onKeyLongPress(int keyCode, KeyEvent event) {
            if (isOkKey(keyCode)) {
                holdHandled = true;
                Object context = getContext();
                if (context instanceof Activity) {
                    showSideFunctions((Activity) context, this);
                }
                return true;
            }
            return super.onKeyLongPress(keyCode, event);
        }

        private static boolean isOkKey(int keyCode) {
            return keyCode == KeyEvent.KEYCODE_DPAD_CENTER
                    || keyCode == KeyEvent.KEYCODE_ENTER
                    || keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER;
        }
    }

    /** Side panel is visually matched to the green control and the dark app-window style. */
    private static void showSideFunctions(final Activity activity, View anchor) {
        if (activity.isFinishing()) return;

        LinearLayout panel = new LinearLayout(activity);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(activity, 10), dp(activity, 9),
                dp(activity, 10), dp(activity, 9));

        GradientDrawable panelBackground = new GradientDrawable();
        panelBackground.setColor(Color.rgb(27, 31, 35));
        panelBackground.setCornerRadius(dp(activity, 9));
        panelBackground.setStroke(dp(activity, 1), Color.rgb(75, 151, 111));
        panel.setBackground(panelBackground);

        TextView heading = new TextView(activity);
        heading.setText("ДОПОЛНИТЕЛЬНЫЕ ФУНКЦИИ");
        heading.setTextColor(Color.rgb(174, 190, 181));
        heading.setTextSize(10);
        heading.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        heading.setPadding(dp(activity, 8), dp(activity, 3),
                dp(activity, 8), dp(activity, 8));
        panel.addView(heading);

        TextView cashKiller = new TextView(activity);
        cashKiller.setText("Cash Killer\nОчистка кэша");
        cashKiller.setTextColor(Color.WHITE);
        cashKiller.setTextSize(14);
        cashKiller.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        cashKiller.setGravity(Gravity.CENTER_VERTICAL);
        cashKiller.setPadding(dp(activity, 12), dp(activity, 9),
                dp(activity, 12), dp(activity, 9));
        cashKiller.setFocusable(true);
        cashKiller.setClickable(true);

        GradientDrawable itemBackground = new GradientDrawable();
        itemBackground.setColor(Color.rgb(39, 105, 75));
        itemBackground.setCornerRadius(dp(activity, 6));
        cashKiller.setBackground(itemBackground);
        cashKiller.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View view) {
                launchCashKiller(activity);
            }
        });
        panel.addView(cashKiller, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        final PopupWindow popup = new PopupWindow(panel, dp(activity, 224),
                ViewGroup.LayoutParams.WRAP_CONTENT, true);
        popup.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
        popup.setOutsideTouchable(true);
        popup.setElevation(dp(activity, 10));
        popup.setFocusable(true);

        int[] location = new int[2];
        anchor.getLocationOnScreen(location);
        int screenWidth = activity.getResources().getDisplayMetrics().widthPixels;
        int panelWidth = dp(activity, 224);
        int x = location[0] + anchor.getWidth() + dp(activity, 8);
        if (x + panelWidth > screenWidth) {
            x = location[0] - panelWidth - dp(activity, 8);
        }
        if (x < dp(activity, 4)) x = dp(activity, 4);
        int y = location[1] - dp(activity, 6);
        popup.showAtLocation(anchor, Gravity.TOP | Gravity.LEFT, x, Math.max(dp(activity, 4), y));
        cashKiller.requestFocus();
    }

    private static void launchCashKiller(Activity activity) {
        activity.startActivity(new Intent(activity, CacheMaintenanceActivity.class));
    }

    private static int dp(Activity activity, int value) {
        return (int) (value * activity.getResources().getDisplayMetrics().density + 0.5f);
    }
}
