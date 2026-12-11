package com.bona.assistant;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Build;
import android.content.pm.PackageManager;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

public class MainActivity extends Activity {
    private int dp(float value) { return (int) (value * getResources().getDisplayMetrics().density + 0.5f); }

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {\n            requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, 4107);\n        }
        getWindow().setStatusBarColor(0xFF101827);
        getWindow().setNavigationBarColor(0xFF101827);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(24), dp(32), dp(24), dp(24));
        root.setBackgroundColor(0xFF101827);

        TextView title = new TextView(this);
        title.setText("BONA ASSISTANT");
        title.setTextColor(0xFFFFFFFF);
        title.setTextSize(26);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, dp(18), 0, dp(10));
        root.addView(title);

        TextView info = new TextView(this);
        info.setText("Enable the accessibility service to show the floating human button over other apps. Your actions stay on your device.");
        info.setTextColor(0xFFD4DFEF);
        info.setTextSize(15);
        info.setGravity(Gravity.CENTER);
        info.setPadding(0, dp(8), 0, dp(24));
        root.addView(info);

        Button enable = new Button(this);
        enable.setText("OPEN ACCESSIBILITY SETTINGS");
        enable.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        root.addView(enable, new LinearLayout.LayoutParams(-1, dp(54)));

        Button brightness = new Button(this);
        brightness.setText("ALLOW BRIGHTNESS CONTROL");
        brightness.setOnClickListener(v -> {
            if (android.os.Build.VERSION.SDK_INT >= 23 && !Settings.System.canWrite(this)) {
                Intent intent = new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS,
                    Uri.parse("package:" + getPackageName()));
                startActivity(intent);
            }
        });
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-1, dp(54));
        bp.topMargin = dp(12);
        root.addView(brightness, bp);

        TextView note = new TextView(this);
        note.setText("After enabling BONA ASSISTANT in Accessibility, return here. A floating button will appear. Android may restrict some actions on certain devices.");
        note.setTextColor(0xFF9EADC2);
        note.setTextSize(13);
        note.setPadding(0, dp(24), 0, 0);
        root.addView(note);

        setContentView(root);
    }
}
