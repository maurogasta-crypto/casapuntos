package com.maurogasta.casapuntos;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Al prender el teléfono o actualizar la app: vuelve a poner el botón fijo y los avisos. */
public class ArranqueReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        Avisos.fijo(c);
        Avisos.programar(c);
    }
}
