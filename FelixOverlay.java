package com.felix.menu;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;

public class FelixOverlay {
    public static native void toggleFeature(int id, boolean state);

    public static void init(final Activity activity) {
        System.loadLibrary("felix");

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(activity)) {
            Intent intent = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + activity.getPackageName()));
            activity.startActivity(intent);
            return;
        }

        activity.runOnUiThread(new Runnable() {
            @Override
            public void run() {
                setupFloatingMenu(activity);
            }
        });
    }

    private static void setupFloatingMenu(Context ctx) {
        final WindowManager wm = (WindowManager) ctx.getSystemService(Context.WINDOW_SERVICE);
        int layoutType = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;

        final TextView floatBtn = new TextView(ctx);
        floatBtn.setText("FELIX");
        floatBtn.setTextColor(Color.CYAN);
        floatBtn.setTextSize(12);
        floatBtn.setGravity(Gravity.CENTER);
        floatBtn.setPadding(24, 24, 24, 24);

        GradientDrawable btnBg = new GradientDrawable();
        btnBg.setColor(Color.parseColor("#CC0D1117"));
        btnBg.setCornerRadius(100);
        btnBg.setStroke(3, Color.CYAN);
        floatBtn.setBackground(btnBg);

        final WindowManager.LayoutParams btnParams = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                layoutType,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT);
        btnParams.gravity = Gravity.TOP | Gravity.START;
        btnParams.x = 50;
        btnParams.y = 200;

        final LinearLayout panel = new LinearLayout(ctx);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(30, 25, 30, 25);
        panel.setVisibility(View.GONE);

        GradientDrawable panelBg = new GradientDrawable();
        panelBg.setColor(Color.parseColor("#E6101522"));
        panelBg.setCornerRadius(24);
        panelBg.setStroke(3, Color.CYAN);
        panel.setBackground(panelBg);

        TextView title = new TextView(ctx);
        title.setText("FELIX MENU // SF2");
        title.setTextColor(Color.CYAN);
        title.setTextSize(14);
        title.setPadding(0, 0, 0, 16);
        panel.addView(title);

        String[] features = {
            "1. God Mode (Kebal)",
            "2. One-Hit Kill",
            "3. Freeze Enemy",
            "4. High Speed"
        };

        for (int i = 0; i < features.length; i++) {
            final int id = i + 1;
            Switch sw = new Switch(ctx);
            sw.setText(features[i] + "   ");
            sw.setTextColor(Color.WHITE);
            sw.setTextSize(12);
            sw.setPadding(0, 10, 0, 10);
            sw.setOnCheckedChangeListener((buttonView, isChecked) -> toggleFeature(id, isChecked));
            panel.addView(sw);
        }

        final WindowManager.LayoutParams panelParams = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                layoutType,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT);
        panelParams.gravity = Gravity.CENTER;

        floatBtn.setOnTouchListener(new View.OnTouchListener() {
            private int initialX, initialY;
            private float initialTouchX, initialTouchY;
            private boolean isClick;

            @Override
            public boolean onTouch(View v, MotionEvent event) {
                switch (event.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        initialX = btnParams.x;
                        initialY = btnParams.y;
                        initialTouchX = event.getRawX();
                        initialTouchY = event.getRawY();
                        isClick = true;
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        int dx = (int) (event.getRawX() - initialTouchX);
                        int dy = (int) (event.getRawY() - initialTouchY);
                        if (Math.abs(dx) > 10 || Math.abs(dy) > 10) isClick = false;
                        btnParams.x = initialX + dx;
                        btnParams.y = initialY + dy;
                        wm.updateViewLayout(floatBtn, btnParams);
                        return true;
                    case MotionEvent.ACTION_UP:
                        if (isClick) {
                            panel.setVisibility(panel.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE);
                        }
                        return true;
                }
                return false;
            }
        });

        wm.addView(floatBtn, btnParams);
        wm.addView(panel, panelParams);
    }
}
