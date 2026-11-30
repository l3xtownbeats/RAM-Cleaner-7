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
import android.view.MotionEvent;
import android.view.ViewConfiguration;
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
        private Runnable touchLongPressTask;
        private long touchDownTime;
        private float touchDownX;
        private float touchDownY;
        private boolean touchConsumed;

        HoldOkInterceptor(Activity activity, Window.Callback delegate) {
            this.activity = activity;
            this.delegate = delegate;
        }

        /** Observe touch at Window.Callback level; never replace original View listeners. */
        private void observeTouch(MotionEvent event) {
            int action = event.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN) {
                cancelTouchTask();
                touchDownTime = event.getDownTime();
                touchDownX = event.getX();
                touchDownY = event.getY();
                touchLongPressTask = new Runnable() {
                    @Override public void run() {
                        touchLongPressTask = null;
                        if (activity.isFinishing() || (menu != null && menu.isShowing())) return;
                        touchConsumed = true;
                        View decor = activity.getWindow().getDecorView();
                        MotionEvent cancel = MotionEvent.obtain(touchDownTime,
                                android.os.SystemClock.uptimeMillis(), MotionEvent.ACTION_CANCEL,
                                touchDownX, touchDownY, 0);
                        decor.dispatchTouchEvent(cancel);
                        cancel.recycle();
                        showAdditionalFunctions();
                    }
                };
                uiHandler.postDelayed(touchLongPressTask, ViewConfiguration.getLongPressTimeout());
            } else if (action == MotionEvent.ACTION_MOVE) {
                float dx = event.getX() - touchDownX;
                float dy = event.getY() - touchDownY;
                int slop = ViewConfiguration.get(activity).getScaledTouchSlop();
                if (dx * dx + dy * dy > slop * slop) cancelTouchTask();
            } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                cancelTouchTask();
            }
        }

        private void cancelTouchTask() {
            if (touchLongPressTask != null) {
                uiHandler.removeCallbacks(touchLongPressTask);
                touchLongPressTask = null;
            }
        }

        @Override public Object invoke(Object proxy, Method method, Object[] args)
                throws Throwable {
            String name = method.getName();

            if ("dispatchTouchEvent".equals(name) && args != null
                    && args.length == 1 && args[0] instanceof MotionEvent) {
                MotionEvent touch = (MotionEvent) args[0];
                if (touchConsumed) {
                    if (touch.getActionMasked() == MotionEvent.ACTION_UP
                            || touch.getActionMasked() == MotionEvent.ACTION_CANCEL) touchConsumed = false;
                    return true;
                }
                observeTouch(touch);
            }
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

            // Full-screen, responsive dark/emerald interface shared by phone and Android TV.
            FrameLayout fullWindow = new FrameLayout(activity);
            fullWindow.setBackgroundColor(Color.argb(155, 0, 0, 0));

            LinearLayout panel = new LinearLayout(activity);
            panel.setOrientation(LinearLayout.VERTICAL);
            panel.setPadding(dp(24), dp(22), dp(24), dp(20));

            GradientDrawable panelBackground = new GradientDrawable();
            panelBackground.setColor(Color.rgb(16, 24, 32));
            panelBackground.setCornerRadius(dp(10));
            panelBackground.setStroke(dp(1), Color.rgb(58, 76, 91));
            panel.setBackground(panelBackground);
            if (android.os.Build.VERSION.SDK_INT >= 21) panel.setElevation(dp(14));

            LinearLayout brandRow = new LinearLayout(activity);
            brandRow.setGravity(Gravity.CENTER_VERTICAL);
            brandRow.setOrientation(LinearLayout.HORIZONTAL);

            TextView brand = new TextView(activity);
            brand.setText("RAM CLEANER");
            brand.setTextColor(Color.WHITE);
            brand.setTextSize(15);
            brand.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
            brandRow.addView(brand, new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            TextView sectionNumber = new TextView(activity);
            sectionNumber.setText("01  /  01");
            sectionNumber.setTextColor(Color.rgb(190, 205, 218));
            sectionNumber.setTextSize(11);
            sectionNumber.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
            sectionNumber.setPadding(dp(10), dp(6), dp(10), dp(6));
            GradientDrawable badge = new GradientDrawable();
            badge.setColor(Color.rgb(35, 51, 65));
            badge.setCornerRadius(dp(20));
            badge.setStroke(dp(1), Color.rgb(74, 96, 116));
            sectionNumber.setBackground(badge);
            brandRow.addView(sectionNumber);
            panel.addView(brandRow, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

            TextView heading = new TextView(activity);
            heading.setText("Дополнительные функции");
            heading.setTextColor(Color.WHITE);
            heading.setTextSize(25);
            heading.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
            heading.setPadding(0, dp(34), 0, dp(7));
            panel.addView(heading);

            TextView description = new TextView(activity);
            description.setText("Инструменты обслуживания устройства");
            description.setTextColor(Color.rgb(207, 216, 224));
            description.setTextSize(14);
            description.setPadding(0, 0, 0, dp(22));
            panel.addView(description);

            View accentLine = new View(activity);
            GradientDrawable accent = new GradientDrawable();
            accent.setColor(Color.rgb(111, 151, 181));
            accent.setCornerRadius(dp(2));
            accentLine.setBackground(accent);
            panel.addView(accentLine, new LinearLayout.LayoutParams(dp(54), dp(3)));

            TextView actionLabel = new TextView(activity);
            actionLabel.setText("ОЧИСТКА");
            actionLabel.setTextColor(Color.rgb(158, 173, 185));
            actionLabel.setTextSize(10);
            actionLabel.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
            actionLabel.setPadding(0, dp(30), 0, dp(10));
            panel.addView(actionLabel);

            LinearLayout cashKiller = new LinearLayout(activity);
            cashKiller.setOrientation(LinearLayout.VERTICAL);
            cashKiller.setGravity(Gravity.CENTER_VERTICAL);
            cashKiller.setPadding(dp(18), dp(12), dp(18), dp(12));
            cashKiller.setFocusable(true);
            cashKiller.setFocusableInTouchMode(true);
            cashKiller.setClickable(true);
            cashKiller.setContentDescription("01 Cash Killer Cleaner — очистка кэша");
            cashKiller.setBackground(createButtonBackground());

            TextView cashTitle = new TextView(activity);
            cashTitle.setText("01   CASH KILLER CLEANER");
            cashTitle.setTextColor(Color.WHITE);
            cashTitle.setTextSize(15);
            cashTitle.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
            cashKiller.addView(cashTitle);

            TextView cashSubtitle = new TextView(activity);
            cashSubtitle.setText("Запустить очистку доступного кэша");
            cashSubtitle.setTextColor(Color.rgb(207, 216, 224));
            cashSubtitle.setTextSize(12);
            cashSubtitle.setPadding(0, dp(6), 0, 0);
            cashKiller.addView(cashSubtitle);

            cashKiller.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View view) {
                    cashKiller.setEnabled(false);
                    closeMenuSmoothlyAndLaunch();
                }
            });
            cashKiller.setOnFocusChangeListener(new View.OnFocusChangeListener() {
                @Override public void onFocusChange(View view, boolean focused) {
                    view.animate().scaleX(focused ? 1.015f : 1.0f)
                            .scaleY(focused ? 1.015f : 1.0f)
                            .setDuration(130L).start();
                }
            });

            panel.addView(cashKiller, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(82)));

            View flexibleSpace = new View(activity);
            panel.addView(flexibleSpace, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

            TextView footer = new TextView(activity);
            footer.setText("Выберите функцию кнопкой OK   •   Для выхода нажмите Назад");
            footer.setTextColor(Color.rgb(158, 173, 185));
            footer.setTextSize(11);
            footer.setGravity(Gravity.CENTER_VERTICAL);
            footer.setPadding(0, dp(18), 0, 0);
            panel.addView(footer, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

            int panelWidth = Math.min(
                    activity.getResources().getDisplayMetrics().widthPixels - dp(40), dp(560));
            FrameLayout.LayoutParams panelParams = new FrameLayout.LayoutParams(
                    panelWidth, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER);
            fullWindow.addView(panel, panelParams);

            menu = new PopupWindow(fullWindow,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT, true);
            menu.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            // No timeout and no outside-tap dismissal: the menu remains until user action.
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
                    rounded(Color.rgb(56, 78, 96), Color.rgb(173, 196, 216)));
            states.addState(new int[] { android.R.attr.state_pressed },
                    rounded(Color.rgb(47, 67, 83), Color.rgb(132, 157, 179)));
            states.addState(new int[0],
                    rounded(Color.rgb(37, 54, 69), Color.rgb(78, 101, 121)));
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
