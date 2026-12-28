package com.maurogasta.casapuntos;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;
import org.json.JSONTokener;

/**
 * casapuntos-40 (Mauro, 28-dic-2026: «un acceso para ir a practicar las canciones en BandoMaps»): BandoMaps en su propia pantalla,
 * también encima del bloqueo y con el teléfono acostado. Es OTRO sitio: acá no hay puente `CasaNativa` (por él se lee la sesión de la
 * casa) y no se sale a ninguna otra dirección. Entra con su propia cuenta, una vez: queda guardada en el aparato.
 * casapuntos-41: adentro corre un contador que manda nuestra página (`contadorBandoMaps`): cada 4 segundos se lee y se guarda en el aparato lo que
 * hicieron, y Casa de Puntos lo toma al volver. Se LEE desde acá; BandoMaps no se entera ni cambia. Si falla, queda sólo lo que escriben.
 */
public class BandoMapsActivity extends Activity {
    private static final String SITIO = "tocatoca-il7f.vercel.app";
    private WebView web;
    private String contador = "";
    private final String entro = String.valueOf(System.currentTimeMillis());
    private final Handler reloj = new Handler(Looper.getMainLooper());
    private final Runnable leer = new Runnable() { @Override public void run() { contar(null); reloj.postDelayed(this, 4000); } };

    static SharedPreferences guardado(Context c) { return c.getSharedPreferences("bandomaps", MODE_PRIVATE); }

    /** Pone el contador si la página todavía no lo tiene, y guarda lo que lleva contado. */
    private void contar(final Runnable despues) {
        if (web == null || contador.isEmpty()) { if (despues != null) despues.run(); return; }
        web.evaluateJavascript("(function(){try{" + contador + ";return JSON.stringify(window.__cp)}catch(e){return ''}})()", v -> {
            try {
                Object texto = new JSONTokener(v).nextValue();
                if (texto instanceof String && ((String) texto).startsWith("{") && ((String) texto).length() < 20000) {
                    JSONObject todo = new JSONObject(guardado(this).getString("cuenta", "{}"));
                    todo.put(entro + tramo, new JSONObject((String) texto));
                    guardado(this).edit().putString("cuenta", todo.toString()).apply();
                }
            } catch (Exception ignorado) { }
            if (despues != null) despues.run();
        });
    }
    private int tramo = 0;   // si BandoMaps se recarga, el contador empieza de cero: lo de antes queda aparte

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (Build.VERSION.SDK_INT >= 27) setShowWhenLocked(true);
        else getWindow().addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        FrameLayout caja = new FrameLayout(this);
        web = new WebView(this);
        caja.addView(web, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        volver = botonVolver();
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(40), Gravity.TOP | Gravity.END);
        lp.topMargin = dp(64); lp.rightMargin = dp(6);
        caja.addView(volver, lp);
        setContentView(caja);

        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setAllowFileAccess(false);
        web.setWebChromeClient(new WebChromeClient());
        String c = getIntent().getStringExtra("contador");
        contador = c == null ? "" : c;
        web.setWebViewClient(new WebViewClient() {
            @Override public void onPageStarted(WebView v, String u, Bitmap i) { tramo++; }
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

    private TextView volver;
    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    /**
     * Mauro, 28-dic: «el marco de Casa de Puntos hace que queden botones fuera de acceso para BandoMaps». El teclado del bandoneón necesita unos 742 dp de
     * alto: con una franja arriba no entraba. BandoMaps ocupa toda la pantalla (sin barras del sistema) y esto flota en el hueco que deja debajo de sus
     * botones de la derecha, parado y acostado. Si tapa algo, se arrastra; al girar el teléfono vuelve a su lugar.
     */
    @SuppressLint("ClickableViewAccessibility")
    private TextView botonVolver() {
        TextView b = new TextView(this);
        b.setText("✍️ Terminé");
        b.setContentDescription("Terminé: volver a Casa de Puntos");
        b.setTextColor(Color.WHITE); b.setTextSize(14); b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setGravity(Gravity.CENTER); b.setPadding(dp(12), 0, dp(12), 0);
        GradientDrawable f = new GradientDrawable(); f.setColor(0xE63B4CF0); f.setCornerRadius(dp(20)); b.setBackground(f);
        b.setOnClickListener(v -> { b.setEnabled(false); reloj.postDelayed(this::finish, 1500); contar(this::finish); });
        final float[] t = new float[4]; final boolean[] mueve = new boolean[1];
        final int minimo = ViewConfiguration.get(this).getScaledTouchSlop();
        b.setOnTouchListener((v, e) -> {
            if (e.getActionMasked() == MotionEvent.ACTION_DOWN) { t[0] = e.getRawX(); t[1] = e.getRawY(); t[2] = v.getX(); t[3] = v.getY(); mueve[0] = false; return true; }
            if (e.getActionMasked() == MotionEvent.ACTION_MOVE) {
                float dx = e.getRawX() - t[0], dy = e.getRawY() - t[1];
                if (Math.hypot(dx, dy) > minimo) mueve[0] = true;
                if (mueve[0]) {
                    ViewGroup c = (ViewGroup) v.getParent();
                    v.setX(Math.max(0, Math.min(c.getWidth() - v.getWidth(), t[2] + dx)));
                    v.setY(Math.max(0, Math.min(c.getHeight() - v.getHeight(), t[3] + dy)));
                }
                return true;
            }
            if (e.getActionMasked() == MotionEvent.ACTION_UP && !mueve[0]) v.performClick();
            return true;
        });
        return b;
    }

    /** Sin la barra de arriba ni la de abajo; se asoman deslizando desde el borde y se van solas. */
    private void pantallaEntera() {
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
    }
    @Override public void onWindowFocusChanged(boolean con) { super.onWindowFocusChanged(con); if (con) pantallaEntera(); }
    @Override public void onConfigurationChanged(Configuration c) {
        super.onConfigurationChanged(c);
        if (volver != null) { volver.setTranslationX(0); volver.setTranslationY(0); }
    }

    @Override public void onBackPressed() {
        if (web != null && web.canGoBack()) web.goBack(); else finish();
    }

    @Override protected void onPause() {   // que no siga sonando
        reloj.removeCallbacks(leer); contar(null);
        if (web != null) web.onPause();
        super.onPause();
    }
    @Override protected void onResume() {
        super.onResume();
        if (web != null) web.onResume();
        reloj.postDelayed(leer, 4000);
    }

    @Override protected void onDestroy() {
        reloj.removeCallbacksAndMessages(null);
        if (web != null) { ((ViewGroup) web.getParent()).removeView(web); web.destroy(); web = null; }
        super.onDestroy();
    }
}
