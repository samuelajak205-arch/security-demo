package com.demo.securitydemo;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends Activity {
    private TextView status;
    private SharedPreferences prefs;

    private static final String[] PERMS = {
            Manifest.permission.POST_NOTIFICATIONS
    };

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = getSharedPreferences("demo", MODE_PRIVATE);

        LinearLayout ll = new LinearLayout(this);
        ll.setOrientation(LinearLayout.VERTICAL);
        ll.setPadding(40, 80, 40, 40);

        status = new TextView(this);
        status.setTextSize(16);
        status.setText("SECURITY DEMO (TEST DEVICE ONLY)\n\n" +
                "Works only after you grant permissions.\n" +
                "Android shows visible consent prompts and indicators.");

        Button bPerm = new Button(this);
        bPerm.setText("1. Request Permission (once)");
        bPerm.setOnClickListener(v -> requestMissingPermissions());

        Button bAccess = new Button(this);
        bAccess.setText("2. Open Accessibility Settings");
        bAccess.setOnClickListener(v ->
                startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));

        Button bNotif = new Button(this);
        bNotif.setText("3. Open Notification Access Settings");
        bNotif.setOnClickListener(v ->
                startActivity(new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS")));

        Button bNext = new Button(this);
        bNext.setText("4. Mark Setup Done");
        bNext.setOnClickListener(v -> {
            prefs.edit().putBoolean("setup_done", true).apply();
            status.setText("Setup marked done.\nNext: screen capture + local server.");
        });

        ll.addView(status);
        ll.addView(bPerm);
        ll.addView(bAccess);
        ll.addView(bNotif);
        ll.addView(bNext);
        setContentView(ll);
    }

    private void requestMissingPermissions() {
        List<String> missing = new ArrayList<>();
        for (String p : PERMS) {
            if (checkSelfPermission(p) != PackageManager.PERMISSION_GRANTED) {
                missing.add(p);
            }
        }
        if (!missing.isEmpty()) {
            requestPermissions(missing.toArray(new String[0]), 300);
        } else {
            status.setText("Permission already granted.");
        }
    }
}
