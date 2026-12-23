package com.maurogasta.casapuntos;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Al instalar esta versión encima de otra: saca el botón fijo y los avisos que dejó la anterior, sin esperar a que abran la app. */
public class ArranqueReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) { Avisos.quitar(c); }
}
