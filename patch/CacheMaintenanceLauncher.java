package com.booster.ram.ramcleaner;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;

/**
 * Adds one compact floating button over the original screen.
 * It does not add rows or alter the original screen's measured layout.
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

            Button button = new Button(activity);
            button.setTag(TAG);
            button.setText("Cash Cleaner");
            button.setTextSize(13);
            button.setAllCaps(false);
            button.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
            button.setTextColor(Color.WHITE);
            button.setMinHeight(0);
            button.setMinimumHeight(0);
            button.setMinWidth(0);
            button.setMinimumWidth(0);
            button.setPadding(dp(activity, 14), 0, dp(activity, 14), 0);
            button.setGravity(Gravity.CENTER);
            button.setFocusable(true);

            GradientDrawable shape = new GradientDrawable();
            shape.setColor(Color.rgb(31, 126, 82));
            shape.setCornerRadius(dp(activity, 20));
            shape.setStroke(dp(activity, 1), Color.rgb(115, 220, 160));
            button.setBackground(shape);

            button.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View view) {
                    activity.startActivity(new Intent(activity, CacheMaintenanceActivity.class));
                }
            });

            // Overlay only: never append to the original LinearLayout/RelativeLayout.
            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, dp(activity, 40),
                    Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
            lp.bottomMargin = dp(activity, 8);
            content.addView(button, lp);
        } catch (Throwable ignored) {
            // The original RAM cleaner must continue to work if the optional button fails.
        }
    }

    private static int dp(Activity activity, int value) {
        return (int) (value * activity.getResources().getDisplayMetrics().density + 0.5f);
    }
}
