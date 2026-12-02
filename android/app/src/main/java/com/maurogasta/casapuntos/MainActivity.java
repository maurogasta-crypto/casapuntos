package com.maurogasta.casapuntos;

import android.Manifest;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import androidx.webkit.WebViewAssetLoader;

/**
 * Casa de Puntos: la misma página de siempre dentro de un WebView, mostrada ENCIMA de la pantalla de bloqueo.
 * No llama a requestDismissKeyguard: el teléfono sigue bloqueado y el resto de las apps también.
 */
public class MainActivity extends Activity {
    /* Desde el 2-dic-2026 (Mauro: «que se actualice sola»): abre la página PUBLICADA, así cada cambio llega sin reinstalar la APK
       (el aviso «Hay una versión nueva» la recarga). Si no hay señal al abrir, usa la copia que viene adentro. */
    private static final String REMOTO = "https://maurogasta-crypto.github.io/casapuntos/";
    private static final String LOCAL = "https://appassets.androidplatform.net/assets/index.html";
    private boolean enLocal = false;
    private WebView web;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true);
            setTurnScreenOn(true);
        } else {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON);
        }
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        final WebViewAssetLoader loader = new WebViewAssetLoader.Builder()
            .addPathHandler("/assets/", new WebViewAssetLoader.AssetsPathHandler(this))
            .build();
        web = new WebView(this);
        setContentView(web);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setAllowFileAccess(false);
        web.addJavascriptInterface(new Puente(), "CasaNativa");
        web.setWebViewClient(new WebViewClient() {
            @Override public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
                return loader.shouldInterceptRequest(r.getUrl());
            }
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                return !esNuestra(r.getUrl());   // sólo Casa de Puntos (publicada o la copia de adentro); nada de salir a otros sitios
            }
            @Override public void onReceivedError(WebView v, WebResourceRequest r, WebResourceError e) {
                if (r.isForMainFrame() && !enLocal) { enLocal = true; v.loadUrl(LOCAL); }
            }
        });
        web.loadUrl(REMOTO);

        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[] { Manifest.permission.POST_NOTIFICATIONS }, 1);
        }
        Avisos.fijo(this);
        Avisos.programar(this);
    }

    @Override public void onRequestPermissionsResult(int code, String[] p, int[] r) {
        super.onRequestPermissionsResult(code, p, r);
        Avisos.fijo(this);   // ahora que se pudo, aparece el botón fijo
    }

    @Override protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        setIntent(i);
    }

    @Override public void onBackPressed() {
        if (web != null && web.canGoBack()) web.goBack(); else moveTaskToBack(true);
    }

    @Override protected void onDestroy() {
        if (web != null) { web.destroy(); web = null; }
        super.onDestroy();
    }

    private static boolean esNuestra(Uri u) {
        if (u == null) return false;
        String h = u.getHost(), p = u.getPath() == null ? "" : u.getPath();
        return "appassets.androidplatform.net".equals(h) || ("maurogasta-crypto.github.io".equals(h) && p.startsWith("/casapuntos"));
    }

    /** Lo que la página puede pedirle al teléfono (sólo existe dentro de la APK). */
    private class Puente {
        @JavascriptInterface public void abrirPermisos() {
            runOnUiThread(new Runnable() { @Override public void run() { abrirAjustes(); } });
        }
        // casapuntos-13: copia de la sesión de la cuenta de la casa, para que actualizar o abrir sin señal (otra dirección,
        // otro almacenamiento) no pida la contraseña. Privada de la app; allowBackup="false" la deja fuera de las copias.
        @JavascriptInterface public void guardarSesion(String json) {
            if (json != null && json.length() < 20000) getSharedPreferences("sesion", MODE_PRIVATE).edit().putString("usuario", json).apply();
        }
        @JavascriptInterface public String leerSesion() {
            return getSharedPreferences("sesion", MODE_PRIVATE).getString("usuario", "");
        }
        @JavascriptInterface public void borrarSesion() {
            getSharedPreferences("sesion", MODE_PRIVATE).edit().remove("usuario").apply();
        }
    }

    private void abrirAjustes() {
        try {   // Xiaomi: la pantalla de permisos de la app (ahí está «Mostrar en pantalla de bloqueo»)
            Intent i = new Intent("miui.intent.action.APP_PERM_EDITOR");
            i.setClassName("com.miui.securitycenter", "com.miui.permcenter.permissions.PermissionsEditorActivity");
            i.putExtra("extra_pkgname", getPackageName());
            startActivity(i);
            return;
        } catch (Exception ignorado) { }
        try {
            if (Build.VERSION.SDK_INT >= 34) {
                startActivity(new Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, Uri.parse("package:" + getPackageName())));
                return;
            }
        } catch (ActivityNotFoundException ignorado) { }
        startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName())));
    }
}
