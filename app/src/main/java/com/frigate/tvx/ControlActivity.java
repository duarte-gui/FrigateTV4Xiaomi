package com.frigate.tvx;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.util.Log;

/**
 * Activity sem UI (Theme.NoDisplay). Recebe os intents de controle e delega ao
 * OverlayService. Também garante a permissão "sobrepor outros apps".
 *
 * Disparo (Home Assistant / ADB):
 *   Mostrar:  am start -n com.frigate.tvx/.ControlActivity --es action show --es cam garagem_sub
 *   Esconder: am start -n com.frigate.tvx/.ControlActivity --es action hide
 */
public class ControlActivity extends Activity {

    private static final String TAG = "FrigateTVX";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        handle(getIntent());
        finish(); // nunca mostra nada
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        handle(intent);
        finish();
    }

    private void handle(Intent intent) {
        String action = intent != null ? intent.getStringExtra("action") : null;
        String cam = intent != null ? intent.getStringExtra("cam") : null;
        Log.i(TAG, "ControlActivity action=" + action + " cam=" + cam);

        // Sem permissão de overlay não há como desenhar a janela.
        if (!canDrawOverlays()) {
            Log.w(TAG, "Sem permissão de overlay; abrindo tela de permissão");
            try {
                Intent perm = new Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:" + getPackageName()));
                perm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(perm);
            } catch (Exception e) {
                Log.e(TAG, "Falha ao abrir tela de permissão", e);
            }
            return;
        }

        Intent svc = new Intent(this, OverlayService.class);
        if ("hide".equalsIgnoreCase(action)) {
            svc.setAction(OverlayService.ACTION_HIDE);
        } else {
            svc.setAction(OverlayService.ACTION_SHOW);
            svc.putExtra("cam", cam);
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(svc);
        } else {
            startService(svc);
        }
    }

    private boolean canDrawOverlays() {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(this);
    }
}
