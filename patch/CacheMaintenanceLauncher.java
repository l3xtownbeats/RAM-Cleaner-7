package com.booster.ram.ramcleaner;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.view.animation.AlphaAnimation;
import android.view.animation.Animation;
import android.view.animation.AnimationSet;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.ScaleAnimation;
import android.widget.FrameLayout;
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

        /** Bind to the exact RAM display container from the original APK.
         * Its resource ID is R.id.ram_frame (0x7f070005); the old text search
         * could never reliably identify the original touch area. */
        void installTouchLongPress() {
            if (activity.isFinishing()) return;
            activity.getWindow().getDecorView().post(new Runnable() {
                @Override public void run() {
                    int id = activity.getResources().getIdentifier(
                            "ram_frame", "id", activity.getPackageName());
                    View target = id == 0 ? null : activity.findViewById(id);
                    if (target != null) {
                        attachLongPress(target);
                    } else if (touchSearchAttempts++ < 20 && !activity.isFinishing()) {
                        uiHandler.postDelayed(new Runnable() {
                            @Override public void run() { installTouchLongPress(); }
                        }, 250L);
                    }
                }
            });
        }

        private void attachLongPress(View view) {
            view.setOnLongClickListener(new View.OnLongClickListener() {
                @Override public boolean onLongClick(View pressed) {
                    showAdditionalFunctions();
                    return true;
                }
            });
            if (view instanceof ViewGroup) {
                ViewGroup group = (ViewGroup) view;
                for (int i = 0; i < group.getChildCount(); i++) {
                    attachLongPress(group.getChildAt(i));
                }
            }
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
                    cashKiller.setEnabled(false);
                    closeMenuSmoothlyAndLaunch();
                }
            });

            panel.addView(cashKiller, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(52)));

            // Full-window overlay: exactly follows the original app window bounds.
            FrameLayout fullWindow = new FrameLayout(activity);
            fullWindow.setLayoutParams(new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT));
            fullWindow.setBackground(new ColorDrawable(0x66000000));

            LinearLayout.LayoutParams panelParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT);
            panel.setLayoutParams(panelParams);
            panel.setPadding(dp(20), dp(20), dp(20), dp(20));
            panel.setBackgroundColor(Color.rgb(27, 31, 35));
            fullWindow.addView(panel, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT));

            menu = new PopupWindow(fullWindow,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT, true);
            menu.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            // Keep the full-screen menu open during inactivity and ignore outside taps.
            menu.setOutsideTouchable(false);
            menu.setTouchable(true);
            menu.setFocusable(true);
            menu.setOnDismissListener(new PopupWindow.OnDismissListener() {
                @Override public void onDismiss() {
                    menu = null;
                    holdHandled = false;
                }
            });

            menu.showAtLocation(activity.getWindow().getDecorView(),
                    Gravity.CENTER, 0, 0);
            animateOpen(fullWindow);
            cashKiller.requestFocus();
        }

        private void animateOpen(View view) {
            AnimationSet set = new AnimationSet(true);
            set.setInterpolator(new DecelerateInterpolator());
            set.addAnimation(new AlphaAnimation(0.0f, 1.0f));
            set.addAnimation(new ScaleAnimation(
                    0.985f, 1.0f, 0.985f, 1.0f,
                    Animation.RELATIVE_TO_SELF, 0.5f,
                    Animation.RELATIVE_TO_SELF, 0.5f));
            set.setDuration(180L);
            view.startAnimation(set);
        }

        private void closeMenuSmoothlyAndLaunch() {
            final PopupWindow current = menu;
            final View content = current == null ? null : current.getContentView();
            if (current == null || !current.isShowing() || content == null) {
                dismissMenu();
                activity.startActivity(new Intent(activity, CacheMaintenanceActivity.class));
                return;
            }

            AnimationSet set = new AnimationSet(true);
            set.setInterpolator(new DecelerateInterpolator());
            set.addAnimation(new AlphaAnimation(1.0f, 0.0f));
            set.addAnimation(new ScaleAnimation(
                    1.0f, 0.985f, 1.0f, 0.985f,
                    Animation.RELATIVE_TO_SELF, 0.5f,
                    Animation.RELATIVE_TO_SELF, 0.5f));
            set.setDuration(220L);
            set.setAnimationListener(new Animation.AnimationListener() {
                @Override public void onAnimationStart(Animation animation) {}
                @Override public void onAnimationRepeat(Animation animation) {}
                @Override public void onAnimationEnd(Animation animation) {
                    if (current.isShowing()) current.dismiss();
                    activity.startActivity(new Intent(
                            activity, CacheMaintenanceActivity.class));
                }
            });
            content.startAnimation(set);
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
