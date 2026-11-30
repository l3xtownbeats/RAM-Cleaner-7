package com.booster.ram.ramcleaner;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.os.Handler;
import android.os.Looper;
import android.view.Window;
import android.widget.LinearLayout;
import android.widget.PopupWindow;
import android.widget.TextView;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;

/**
 * Opens an optional-functions menu only after a long OK/ENTER press.
 * No permanent overlay is added to the original screen.
 * Original MainActivity and its RAM-cleaning implementation are not modified.
 */
public final class CacheMaintenanceLauncher {
    private CacheMaintenanceLauncher() {}

    public static void install(Activity activity) {
        try {
            Window window = activity.getWindow();
            Window.Callback current = window.getCallback();
            if (current == null) return;

            if (Proxy.isProxyClass(current.getClass())) {
                InvocationHandler existing = Proxy.getInvocationHandler(current);
                if (existing instanceof HoldOkInterceptor) return;
            }

            HoldOkInterceptor interceptor = new HoldOkInterceptor(activity, current);
            interceptor.installTouchLongPress();
            Window.Callback wrapped = (Window.Callback) Proxy.newProxyInstance(
                    CacheMaintenanceLauncher.class.getClassLoader(),
                    new Class<?>[] { Window.Callback.class },
                    interceptor);
            window.setCallback(wrapped);
        } catch (Throwable ignored) {
            // The optional feature must never interfere with the original RAM cleaner.
        }
    }

    public static void uninstall(Activity activity) {
        try {
            Window window = activity.getWindow();
            Window.Callback current = window.getCallback();
            if (current != null && Proxy.isProxyClass(current.getClass())) {
                InvocationHandler handler = Proxy.getInvocationHandler(current);
                if (handler instanceof HoldOkInterceptor) {
                    HoldOkInterceptor interceptor = (HoldOkInterceptor) handler;
                    interceptor.dismissMenu();
                    window.setCallback(interceptor.delegate);
                }
            }
        } catch (Throwable ignored) {
            // Cleanup is best-effort and does not affect the original activity.
        }
    }

    /**
     * Intercepts only repeated/long OK events. A normal short OK press is delegated
     * unchanged to the original activity and its focused control.
     */
    private static final class HoldOkInterceptor implements InvocationHandler {
        private final Activity activity;
        private final Window.Callback delegate;
        private boolean holdHandled;
        private PopupWindow menu;
        private final Handler uiHandler = new Handler(Looper.getMainLooper());
        private int touchSearchAttempts;

        HoldOkInterceptor(Activity activity, Window.Callback delegate) {
            this.activity = activity;
            this.delegate = delegate;
        }

        /** Attach long-touch handling to the existing RAM button without replacing
         * its original short-click listener. */
        void installTouchLongPress() {
            if (activity.isFinishing()) return;
            activity.getWindow().getDecorView().post(new Runnable() {
                @Override public void run() {
                    View target = findRamButton((ViewGroup) activity.getWindow().getDecorView());
                    if (target != null) {
                        target.setOnLongClickListener(new View.OnLongClickListener() {
                            @Override public boolean onLongClick(View view) {
                                showAdditionalFunctions();
                                return true;
                            }
                        });
                    } else if (touchSearchAttempts++ < 12 && !activity.isFinishing()) {
                        uiHandler.postDelayed(new Runnable() {
                            @Override public void run() { installTouchLongPress(); }
                        }, 250L);
                    }
                }
            });
        }

        private View findRamButton(ViewGroup parent) {
            for (int i = 0; i < parent.getChildCount(); i++) {
                View child = parent.getChildAt(i);
                if (isRamButton(child)) return child;
                if (child instanceof ViewGroup) {
                    View found = findRamButton((ViewGroup) child);
                    if (found != null) return found;
                }
            }
            return null;
        }

        private boolean isRamButton(View view) {
            if (!view.isClickable()) return false;
            CharSequence label = null;
            if (view instanceof TextView) label = ((TextView) view).getText();
            if (label == null || label.length() == 0) label = view.getContentDescription();
            if (label == null) return false;
            String value = label.toString().toLowerCase(java.util.Locale.ROOT).replace('ё', 'е');
            boolean clean = value.contains("очист") || value.contains("clean") || value.contains("убрат");
            boolean ram = value.contains("ram") || value.contains("оператив") || value.contains("памят");
            return clean && ram;
        }
        @Override public Object invoke(Object proxy, Method method, Object[] args)
                throws Throwable {
            String name = method.getName();

            if ("dispatchKeyEvent".equals(name) && args != null
                    && args.length == 1 && args[0] instanceof KeyEvent) {
                KeyEvent event = (KeyEvent) args[0];
                int keyCode = event.getKeyCode();

                if (isOkKey(keyCode)) {
                    if (event.getAction() == KeyEvent.ACTION_DOWN
                            && (event.getRepeatCount() > 0 || event.isLongPress())) {
                        if (!holdHandled) {
                            holdHandled = true;
                            showAdditionalFunctions();
                        }
                        return true;
                    }

                    if (event.getAction() == KeyEvent.ACTION_UP && holdHandled) {
                        holdHandled = false;
                        return true;
                    }
                }
            }

            // Keep every other Window.Callback method and every short key press intact.
            try {
                return method.invoke(delegate, args);
            } catch (InvocationTargetException error) {
                throw error.getCause();
            }
        }

        private void showAdditionalFunctions() {
            if (activity.isFinishing() || menu != null && menu.isShowing()) return;

            LinearLayout panel = new LinearLayout(activity);
            panel.setOrientation(LinearLayout.VERTICAL);
            panel.setPadding(dp(12), dp(10), dp(12), dp(12));

            GradientDrawable panelBackground = new GradientDrawable();
            panelBackground.setColor(Color.rgb(27, 31, 35));
            panelBackground.setCornerRadius(dp(10));
            panelBackground.setStroke(dp(1), Color.rgb(75, 151, 111));
            panel.setBackground(panelBackground);

            TextView heading = new TextView(activity);
            heading.setText("ДОПОЛНИТЕЛЬНЫЕ ФУНКЦИИ");
            heading.setTextColor(Color.rgb(174, 190, 181));
            heading.setTextSize(10);
            heading.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
            heading.setPadding(dp(4), dp(1), dp(4), dp(9));
            panel.addView(heading, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

            TextView cashKiller = new TextView(activity);
            cashKiller.setText("01  Cash Killer Cleaner");
            cashKiller.setContentDescription("01 Cash Killer Cleaner — очистка кэша");
            cashKiller.setTextColor(Color.WHITE);
            cashKiller.setTextSize(15);
            cashKiller.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
            cashKiller.setGravity(Gravity.CENTER_VERTICAL);
            cashKiller.setSingleLine(true);
            cashKiller.setPadding(dp(13), 0, dp(13), 0);
            cashKiller.setFocusable(true);
            cashKiller.setFocusableInTouchMode(true);
            cashKiller.setClickable(true);
            cashKiller.setBackground(createButtonBackground());

            cashKiller.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View view) {
                    dismissMenu();
                    activity.startActivity(new Intent(
                            activity, CacheMaintenanceActivity.class));
                }
            });

            panel.addView(cashKiller, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(52)));

            int screenWidth = activity.getResources().getDisplayMetrics().widthPixels;
            int panelWidth = Math.min(dp(286), Math.max(dp(220), screenWidth - dp(28)));
            menu = new PopupWindow(panel, panelWidth,
                    ViewGroup.LayoutParams.WRAP_CONTENT, true);
            menu.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(
                    Color.TRANSPARENT));
            menu.setOutsideTouchable(true);
            menu.setTouchable(true);
            menu.setFocusable(true);
            menu.setElevation(dp(12));
            menu.setOnDismissListener(new PopupWindow.OnDismissListener() {
                @Override public void onDismiss() {
                    menu = null;
                    holdHandled = false;
                }
            });

            // Show temporarily in the upper-right corner, away from the screen centre.
            int x = Math.max(dp(8), screenWidth - panelWidth - dp(16));
            menu.showAtLocation(activity.getWindow().getDecorView(),
                    Gravity.TOP | Gravity.LEFT, x, dp(54));
            cashKiller.requestFocus();
        }

        void dismissMenu() {
            if (menu != null) {
                PopupWindow current = menu;
                menu = null;
                if (current.isShowing()) current.dismiss();
            }
        }

        private int dp(int value) {
            return (int) (value * activity.getResources().getDisplayMetrics().density + 0.5f);
        }

        private static boolean isOkKey(int keyCode) {
            return keyCode == KeyEvent.KEYCODE_DPAD_CENTER
                    || keyCode == KeyEvent.KEYCODE_ENTER
                    || keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER;
        }

        private android.graphics.drawable.Drawable createButtonBackground() {
            StateListDrawable states = new StateListDrawable();
            states.addState(new int[] { android.R.attr.state_focused },
                    rounded(Color.rgb(55, 139, 94), Color.rgb(151, 220, 174)));
            states.addState(new int[] { android.R.attr.state_pressed },
                    rounded(Color.rgb(44, 119, 80), Color.rgb(120, 190, 145)));
            states.addState(new int[0],
                    rounded(Color.rgb(39, 105, 75), Color.rgb(75, 151, 111)));
            return states;
        }

        private GradientDrawable rounded(int fill, int stroke) {
            GradientDrawable shape = new GradientDrawable();
            shape.setColor(fill);
            shape.setCornerRadius(dp(7));
            shape.setStroke(dp(1), stroke);
            return shape;
        }
    }
}
