package com.maurogasta.casapuntos;

import android.app.Activity;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.Toast;

/**
 * casapuntos-40 (Mauro, 28-dic-2026: «un acceso para ir a practicar las canciones en BandoMaps»): BandoMaps en su propia pantalla,
 * también encima del bloqueo y con el teléfono acostado. Es OTRO sitio: acá no hay puente `CasaNativa` (por él se lee la sesión de la
 * casa) y no se sale a ninguna otra dirección. Entra con su propia cuenta, una vez: queda guardada en el aparato.
 */
public class BandoMapsActivity extends Activity {
    private static final String SITIO = "tocatoca-il7f.vercel.app";
    private WebView web;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (Build.VERSION.SDK_INT >= 27) setShowWhenLocked(true);
        else getWindow().addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        LinearLayout caja = new LinearLayout(this);
        caja.setOrientation(LinearLayout.VERTICAL);
        Button volver = new Button(this);
        volver.setText("✍️ Terminé: volver a Casa de Puntos");
        volver.setAllCaps(false);
        volver.setGravity(Gravity.CENTER);
        volver.setOnClickListener(v -> finish());
        caja.addView(volver, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        web = new WebView(this);
        caja.addView(web, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(caja);

        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setAllowFileAccess(false);
        web.setWebChromeClient(new WebChromeClient());
        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                if (!r.isForMainFrame()) return false;
                Uri u = r.getUrl();
                if ("https".equals(u.getScheme()) && SITIO.equals(u.getHost())) return false;
                Toast.makeText(BandoMapsActivity.this, "Ese enlace no se abre en esta app", Toast.LENGTH_SHORT).show();
                return true;
            }
        });
        web.loadUrl("https://" + SITIO + "/?entra=alumno");
    }

    @Override public void onBackPressed() {
        if (web != null && web.canGoBack()) web.goBack(); else finish();
    }

    @Override protected void onPause() { if (web != null) web.onPause(); super.onPause(); }   // que no siga sonando
    @Override protected void onResume() { super.onResume(); if (web != null) web.onResume(); }

    @Override protected void onDestroy() {
        if (web != null) { ((ViewGroup) web.getParent()).removeView(web); web.destroy(); web = null; }
        super.onDestroy();
    }
}
