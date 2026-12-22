package com.maurogasta.casapuntos;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothGatt;
import android.bluetooth.BluetoothGattCallback;
import android.bluetooth.BluetoothGattCharacteristic;
import android.bluetooth.BluetoothGattDescriptor;
import android.bluetooth.BluetoothGattService;
import android.bluetooth.BluetoothManager;
import android.bluetooth.BluetoothProfile;
import android.bluetooth.le.BluetoothLeScanner;
import android.bluetooth.le.ScanCallback;
import android.bluetooth.le.ScanResult;
import android.bluetooth.le.ScanSettings;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.ParcelUuid;

import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * casapuntos-31 (Mauro, 22-dic-2026: «dar órdenes de comando para mover al robot por Bluetooth… desde una propia interfaz de la aplicación de casapuntos»):
 * el puente con Roli. Su módulo dice «HC-06» pero es BLE (servicio FFE0, característica FFE1, 20 bytes por paquete), igual que en laptop/consola_robot.py del
 * repo roli. La pantalla es mando.html de ese repo; acá sólo se busca, se conecta, se manda y se escucha. Sin dependencias: es el Bluetooth de Android.
 * Todo corre en el hilo principal. Avisa por `cuenta`: estado, conectado, dato, cortado, error.
 */
@SuppressLint("MissingPermission")   // cada camino pasa antes por conPermiso()
final class Roli {
    interface Cuenta { void decir(String tipo, String texto); }
    static final int PERMISOS = 9, PRENDER = 10;
    private static final UUID FFE0 = UUID.fromString("0000ffe0-0000-1000-8000-00805f9b34fb");
    private static final UUID FFE1 = UUID.fromString("0000ffe1-0000-1000-8000-00805f9b34fb");
    private static final UUID CCCD = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb");
    private static final long BUSCAR_MS = 12000, CONECTAR_MS = 12000, ENTRE_PAQUETES_MS = 30, SIN_AVISO_MS = 1000;

    private final Activity a;
    private final Cuenta cuenta;
    private final Handler h = new Handler(Looper.getMainLooper());
    private final ArrayDeque<byte[]> cola = new ArrayDeque<>();
    private BluetoothLeScanner escaner;
    private BluetoothGatt gatt;
    private BluetoothGattCharacteristic car;
    private boolean escribiendo = false, listo = false;

    Roli(Activity a, Cuenta c) { this.a = a; this.cuenta = c; }

    private static String[] pide() {
        return Build.VERSION.SDK_INT >= 31
            ? new String[] { Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT }
            : new String[] { Manifest.permission.ACCESS_FINE_LOCATION };   // hasta Android 11, buscar por Bluetooth pide «ubicación»; no se usa para otra cosa
    }

    private boolean conPermiso() {
        List<String> faltan = new ArrayList<>();
        for (String p : pide()) if (a.checkSelfPermission(p) != PackageManager.PERMISSION_GRANTED) faltan.add(p);
        if (faltan.isEmpty()) return true;
        cuenta.decir("estado", "Android pide permiso para usar el Bluetooth. Si no aparece, desbloqueá el teléfono.");
        a.requestPermissions(faltan.toArray(new String[0]), PERMISOS);
        return false;
    }

    void respondieronPermiso() {
        for (String p : pide()) if (a.checkSelfPermission(p) != PackageManager.PERMISSION_GRANTED) {
            cuenta.decir("error", "Sin ese permiso no puedo hablar con Roli. Se da en Ajustes → Aplicaciones → Casa de Puntos → Permisos.");
            return;
        }
        conectar();
    }

    void conectar() {
        if (!conPermiso()) return;
        BluetoothManager m = (BluetoothManager) a.getSystemService(Context.BLUETOOTH_SERVICE);
        BluetoothAdapter ad = m == null ? null : m.getAdapter();
        if (ad == null) { cuenta.decir("error", "Este aparato no tiene Bluetooth."); return; }
        if (!ad.isEnabled()) {
            cuenta.decir("estado", "El Bluetooth está apagado: prendelo.");
            try { a.startActivityForResult(new Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE), PRENDER); }
            catch (RuntimeException e) { cuenta.decir("error", "Prendé el Bluetooth en los ajustes y probá de nuevo."); }
            return;
        }
        cerrar();
        escaner = ad.getBluetoothLeScanner();
        if (escaner == null) { cuenta.decir("error", "El Bluetooth todavía no está listo. Probá de nuevo."); return; }
        cuenta.decir("estado", "Buscando a Roli…");
        try {
            escaner.startScan(null, new ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build(), alVer);
        } catch (RuntimeException e) { escaner = null; cuenta.decir("error", "No pude buscar: " + e.getMessage()); return; }
        h.postDelayed(noAparece, BUSCAR_MS);
    }

    private final Runnable noAparece = new Runnable() { @Override public void run() {
        dejarDeBuscar();
        cuenta.decir("error", "No encuentro a Roli. ¿Está prendido? ¿La laptop está desconectada de él?"
            + (Build.VERSION.SDK_INT < 31 ? " En este Android, además, tiene que estar prendida la ubicación." : ""));
    } };
    private final Runnable noConecta = new Runnable() { @Override public void run() {
        cerrar();
        cuenta.decir("error", "Lo encontré pero no contestó. Apagá y prendé a Roli, y probá de nuevo.");
    } };

    private final ScanCallback alVer = new ScanCallback() {
        @Override public void onScanResult(int tipo, final ScanResult r) {
            h.post(new Runnable() { @Override public void run() { if (escaner != null && esRoli(r)) unir(r.getDevice()); } });
        }
        @Override public void onScanFailed(final int c) {
            h.post(new Runnable() { @Override public void run() { dejarDeBuscar(); cuenta.decir("error", "No pude buscar (código " + c + "). Apagá y prendé el Bluetooth."); } });
        }
    };

    private static boolean esRoli(ScanResult r) {
        if (r.getScanRecord() == null) return false;
        List<ParcelUuid> s = r.getScanRecord().getServiceUuids();
        if (s != null && s.contains(new ParcelUuid(FFE0))) return true;
        String n = r.getScanRecord().getDeviceName();
        return n != null && (n.startsWith("HC-0") || n.startsWith("Roli"));
    }

    private void dejarDeBuscar() {
        h.removeCallbacks(noAparece);
        if (escaner == null) return;
        try { escaner.stopScan(alVer); } catch (RuntimeException ignorado) { }
        escaner = null;
    }

    private void unir(BluetoothDevice d) {
        dejarDeBuscar();
        cuenta.decir("estado", "Conectando…");
        h.postDelayed(noConecta, CONECTAR_MS);
        gatt = d.connectGatt(a, false, eventos, BluetoothDevice.TRANSPORT_LE);
    }

    private final BluetoothGattCallback eventos = new BluetoothGattCallback() {
        private void en(final BluetoothGatt g, final Runnable r) { h.post(new Runnable() { @Override public void run() { if (g == gatt) r.run(); } }); }
        @Override public void onConnectionStateChange(final BluetoothGatt g, final int st, final int nuevo) {
            en(g, new Runnable() { @Override public void run() {
                if (nuevo == BluetoothProfile.STATE_CONNECTED && st == BluetoothGatt.GATT_SUCCESS) { g.discoverServices(); return; }
                if (nuevo == BluetoothProfile.STATE_DISCONNECTED) { cerrar(); cuenta.decir("cortado", "Se cortó la conexión con Roli. Tocá «Conectar»."); }
            } });
        }
        @Override public void onServicesDiscovered(final BluetoothGatt g, int st) {
            en(g, new Runnable() { @Override public void run() {
                BluetoothGattService s = g.getService(FFE0);
                car = s == null ? null : s.getCharacteristic(FFE1);
                if (car == null) { cerrar(); cuenta.decir("error", "Ese aparato no es Roli."); return; }
                g.setCharacteristicNotification(car, true);
                BluetoothGattDescriptor d = car.getDescriptor(CCCD);
                if (d != null) { d.setValue(BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE); if (g.writeDescriptor(d)) return; }
                conectado();
            } });
        }
        @Override public void onDescriptorWrite(BluetoothGatt g, BluetoothGattDescriptor d, int st) {
            en(g, new Runnable() { @Override public void run() { conectado(); } });
        }
        @Override public void onCharacteristicWrite(BluetoothGatt g, BluetoothGattCharacteristic c, int st) {
            en(g, new Runnable() { @Override public void run() { h.removeCallbacks(seguir); h.postDelayed(seguir, ENTRE_PAQUETES_MS); } });
        }
        @Override public void onCharacteristicChanged(BluetoothGatt g, BluetoothGattCharacteristic c) {
            byte[] v = c.getValue();
            if (v == null) return;
            final String t = new String(v, StandardCharsets.ISO_8859_1);
            en(g, new Runnable() { @Override public void run() { cuenta.decir("dato", t); } });
        }
    };

    private void conectado() {
        if (listo) return;
        listo = true;
        h.removeCallbacks(noConecta);
        cuenta.decir("conectado", "");
    }

    void enviar(String t) {
        if (!listo || t == null || t.length() > 200) return;
        byte[] b = t.getBytes(StandardCharsets.US_ASCII);
        for (int i = 0; i < b.length; i += 20) cola.add(java.util.Arrays.copyOfRange(b, i, Math.min(b.length, i + 20)));
        if (!escribiendo) escribirUno();
    }

    private final Runnable seguir = new Runnable() { @Override public void run() { escribiendo = false; escribirUno(); } };

    private void escribirUno() {
        if (gatt == null || car == null || cola.isEmpty()) return;
        boolean sinRespuesta = (car.getProperties() & BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE) != 0;
        car.setWriteType(sinRespuesta ? BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE : BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT);
        car.setValue(cola.peek());
        escribiendo = true;
        if (gatt.writeCharacteristic(car)) { cola.poll(); h.postDelayed(seguir, SIN_AVISO_MS); }   // si Android no avisa que salió, se sigue igual
        else h.postDelayed(seguir, ENTRE_PAQUETES_MS);                                              // ocupado: se reintenta el mismo paquete
    }

    /** La app dejó de verse: que Roli no siga andando solo. */
    void frenar() { if (listo) { cola.clear(); enviar("parar\n"); } }

    void cerrar() {
        dejarDeBuscar();
        h.removeCallbacks(noConecta); h.removeCallbacks(seguir);
        cola.clear(); escribiendo = false; listo = false; car = null;
        BluetoothGatt g = gatt; gatt = null;
        if (g != null) { try { g.disconnect(); g.close(); } catch (RuntimeException ignorado) { } }
    }
}
