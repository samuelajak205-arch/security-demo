package com.demo.securitydemo;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.graphics.Bitmap;
import android.graphics.PixelFormat;
import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.media.Image;
import android.media.ImageReader;
import android.media.projection.MediaProjection;
import android.media.projection.MediaProjectionManager;
import android.os.Build;
import android.os.IBinder;
import android.util.DisplayMetrics;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.ByteBuffer;
import java.util.concurrent.atomic.AtomicReference;

public class DemoService extends Service {
    public static final String ACTION_START = "START_DEMO";
    public static int lastResultCode = 0;
    public static Intent lastResultData = null;

    private static final String CHANNEL_ID = "demo_channel";
    private static final int PORT = 8080;

    private MediaProjection projection;
    private VirtualDisplay vdisplay;
    private ImageReader reader;
    private final AtomicReference<byte[]> latestJpeg = new AtomicReference<>();
    private volatile boolean running = true;

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        createChannel();
        Notification n = buildNotification();
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION);
        } else {
            startForeground(1, n);
        }

        if (intent != null && ACTION_START.equals(intent.getAction()) && projection == null) {
            if (lastResultData == null) return START_STICKY;

            MediaProjectionManager mgr =
                    (MediaProjectionManager) getSystemService(MEDIA_PROJECTION_SERVICE);
            projection = mgr.getMediaProjection(lastResultCode, lastResultData);

            projection.registerCallback(new MediaProjection.Callback() {
                @Override
                public void onStop() {
                    stopSelf();
                }
            }, null);

            DisplayMetrics dm = getResources().getDisplayMetrics();
            int w = dm.widthPixels;
            int h = dm.heightPixels;
            int dpi = dm.densityDpi;

            reader = ImageReader.newInstance(w, h, PixelFormat.RGBA_8888, 2);
            vdisplay = projection.createVirtualDisplay(
                    "demo-screen",
                    w, h, dpi,
                    DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                    reader.getSurface(), null, null
            );

            reader.setOnImageAvailableListener(r -> {
                Image img = r.acquireLatestImage();
                if (img == null) return;
                try {
                    byte[] jpg = imageToJpeg(img);
                    if (jpg != null) latestJpeg.set(jpg);
                } catch (Exception ignored) {
                } finally {
                    img.close();
                }
            }, null);

            startHttpServer();
        }
        return START_STICKY;
    }

    private byte[] imageToJpeg(Image image) {
        Image.Plane plane = image.getPlanes()[0];
        ByteBuffer buffer = plane.getBuffer();
        int pixelStride = plane.getPixelStride();
        int rowStride = plane.getRowStride();
        int rowPadding = rowStride - pixelStride * image.getWidth();
        int bitmapWidth = image.getWidth() + rowPadding / pixelStride;

        Bitmap bitmap = Bitmap.createBitmap(bitmapWidth, image.getHeight(), Bitmap.Config.ARGB_8888);
        bitmap.copyPixelsFromBuffer(buffer);

        Bitmap cropped = Bitmap.createBitmap(bitmap, 0, 0, image.getWidth(), image.getHeight());
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        cropped.compress(Bitmap.CompressFormat.JPEG, 40, baos);

        bitmap.recycle();
        if (cropped != bitmap) cropped.recycle();
        return baos.toByteArray();
    }

    private void startHttpServer() {
        new Thread(() -> {
            try (ServerSocket ss = new ServerSocket(PORT)) {
                while (running) {
                    Socket s = ss.accept();
                    new Thread(() -> handleClient(s)).start();
                }
            } catch (Exception ignored) {
            }
        }).start();
    }

    private void handleClient(Socket s) {
        try {
            BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream()));
            String line = in.readLine();
            if (line == null) {
                s.close();
                return;
            }
            String path = line.split(" ")[1];
            OutputStream out = s.getOutputStream();

            if (path.equals("/frame")) {
                byte[] jpg = latestJpeg.get();
                if (jpg == null) jpg = new byte[0];
                out.write(("HTTP/1.1 200 OK\r\n" +
                        "Content-Type: image/jpeg\r\n" +
                        "Cache-Control: no-store\r\n" +
                        "Content-Length: " + jpg.length + "\r\n\r\n").getBytes());
                out.write(jpg);
            } else {
                String html = "<html><body style='margin:0;background:#000;color:#fff'>" +
                        "<div style='padding:8px'>Security Demo (Test Device) — Live Screen</div>" +
                        "<img id='i' src='/frame' style='width:100vw;display:block'>" +
                        "<script>" +
                        "setInterval(()=>{document.getElementById('i').src='/frame?'+Date.now()},700);" +
                        "</script></body></html>";
                byte[] b = html.getBytes();
                out.write(("HTTP/1.1 200 OK\r\n" +
                        "Content-Type: text/html\r\n" +
                        "Content-Length: " + b.length + "\r\n\r\n").getBytes());
                out.write(b);
            }
            out.flush();
            s.close();
        } catch (Exception ignored) {
        }
    }

    private void createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel ch = new NotificationChannel(
                    CHANNEL_ID, "Security Demo", NotificationManager.IMPORTANCE_LOW);
            getSystemService(NotificationManager.class).createNotificationChannel(ch);
        }
    }

    private Notification buildNotification() {
        Notification.Builder b = (Build.VERSION.SDK_INT >= 26)
                ? new Notification.Builder(this, CHANNEL_ID)
                : new Notification.Builder(this);
        return b.setContentTitle("Security Demo ACTIVE")
                .setContentText("Screen capture running on local port 8080 (TEST)")
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setOngoing(true)
                .build();
    }

    @Override
    public void onDestroy() {
        running = false;
        if (vdisplay != null) vdisplay.release();
        if (projection != null) projection.stop();
        if (reader != null) reader.close();
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
