package com.maurogasta.casapuntos;

import android.app.AlarmManager;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;

/**
 * Casa de Puntos NO avisa nada (Mauro, 23-dic-2026: «dejar Casa de Puntos sin el despertarse automáticamente en la barra de
 * notificaciones, porque molesta mucho»). Hasta entonces había un botón fijo en la barra y tres avisos por día (9:00, 14:00 y 21:30)
 * que abrían la app solos. Acá queda sólo la limpieza de lo que dejó una APK de antes. El manifiesto tampoco pide ya el permiso de
 * notificaciones, así que la app no puede volver a mostrar una aunque alguien lo intente.
 */
final class Avisos {
    private Avisos() {}

    static void quitar(Context c) {
        try {
            NotificationManager nm = c.getSystemService(NotificationManager.class);
            nm.cancelAll();
            nm.deleteNotificationChannel("puntos_fijo");
            nm.deleteNotificationChannel("puntos_aviso");
        } catch (RuntimeException ignorado) { }
        try {   // las tres alarmas de antes: mismo receptor y mismos códigos (30, 31 y 32) que cuando se programaron
            AlarmManager am = c.getSystemService(AlarmManager.class);
            for (int i = 0; i < 3; i++) {
                Intent in = new Intent().setClassName(c, "com.maurogasta.casapuntos.AvisoReceiver");
                PendingIntent pi = PendingIntent.getBroadcast(c, 30 + i, in, PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE);
                if (pi != null) { am.cancel(pi); pi.cancel(); }
            }
        } catch (RuntimeException ignorado) { }
    }
}
