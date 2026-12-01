package com.maurogasta.casapuntos;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class AvisoReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        Avisos.aviso(c, i.getIntExtra("cual", 0));
        Avisos.programar(c);   // reprograma el de mañana
        Avisos.fijo(c);        // y se asegura de que el botón fijo siga ahí
    }
}
