package com.bona.assistant;

import android.accessibilityservice.AccessibilityService;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.content.Context;
import android.content.Intent;
import android.graphics.PixelFormat;
import android.graphics.Bitmap;
import android.graphics.ColorSpace;
import android.content.ContentValues;
import android.provider.MediaStore;
import java.io.OutputStream;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioManager;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public class AssistantService extends AccessibilityService {
    private static final String CHANNEL_ID = "bona_assistant_status";
    private static final int NOTIFICATION_ID = 4107;
    private static final String ACTION_SHOW = "com.bona.assistant.SHOW_FLOATING_BUTTON";
    private WindowManager windowManager;
    private View bubble;
    private View panel;
    private WindowManager.LayoutParams bubbleParams;
    private boolean panelOpen = false;
    private int startX, startY;
    private float touchX, touchY;

    private int dp(float n) { return (int)(n * getResources().getDisplayMetrics().density + 0.5f); }

    @Override public void onServiceConnected() {
        super.onServiceConnected();
        windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
        showBubble();
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && ACTION_SHOW.equals(intent.getAction())) {
            dismissHiddenNotification();
            showBubble();
        }
        return START_STICKY;
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent event) { }
    @Override public void onInterrupt() { }

    private GradientDrawable shape(int color, int stroke) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(24));
        if (stroke != 0) d.setStroke(dp(1), stroke);
        return d;
    }

    private WindowManager.LayoutParams overlayParams(int width, int height, int gravity) {
        int type = Build.VERSION.SDK_INT >= 26 ? WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;
        WindowManager.LayoutParams p = new WindowManager.LayoutParams(width, height, type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
                PixelFormat.TRANSLUCENT);
        p.gravity = gravity;
        if (Build.VERSION.SDK_INT >= 31) {
            p.flags |= WindowManager.LayoutParams.FLAG_BLUR_BEHIND;
            p.setBlurBehindRadius(dp(28));
        }
        return p;
    }

    private void showBubble() {
        if (bubble != null || windowManager == null) return;
        TextView button = new TextView(this);
        button.setText("♿");
        button.setTextSize(27);
        button.setGravity(Gravity.CENTER);
        button.setTextColor(0xFFFFFFFF);
        button.setElevation(dp(12));\n        button.setBackground(shape(0xE6259CF4, 0xCCFFFFFF));
        bubble = button;
        bubbleParams = overlayParams(dp(58), dp(58), Gravity.TOP | Gravity.END);
        bubbleParams.x = dp(14);
        bubbleParams.y = dp(190);
        button.setOnTouchListener((v, e) -> {
            switch (e.getAction()) {
                case android.view.MotionEvent.ACTION_DOWN:
                    startX = bubbleParams.x; startY = bubbleParams.y;
                    touchX = e.getRawX(); touchY = e.getRawY();
                    return true;
                case android.view.MotionEvent.ACTION_UP:
                    float dx = e.getRawX() - touchX, dy = e.getRawY() - touchY;
                    if (Math.abs(dx) < dp(8) && Math.abs(dy) < dp(8)) togglePanel();
                    return true;
                case android.view.MotionEvent.ACTION_MOVE:
                    bubbleParams.x = Math.max(0, startX - (int)(e.getRawX() - touchX));
                    bubbleParams.y = Math.max(0, startY + (int)(e.getRawY() - touchY));
                    windowManager.updateViewLayout(bubble, bubbleParams);
                    return true;
            }
            return false;
        });
        windowManager.addView(bubble, bubbleParams);
    }

    private void togglePanel() {
        if (panelOpen) { closePanel(); return; }
        panel = buildPanel();
        WindowManager.LayoutParams p = overlayParams(-1, -2, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        p.flags |= WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS;
        p.y = dp(8);
        windowManager.addView(panel, p);
        panelOpen = true;
        panel.setAlpha(0f);
        panel.animate().alpha(1f).setDuration(180).start();
    }

    private void closePanel() {
        if (panel != null) {
            try { windowManager.removeView(panel); } catch (Exception ignored) { }
            panel = null;
        }
        panelOpen = false;
    }

    private TextView action(String icon, String label, Runnable run) {
        LinearLayout item = new LinearLayout(this);
        item.setOrientation(LinearLayout.VERTICAL);
        item.setGravity(Gravity.CENTER);
        TextView glyph = new TextView(this);
        glyph.setText(icon);
        glyph.setTextSize(25);
        glyph.setTextColor(0xFFFFFFFF);
        glyph.setGravity(Gravity.CENTER);
        glyph.setBackground(shape(0xCC258FE5, 0x55FFFFFF));
        item.addView(glyph, new LinearLayout.LayoutParams(dp(58), dp(58)));
        TextView text = new TextView(this);
        text.setText(label);
        text.setTextSize(11);
        text.setTextColor(0xFFFFFFFF);
        text.setGravity(Gravity.CENTER);
        text.setMaxLines(2);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(-1, dp(38));
        tp.topMargin = dp(5);
        item.addView(text, tp);
        item.setOnClickListener(v -> { closePanel(); run.run(); });
        return text;
    }

    private View buildPanel() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(16), dp(12), dp(16), dp(18));
        card.setBackground(shape(0xCC172638, 0x99FFFFFF));
        TextView handle = new TextView(this);
        handle.setText("⌄");
        handle.setTextSize(25);
        handle.setTextColor(0xFFCBD8E8);
        handle.setGravity(Gravity.CENTER);
        card.addView(handle, new LinearLayout.LayoutParams(-1, dp(30)));
        handle.setOnClickListener(v -> closePanel());

        String[][] rows = {
            {"✦","Assistant"},{"▣","Recent apps"},{"♿","Accessibility"},
            {"⏻","Power"},{"☀","Brightness −"},{"☀","Brightness +"},
            {"▣","Lock screen"},{"◖","Volume −"},{"◗","Volume +"},
            {"⚙","Quick settings"},{"♧","Notifications"},{"▤","Screenshot"}
        };
        Runnable[] actions = {
            this::launchAssistant, () -> performGlobalAction(GLOBAL_ACTION_RECENTS),
            () -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)),
            () -> performGlobalAction(GLOBAL_ACTION_POWER_DIALOG),
            () -> changeBrightness(-20), () -> changeBrightness(20),
            () -> performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN),
            () -> changeVolume(-1), () -> changeVolume(1),
            () -> performGlobalAction(GLOBAL_ACTION_QUICK_SETTINGS),
            () -> performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS),
            this::captureScreen
        };
        for (int r = 0; r < 4; r++) {
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER);
            for (int c = 0; c < 3; c++) {
                final int index = r * 3 + c;
                LinearLayout cell = new LinearLayout(this);
                cell.setOrientation(LinearLayout.VERTICAL);
                cell.setGravity(Gravity.CENTER);
                TextView glyph = new TextView(this);
                glyph.setText(rows[index][0]);
                glyph.setTextSize(25);
                glyph.setTextColor(0xFFFFFFFF);
                glyph.setGravity(Gravity.CENTER);
                glyph.setBackground(shape(index == 2 || index == 3 ? 0xDDFFA000 : 0xCC1688E8, 0x55FFFFFF));
                cell.addView(glyph, new LinearLayout.LayoutParams(dp(58), dp(58)));
                TextView label = new TextView(this);
                label.setText(rows[index][1]);
                label.setTextSize(11);
                label.setTextColor(0xFFFFFFFF);
                label.setGravity(Gravity.CENTER);
                label.setMaxLines(2);
                cell.addView(label, new LinearLayout.LayoutParams(-1, dp(36)));
                cell.setOnClickListener(v -> { closePanel(); actions[index].run(); });
                LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0, -2, 1);
                cp.setMargins(dp(3), dp(5), dp(3), dp(5));
                row.addView(cell, cp);
            }
            card.addView(row, new LinearLayout.LayoutParams(-1, -2));
        }
        TextView hide = new TextView(this);\n        hide.setText("⌄   Hide floating button");\n        hide.setTextColor(0xFFFFFFFF);\n        hide.setTextSize(14);\n        hide.setGravity(Gravity.CENTER);\n        hide.setPadding(0, dp(13), 0, dp(13));\n        hide.setBackground(shape(0x553FFFFFF, 0x55FFFFFF));\n        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(-1, dp(48));\n        hp.topMargin = dp(8);\n        card.addView(hide, hp);\n        hide.setOnClickListener(v -> { closePanel(); hideBubbleAndNotify(); });\n\n        TextView footer = new TextView(this);
        footer.setText("BONA ASSISTANT  •  LIQUID GLASS");
        footer.setTextColor(0xFFB8C8DA);
        footer.setTextSize(10);
        footer.setGravity(Gravity.CENTER);
        footer.setPadding(0, dp(8), 0, 0);
        card.addView(footer);
        return card;
    }


    private void hideBubbleAndNotify() {
        if (bubble != null) {
            try { windowManager.removeView(bubble); } catch (Exception ignored) { }
            bubble = null;
        }
        postRestoreNotification();
    }

    private void ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager nm = (NotificationManager)getSystemService(NOTIFICATION_SERVICE);
            NotificationChannel channel = new NotificationChannel(CHANNEL_ID, "BONA Assistant", NotificationManager.IMPORTANCE_LOW);
            channel.setDescription("A shortcut to restore the BONA floating button when it is hidden.");
            nm.createNotificationChannel(channel);
        }
    }

    private void postRestoreNotification() {
        ensureNotificationChannel();
        Intent show = new Intent(this, AssistantService.class);
        show.setAction(ACTION_SHOW);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        PendingIntent showPending = PendingIntent.getService(this, 4108, show, flags);
        Notification.Builder builder = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(this, CHANNEL_ID) : new Notification.Builder(this);
        builder.setSmallIcon(android.R.drawable.ic_menu_view)
                .setContentTitle("BONA ASSISTANT is hidden")
                .setContentText("Tap SHOW to bring back your floating Liquid Glass button.")
                .setContentIntent(showPending)
                .setAutoCancel(true)
                .setOngoing(false)
                .addAction(android.R.drawable.ic_menu_view, "SHOW BUTTON", showPending);
        NotificationManager nm = (NotificationManager)getSystemService(NOTIFICATION_SERVICE);
        nm.notify(NOTIFICATION_ID, builder.build());
    }

    private void dismissHiddenNotification() {
        NotificationManager nm = (NotificationManager)getSystemService(NOTIFICATION_SERVICE);
        nm.cancel(NOTIFICATION_ID);
    }
\n    private void launchAssistant() {
        try {
            Intent i = new Intent(Intent.ACTION_ASSIST);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Exception e) { Toast.makeText(this, "Assistant unavailable", Toast.LENGTH_SHORT).show(); }
    }

    private void changeVolume(int direction) {
        AudioManager audio = (AudioManager)getSystemService(AUDIO_SERVICE);
        audio.adjustStreamVolume(AudioManager.STREAM_MUSIC,
                direction > 0 ? AudioManager.ADJUST_RAISE : AudioManager.ADJUST_LOWER,
                AudioManager.FLAG_SHOW_UI);
    }

    private void changeBrightness(int amount) {
        if (Build.VERSION.SDK_INT >= 23 && !Settings.System.canWrite(this)) {
            Intent i = new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS,
                    Uri.parse("package:" + getPackageName()));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
            Toast.makeText(this, "Allow modify system settings, then try again", Toast.LENGTH_LONG).show();
            return;
        }
        try {
            int current = Settings.System.getInt(getContentResolver(), Settings.System.SCREEN_BRIGHTNESS, 120);
            Settings.System.putInt(getContentResolver(), Settings.System.SCREEN_BRIGHTNESS,
                    Math.max(10, Math.min(255, current + amount)));
        } catch (Exception e) { Toast.makeText(this, "Brightness control unavailable", Toast.LENGTH_SHORT).show(); }
    }

    private void captureScreen() {
        if (Build.VERSION.SDK_INT < 30) {
            Toast.makeText(this, "Screenshot requires Android 11 or newer", Toast.LENGTH_SHORT).show();
            return;
        }
        takeScreenshot(android.view.Display.DEFAULT_DISPLAY, getMainExecutor(),
            new TakeScreenshotCallback() {
                @Override public void onSuccess(ScreenshotResult result) {
                    android.hardware.HardwareBuffer buffer = result.getHardwareBuffer();
                    Bitmap hardwareBitmap = null;
                    try {
                        hardwareBitmap = Bitmap.wrapHardwareBuffer(buffer, result.getColorSpace());
                        if (hardwareBitmap == null) throw new IllegalStateException("Could not read screenshot");
                        Bitmap bitmap = hardwareBitmap.copy(Bitmap.Config.ARGB_8888, false);
                        ContentValues values = new ContentValues();
                        values.put(MediaStore.Images.Media.DISPLAY_NAME, "BONA_" + System.currentTimeMillis() + ".png");
                        values.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
                        values.put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/BONA ASSISTANT");
                        Uri uri = getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
                        if (uri == null) throw new IllegalStateException("Could not create image");
                        try (OutputStream out = getContentResolver().openOutputStream(uri)) {
                            if (out == null || !bitmap.compress(Bitmap.CompressFormat.PNG, 100, out))
                                throw new IllegalStateException("Could not save image");
                        }
                        bitmap.recycle();
                        Toast.makeText(AssistantService.this, "Screenshot saved to Pictures/BONA ASSISTANT", Toast.LENGTH_LONG).show();
                    } catch (Exception e) {
                        Toast.makeText(AssistantService.this, "Could not save screenshot", Toast.LENGTH_SHORT).show();
                    } finally {
                        if (hardwareBitmap != null) hardwareBitmap.recycle();
                        buffer.close();
                    }
                }
                @Override public void onFailure(int errorCode) {
                    Toast.makeText(AssistantService.this, "Screenshot blocked by Android", Toast.LENGTH_SHORT).show();
                }
            });
    }

    @Override public void onDestroy() {
        closePanel();
        if (bubble != null && windowManager != null) {
            try { windowManager.removeView(bubble); } catch (Exception ignored) { }
            bubble = null;
        }
        super.onDestroy();
    }
}
