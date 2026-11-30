package com.booster.ram.ramcleaner;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.RelativeLayout;

/** Adds a cache-maintenance entry point to the original app screen after setContentView(). */
public final class CacheMaintenanceLauncher {
    private static final String TAG = "ramcleaner.cache.entry";

    private CacheMaintenanceLauncher() {}

    public static void install(final Activity activity) {
        try {
            View contentView = activity.findViewById(android.R.id.content);
            if (!(contentView instanceof ViewGroup)) return;
            final ViewGroup content = (ViewGroup) contentView;
            if (content.findViewWithTag(TAG) != null) return;

            Button button = new Button(activity);
            button.setTag(TAG);
            button.setText("ОБСЛУЖИВАНИЕ КЭША");
            button.setTextSize(14);
            button.setAllCaps(false);
            button.setTextColor(Color.WHITE);
            button.setFocusable(true);
            button.setMinHeight(dp(activity, 52));
            button.setPadding(dp(activity, 18), dp(activity, 8),
                    dp(activity, 18), dp(activity, 8));
            button.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View view) {
                    activity.startActivity(new Intent(activity, CacheMaintenanceActivity.class));
                }
            });

            ViewGroup root = content.getChildCount() > 0 && content.getChildAt(0) instanceof ViewGroup
                    ? (ViewGroup) content.getChildAt(0) : content;

            if (root instanceof LinearLayout) {
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                lp.topMargin = dp(activity, 8);
                lp.leftMargin = dp(activity, 12);
                lp.rightMargin = dp(activity, 12);
                ((LinearLayout) root).addView(button, lp);
            } else if (root instanceof RelativeLayout) {
                RelativeLayout.LayoutParams lp = new RelativeLayout.LayoutParams(
                        dp(activity, 230), ViewGroup.LayoutParams.WRAP_CONTENT);
                lp.addRule(RelativeLayout.ALIGN_PARENT_BOTTOM);
                lp.addRule(RelativeLayout.ALIGN_PARENT_RIGHT);
                lp.bottomMargin = dp(activity, 12);
                lp.rightMargin = dp(activity, 12);
                ((RelativeLayout) root).addView(button, lp);
            } else {
                FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                        dp(activity, 230), ViewGroup.LayoutParams.WRAP_CONTENT,
                        Gravity.BOTTOM | Gravity.RIGHT);
                lp.bottomMargin = dp(activity, 12);
                lp.rightMargin = dp(activity, 12);
                content.addView(button, lp);
            }
        } catch (Throwable ignored) {
            // The original RAM-cleaning screen must remain usable if this optional entry cannot be added.
        }
    }

    private static int dp(Activity activity, int value) {
        return (int) (value * activity.getResources().getDisplayMetrics().density + 0.5f);
    }
}
