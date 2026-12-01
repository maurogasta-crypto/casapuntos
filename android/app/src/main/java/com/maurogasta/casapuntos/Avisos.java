package com.maurogasta.casapuntos;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import java.util.Calendar;

/** Notificación fija en el bloqueo y avisos que abren la app solos. Las horas se cambian acá. */
final class Avisos {
    static final String CANAL_FIJO = "puntos_fijo";
    static final String CANAL_AVISO = "puntos_aviso";
    static final int ID_FIJO = 1;

    /** Hora, minuto y texto de cada aviso del día (después de comer y antes de dormir). */
    static final int[][] HORAS = { {9, 0}, {14, 0}, {21, 30} };
    static final String[] TEXTOS = {
        "¿Ya tendiste la cama y te lavaste los dientes?",
        "Después de comer: ¡a lavarse los dientes y la cocina!",
        "Antes de dormir: ¿qué hiciste hoy? ¡Anotalo y sumá puntos!"
    };

    private Avisos() {}

    static void canales(Context c) {
        if (Build.VERSION.SDK_INT < 26) return;
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        NotificationChannel fijo = new NotificationChannel(CANAL_FIJO, "Acceso rápido", NotificationManager.IMPORTANCE_LOW);
        fijo.setDescription("Botón fijo para anotar tareas desde la pantalla de bloqueo");
        fijo.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
        fijo.setShowBadge(false);
        NotificationChannel aviso = new NotificationChannel(CANAL_AVISO, "Recordatorios", NotificationManager.IMPORTANCE_HIGH);
        aviso.setDescription("Avisos a la hora de comer y de dormir que abren la app");
        aviso.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
        nm.createNotificationChannel(fijo);
        nm.createNotificationChannel(aviso);
    }

    private static PendingIntent abrir(Context c, int codigo) {
        Intent i = new Intent(c, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        return PendingIntent.getActivity(c, codigo, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    /** La notificación que queda fija: se ve en el bloqueo y abre la app. En Android 12 o más, su botón abre sin desbloquear. */
    static void fijo(Context c) {
        canales(c);
        PendingIntent pi = abrir(c, 10);
        Notification.Builder b = (Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(c, CANAL_FIJO) : new Notification.Builder(c))
            .setSmallIcon(R.drawable.ic_stat_star)
            .setContentTitle("Casa de Puntos")
            .setContentText("Tocá para anotar una tarea")
            .setContentIntent(pi)
            .setOngoing(true)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setCategory(Notification.CATEGORY_STATUS);
        Notification.Action.Builder a = new Notification.Action.Builder(null, "Anotar tarea", abrir(c, 11));
        if (Build.VERSION.SDK_INT >= 31) a.setAuthenticationRequired(false);
        b.addAction(a.build());
        try { c.getSystemService(NotificationManager.class).notify(ID_FIJO, b.build()); } catch (SecurityException ignorado) { }
    }

    /** Un recordatorio que, con la pantalla apagada o bloqueada, abre la app encima del bloqueo. */
    static void aviso(Context c, int cual) {
        canales(c);
        PendingIntent pi = abrir(c, 20 + cual);
        Notification.Builder b = (Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(c, CANAL_AVISO) : new Notification.Builder(c))
            .setSmallIcon(R.drawable.ic_stat_star)
            .setContentTitle("Casa de Puntos")
            .setContentText(TEXTOS[cual])
            .setContentIntent(pi)
            .setAutoCancel(true)
            .setPriority(Notification.PRIORITY_HIGH)
            .setCategory(Notification.CATEGORY_REMINDER)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setFullScreenIntent(pi, true);
        try { c.getSystemService(NotificationManager.class).notify(100 + cual, b.build()); } catch (SecurityException ignorado) { }
    }

    private static long proxima(int cual) {
        Calendar t = Calendar.getInstance();
        t.set(Calendar.HOUR_OF_DAY, HORAS[cual][0]);
        t.set(Calendar.MINUTE, HORAS[cual][1]);
        t.set(Calendar.SECOND, 0);
        t.set(Calendar.MILLISECOND, 0);
        if (t.getTimeInMillis() <= System.currentTimeMillis() + 1000) t.add(Calendar.DAY_OF_YEAR, 1);
        return t.getTimeInMillis();
    }

    /** Deja programado el próximo aviso de cada franja. Cada vez que suena, se reprograma el siguiente. */
    static void programar(Context c) {
        AlarmManager am = c.getSystemService(AlarmManager.class);
        for (int i = 0; i < HORAS.length; i++) {
            Intent in = new Intent(c, AvisoReceiver.class).putExtra("cual", i);
            PendingIntent pi = PendingIntent.getBroadcast(c, 30 + i, in, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, proxima(i), pi);
        }
    }
}
