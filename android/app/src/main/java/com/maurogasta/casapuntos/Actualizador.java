package com.maurogasta.casapuntos;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * Averigua si hay una APK más nueva y ofrece bajarla (sale de la plantilla `casaverde-apk`; PROTOCOLO-APK de `datos-taller`).
 * Una diferencia con la plantilla: esta APK se vuelve a armar con cada cambio de la PÁGINA, que ya llega sola sin reinstalar. Por eso no
 * compara el número de compilación sino `nativa` (cuándo cambió por última vez la carpeta `android/`): sólo avisa si cambió la app.
 * Al abrir, como mucho cada 6 horas. Android no deja instalar sin que la persona toque «Instalar».
 */
final class Actualizador {
    private static final String BASE = "https://github.com/maurogasta-crypto/casapuntos/releases/download/ultimo/";
    private static final long INTERVALO = 6L * 3600 * 1000;
    private static volatile boolean ofrecida = false;

    private Actualizador() {}

    static void buscar(final Activity a) {
        final SharedPreferences sp = a.getSharedPreferences("actualizador", Context.MODE_PRIVATE);
        long ahora = System.currentTimeMillis();
        if (ahora - sp.getLong("ultima", 0) < INTERVALO) return;
        new Thread(new Runnable() {
            @Override public void run() {
                int nueva = 0;
                try {
                    HttpURLConnection c = (HttpURLConnection) new URL(BASE + "version.json").openConnection();
                    c.setConnectTimeout(8000); c.setReadTimeout(8000); c.setInstanceFollowRedirects(true);
                    if (c.getResponseCode() == 200) {
                        BufferedReader r = new BufferedReader(new InputStreamReader(c.getInputStream(), "UTF-8"));
                        StringBuilder s = new StringBuilder(); String l;
                        while ((l = r.readLine()) != null && s.length() < 500) s.append(l);
                        r.close();
                        java.util.regex.Matcher m = java.util.regex.Pattern.compile("\"nativa\"\\s*:\\s*(\\d+)").matcher(s);
                        if (m.find()) nueva = Integer.parseInt(m.group(1));
                    }
                    c.disconnect();
                    sp.edit().putLong("ultima", System.currentTimeMillis()).apply();
                } catch (Exception e) {
                    return;   // sin señal: se prueba la próxima vez que se abra
                }
                if (nueva > BuildConfig.NATIVA) ofrecer(a, BASE + "CasaDePuntos.apk");
            }
        }).start();
    }

    private static void ofrecer(final Activity a, final String url) {
        if (ofrecida) return;
        ofrecida = true;
        a.runOnUiThread(new Runnable() {
            @Override public void run() {
                if (a.isFinishing()) { ofrecida = false; return; }
                new AlertDialog.Builder(a)
                    .setTitle("Hay una versión nueva")
                    .setMessage("Se baja la nueva versión de la app y, al terminar, tocá el archivo para instalarla encima (no se pierde nada).")
                    .setPositiveButton("Actualizar", new DialogInterface.OnClickListener() {
                        @Override public void onClick(DialogInterface d, int w) {
                            ofrecida = false;
                            try { a.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))); } catch (Exception e) { /* sin navegador: nada que hacer */ }
                        }
                    })
                    .setNegativeButton("Después", new DialogInterface.OnClickListener() {
                        @Override public void onClick(DialogInterface d, int w) { ofrecida = false; }
                    })
                    .setOnCancelListener(new DialogInterface.OnCancelListener() {
                        @Override public void onCancel(DialogInterface d) { ofrecida = false; }
                    })
                    .show();
            }
        });
    }
}
