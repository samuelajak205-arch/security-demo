package com.demo.securitydemo;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.media.projection.MediaProjectionManager;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;

public class MainActivity extends Activity {
    private static final int REQ_CAPTURE = 1001;
    private TextView status;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);

        LinearLayout ll = new LinearLayout(this);
        ll.setOrientation(LinearLayout.VERTICAL);
        ll.setPadding(40, 50, 40, 40);

        status = new TextView(this);
        status.setTextSize(15);
        status.setText("SECURITY DEMO (TEST DEVICE ONLY)\n\n" +
                "Layer 3: Screen + Remote Tap\n" +
                "URL: http://" + getLocalIp() + ":8080");

        Button bPerm = new Button(this);
        bPerm.setText("1. Notification Permission");
        bPerm.setOnClickListener(v -> requestMissingPermissions());

        Button bCapture = new Button(this);
        bCapture.setText("2. Grant Screen Capture");
        bCapture.setOnClickListener(v -> {
            MediaProjectionManager mgr =
                    (MediaProjectionManager) getSystemService(MEDIA_PROJECTION_SERVICE);
            startActivityForResult(mgr.createScreenCaptureIntent(), REQ_CAPTURE);
        });

        Button bAccess = new Button(this);
        bAccess.setText("3. Enable Accessibility (TapService)");
        bAccess.setOnClickListener(v ->
                startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));

        Button bStart = new Button(this);
        bStart.setText("4. Start Local Server");
        bStart.setOnClickListener(v -> {
            if (DemoService.lastResultData == null) {
                status.setText("Grant Screen Capture first.");
                return;
            }
            Intent i = new Intent(this, DemoService.class);
            i.setAction(DemoService.ACTION_START);
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(i);
            else startService(i);
            status.setText("Server active:\nhttp://" + getLocalIp() + ":8080");
        });

        Button bStop = new Button(this);
        bStop.setText("5. Stop Server");
        bStop.setOnClickListener(v -> {
            stopService(new Intent(this, DemoService.class));
            status.setText("Stopped.");
        });

        ll.addView(status);
        ll.addView(bPerm);
        ll.addView(bCapture);
        ll.addView(bAccess);
        ll.addView(bStart);
        ll.addView(bStop);
        setContentView(ll);
    }

    private void requestMissingPermissions() {
        List<String> missing = new ArrayList<>();
        if (Build.VERSION.SDK_INT >= 33 &&
                checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                        != PackageManager.PERMISSION_GRANTED) {
            missing.add(Manifest.permission.POST_NOTIFICATIONS);
        }
        if (!missing.isEmpty()) {
            requestPermissions(missing.toArray(new String[0]), 300);
        } else {
            status.setText("Notification permission already granted.");
        }
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == REQ_CAPTURE && res == RESULT_OK && data != null) {
            DemoService.lastResultCode = res;
            DemoService.lastResultData = data;
            status.setText("Screen permission granted.\nEnable Accessibility, then Start Server.");
        } else {
            status.setText("Screen capture denied.");
        }
    }

    private String getLocalIp() {
        try {
            Enumeration<NetworkInterface> en = NetworkInterface.getNetworkInterfaces();
            while (en.hasMoreElements()) {
                NetworkInterface ni = en.nextElement();
                if (!ni.isUp() || ni.isLoopback()) continue;
                Enumeration<InetAddress> addrs = ni.getInetAddresses();
                while (addrs.hasMoreElements()) {
                    InetAddress a = addrs.nextElement();
                    if (!a.isLoopbackAddress() && a instanceof Inet4Address) {
                        return a.getHostAddress();
                    }
                }
            }
        } catch (Exception ignored) {}
        return "PHONE_IP";
    }
}
