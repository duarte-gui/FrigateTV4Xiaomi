package com.frigate.tvx;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.os.Build;
import android.os.IBinder;
import android.util.DisplayMetrics;
import android.util.Log;
import android.view.Gravity;
import android.view.WindowManager;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

/**
 * Janela flutuante (overlay) com a câmera, desenhada pelo WindowManager via
 * TYPE_APPLICATION_OVERLAY. NÃO usa Picture-in-Picture (que o Google TV bloqueia)
 * — é a técnica de "chat head"/janela sempre-no-topo, controlável por intent.
 */
public class OverlayService extends Service {

    private static final String TAG = "FrigateTVX";
    public static final String ACTION_SHOW = "com.frigate.tvx.SHOW";
    public static final String ACTION_HIDE = "com.frigate.tvx.HIDE";

    private static final String WEBRTC_PATH = "/live/webrtc/webrtc.html?src=";
    private static final String CHANNEL_ID = "frigate_overlay";
    private static final int NOTIF_ID = 42;

    private WindowManager windowManager;
    private WebView webView;
    private String frigateHost;

    @Override
    public void onCreate() {
        super.onCreate();
        windowManager = (WindowManager) getSystemService(Context.WINDOW_SERVICE);
        frigateHost = getString(R.string.frigate_host);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent != null ? intent.getAction() : null;
        Log.i(TAG, "OverlayService action=" + action);

        // FGS precisa ir a foreground rápido (Android O+).
        startForegroundCompat();

        if (ACTION_HIDE.equals(action)) {
            removeOverlay();
            stopSelf();
            return START_NOT_STICKY;
        }

        // SHOW (default)
        String cam = intent != null ? intent.getStringExtra("cam") : null;
        if (cam == null || cam.trim().isEmpty()) cam = "garagem_sub";
        showOverlay(cam.trim());
        return START_STICKY;
    }

    private void showOverlay(String cam) {
        if (webView == null) {
            webView = new WebView(this);
            webView.setBackgroundColor(Color.BLACK);
            WebSettings s = webView.getSettings();
            s.setJavaScriptEnabled(true);
            s.setDomStorageEnabled(true);
            s.setMediaPlaybackRequiresUserGesture(false);
            s.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
            webView.setWebViewClient(new WebViewClient());

            int type = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                    ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                    : WindowManager.LayoutParams.TYPE_PHONE;

            // Tamanho ~1/3 da largura, 16:9, canto inferior direito.
            DisplayMetrics dm = new DisplayMetrics();
            windowManager.getDefaultDisplay().getRealMetrics(dm);
            int w = (int) (dm.widthPixels * 0.34);
            int h = (int) (w * 9.0 / 16.0);

            WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                    w, h, type,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                            | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                            | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                    PixelFormat.OPAQUE);
            lp.gravity = Gravity.BOTTOM | Gravity.END;
            lp.x = 40;
            lp.y = 40;

            try {
                windowManager.addView(webView, lp);
                Log.i(TAG, "overlay addView OK (" + w + "x" + h + ")");
            } catch (Throwable t) {
                Log.e(TAG, "addView FALHOU", t);
                webView = null;
                return;
            }
        }
        String url = frigateHost + WEBRTC_PATH + cam;
        webView.loadUrl(url);
        Log.i(TAG, "overlay carregando " + url);
    }

    private void removeOverlay() {
        if (webView != null) {
            try { windowManager.removeView(webView); } catch (Throwable ignored) {}
            webView.destroy();
            webView = null;
            Log.i(TAG, "overlay removido");
        }
    }

    private void startForegroundCompat() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                nm.createNotificationChannel(new NotificationChannel(
                        CHANNEL_ID, "Câmera em overlay",
                        NotificationManager.IMPORTANCE_LOW));
            }
            Notification n = new Notification.Builder(this, CHANNEL_ID)
                    .setContentTitle("Câmera")
                    .setContentText("Janela da câmera ativa")
                    .setSmallIcon(android.R.drawable.ic_menu_camera)
                    .build();
            startForeground(NOTIF_ID, n);
        }
    }

    @Override
    public void onDestroy() {
        removeOverlay();
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) { return null; }
}
