package com.maurogasta.casapuntos;

import android.Manifest;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.provider.Settings;
import android.speech.tts.TextToSpeech;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.PermissionRequest;
import android.webkit.WebView;
import android.widget.Toast;
import java.util.Locale;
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
    /* 5-dic-2026: la ficha del día de la escuela (repo roli) se abre ADENTRO, desde la tarjeta «📘 La ficha de hoy», y pide fotos. */
    private static final int FOTOS = 7;
    private ValueCallback<Uri[]> alElegir;
    private Uri fotoCamara;
    private Roli roli;   // casapuntos-31: el puente Bluetooth con el robot (Roli.java)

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
        roli = new Roli(this, new Roli.Cuenta() { @Override public void decir(String tipo, String texto) {
            if (web != null) web.evaluateJavascript("window.__roli&&window.__roli(" + org.json.JSONObject.quote(tipo) + "," + org.json.JSONObject.quote(texto) + ")", null);
        } });
        web.addJavascriptInterface(new Puente(), "CasaNativa");
        web.setWebViewClient(new WebViewClient() {
            @Override public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
                return loader.shouldInterceptRequest(r.getUrl());
            }
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                if (esNuestra(r.getUrl())) return false;   // sólo Casa de Puntos (publicada o la copia de adentro) y la ficha de la escuela
                // nada de salir a otros sitios, pero tampoco en silencio (Mauro, 5-dic: «no hizo nada»)
                if (r.hasGesture()) Toast.makeText(MainActivity.this, "Ese enlace no se abre en esta app", Toast.LENGTH_SHORT).show();
                return true;
            }
            @Override public void onReceivedError(WebView v, WebResourceRequest r, WebResourceError e) {
                if (r.isForMainFrame() && !enLocal) { enLocal = true; v.loadUrl(LOCAL); }
            }
        });
        // Sin esto, un <input type="file"> no hace nada dentro de un WebView: se ofrece la cámara y la galería.
        web.setWebChromeClient(new WebChromeClient() {
            // casapuntos-16 (Mauro, 5-dic: los chicos usan la app con la pantalla bloqueada): la ficha de la escuela saca la foto
            // con la cámara DENTRO de la página, porque la app de cámara o la galería piden desbloquear. Sólo a nuestra dirección,
            // sólo video, y sólo si el permiso ya se dio (se pide al abrir la app, cuando la abre un adulto).
            @Override public void onPermissionRequest(final PermissionRequest pr) {
                runOnUiThread(new Runnable() { @Override public void run() {
                    Uri o = pr.getOrigin();
                    boolean nuestra = o != null && "https".equals(o.getScheme()) && "maurogasta-crypto.github.io".equals(o.getHost());
                    boolean soloVideo = true;
                    for (String r : pr.getResources()) if (!PermissionRequest.RESOURCE_VIDEO_CAPTURE.equals(r)) soloVideo = false;
                    if (nuestra && soloVideo && checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                        pr.grant(new String[] { PermissionRequest.RESOURCE_VIDEO_CAPTURE });
                    } else {
                        pr.deny();
                        if (nuestra && soloVideo) requestPermissions(new String[] { Manifest.permission.CAMERA }, 2);
                    }
                } });
            }
            @Override public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams p) {
                if (alElegir != null) alElegir.onReceiveValue(null);
                alElegir = cb;
                Intent galeria = new Intent(Intent.ACTION_GET_CONTENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*");
                if (p.getMode() == FileChooserParams.MODE_OPEN_MULTIPLE) galeria.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
                fotoCamara = Fotos.nueva(MainActivity.this);
                Intent camara = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
                camara.putExtra(MediaStore.EXTRA_OUTPUT, fotoCamara);
                camara.setClipData(ClipData.newRawUri("", fotoCamara));
                camara.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_READ_URI_PERMISSION);
                Intent elegir = Intent.createChooser(galeria, "Foto del trabajo");
                elegir.putExtra(Intent.EXTRA_INITIAL_INTENTS, new Intent[] { camara });
                try { startActivityForResult(elegir, FOTOS); }
                catch (ActivityNotFoundException | SecurityException e) { alElegir = null; cb.onReceiveValue(null); return false; }
                return true;
            }
        });
        Entrada.abrir(this, web, REMOTO, false);   // casapuntos-35: con la sesión que registró Timón, si hay

        // Al abrir se pide la cámara (la de la ficha de la escuela): con la pantalla bloqueada no se podría.
        if (checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) requestPermissions(new String[] { Manifest.permission.CAMERA }, 1);
        Avisos.quitar(this);              // 23-dic-2026: sin botón fijo ni avisos que la abran solos
        Actualizador.buscar(this);        // si hay una APK nueva, la ofrece (a lo sumo cada 6 h)
    }

    @Override protected void onActivityResult(int pedido, int resultado, Intent datos) {
        if (pedido == Roli.PRENDER) { if (resultado == RESULT_OK) roli.conectar(); return; }
        if (pedido != FOTOS || alElegir == null) { super.onActivityResult(pedido, resultado, datos); return; }
        Uri[] elegidas = null;
        if (resultado == RESULT_OK) {
            ClipData varias = datos == null ? null : datos.getClipData();
            if (varias != null && varias.getItemCount() > 0) {
                elegidas = new Uri[varias.getItemCount()];
                for (int i = 0; i < elegidas.length; i++) elegidas[i] = varias.getItemAt(i).getUri();
            } else if (datos != null && datos.getData() != null) {
                elegidas = new Uri[] { datos.getData() };
            } else {   // la cámara no devuelve nada: la foto quedó en el archivo que le dimos
                java.io.File f = Fotos.archivo(this, fotoCamara);
                if (f != null && f.length() > 0) elegidas = new Uri[] { fotoCamara };
            }
        }
        alElegir.onReceiveValue(elegidas);
        alElegir = null;
    }

    @Override public void onRequestPermissionsResult(int code, String[] p, int[] r) {
        super.onRequestPermissionsResult(code, p, r);
        if (code == Roli.PERMISOS) roli.respondieronPermiso();
    }

    @Override protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        setIntent(i);
        if (web != null) Entrada.abrir(this, web, REMOTO, true);
    }

    @Override public void onBackPressed() {
        if (web != null && web.canGoBack()) web.goBack(); else moveTaskToBack(true);
    }

    // casapuntos-23: el WebView no trae speechSynthesis; la voz sale del sintetizador del teléfono (portugués de Brasil, un poco lento).
    private TextToSpeech tts;
    private boolean ttsListo = false;
    private String ttsPendiente;

    private void leerEnVoz(String texto) {
        if (texto == null || texto.length() == 0 || texto.length() > 600) return;
        if (tts != null && ttsListo) { decir(texto); return; }
        ttsPendiente = texto;
        if (tts != null) return;   // todavía arrancando: lo dice cuando esté listo
        tts = new TextToSpeech(getApplicationContext(), new TextToSpeech.OnInitListener() {
            @Override public void onInit(int estado) {
                if (estado != TextToSpeech.SUCCESS || tts == null) {
                    tts = null; ttsPendiente = null;
                    Toast.makeText(MainActivity.this, "Este celular no puede leer en voz alta.", Toast.LENGTH_LONG).show();
                    return;
                }
                int r = tts.setLanguage(new Locale("pt", "BR"));
                if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) {
                    tts.shutdown(); tts = null; ttsPendiente = null;
                    Toast.makeText(MainActivity.this, "No hay voz en portugués en este celular. Se instala en Ajustes → Idioma → Salida de texto a voz.", Toast.LENGTH_LONG).show();
                    return;
                }
                tts.setSpeechRate(0.85f);
                ttsListo = true;
                if (ttsPendiente != null) { decir(ttsPendiente); ttsPendiente = null; }
            }
        });
    }

    private void decir(String t) {
        tts.stop();
        tts.speak(t, TextToSpeech.QUEUE_FLUSH, null, "cp");
    }

    @Override protected void onResume() {
        super.onResume();
        if (web != null) web.evaluateJavascript("window.__bandomaps&&window.__bandomaps()", null);   // casapuntos-41: volvió de BandoMaps
    }

    @Override protected void onStop() {
        if (roli != null) roli.frenar();   // si la app deja de verse, Roli no sigue andando solo
        super.onStop();
    }

    @Override protected void onDestroy() {
        if (roli != null) roli.cerrar();
        if (tts != null) { tts.shutdown(); tts = null; ttsListo = false; }
        if (web != null) { web.destroy(); web = null; }
        super.onDestroy();
    }

    private static boolean esNuestra(Uri u) {
        if (u == null) return false;
        String h = u.getHost(), p = u.getPath() == null ? "" : u.getPath();
        return "appassets.androidplatform.net".equals(h) || ("maurogasta-crypto.github.io".equals(h)
            && (p.startsWith("/casapuntos") || p.equals("/roli/fichas.html") || p.equals("/roli/guia.html") || p.equals("/roli/mando.html") || p.equals("/roli/cubo.html")));   // la ficha del día de la escuela (5-dic-2026), su guía completa (7-dic-2026) y el mando de Roli (22-dic-2026)
    }

    /** Lo que la página puede pedirle al teléfono (sólo existe dentro de la APK). */
    private class Puente {
        // casapuntos-15: la página pregunta esto para saber que esta APK abre la ficha de la escuela (las de antes no la dejaban).
        @JavascriptInterface public boolean abreEscuela() { return true; }
        // casapuntos-16: y esto, que la ficha puede sacar la foto con la cámara adentro de la página.
        @JavascriptInterface public boolean camaraAdentro() { return true; }
        // casapuntos-30: la guía completa de la ficha (guia.html de la escuela) se abre adentro.
        @JavascriptInterface public boolean abreGuia() { return true; }
        // casapuntos-32: el tutorial del cubo mágico (cubo.html del repo roli) se abre adentro.
        @JavascriptInterface public boolean abreCubo() { return true; }
        // casapuntos-40: practicar canciones. En su propia pantalla (BandoMapsActivity), porque es otro sitio y no puede ver este puente.
        // casapuntos-41: `contador` es el que corre adentro de BandoMaps; lo manda la página, así se corrige sin otra APK. Lo que cuenta se lee acá.
        @JavascriptInterface public void abrirBandoMaps(final String contador) {
            runOnUiThread(new Runnable() { @Override public void run() {
                startActivity(new Intent(MainActivity.this, BandoMapsActivity.class).putExtra("contador", contador));
            } });
        }
        @JavascriptInterface public String leerPractica() { return BandoMapsActivity.guardado(MainActivity.this).getString("cuenta", "{}"); }
        @JavascriptInterface public void borrarPractica() { BandoMapsActivity.guardado(MainActivity.this).edit().clear().apply(); }
        // casapuntos-31: manejar a Roli por Bluetooth (mando.html del repo roli).
        @JavascriptInterface public boolean mandoRoli() { return true; }
        @JavascriptInterface public void roliConectar() { runOnUiThread(new Runnable() { @Override public void run() { roli.conectar(); } }); }
        @JavascriptInterface public void roliCortar() { runOnUiThread(new Runnable() { @Override public void run() { roli.cerrar(); if (web != null) web.evaluateJavascript("window.__roli&&window.__roli('cortado','Desconectado.')", null); } }); }
        @JavascriptInterface public void roliEnviar(final String t) { runOnUiThread(new Runnable() { @Override public void run() { roli.enviar(t); } }); }
        // casapuntos-23: la página lee en voz alta lo que está escrito en portugués (el botón 🔊).
        @JavascriptInterface public boolean hablarPt() { return true; }
        @JavascriptInterface public void hablar(final String texto) {
            runOnUiThread(new Runnable() { @Override public void run() { leerEnVoz(texto); } });
        }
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
        startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName())));
    }
}
