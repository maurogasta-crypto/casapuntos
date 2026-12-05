package com.maurogasta.casapuntos;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;

import java.io.File;
import java.io.FileNotFoundException;

/**
 * Dónde deja la CÁMARA la foto de la ficha del día (5-dic-2026: la ficha de la escuela se abre dentro de la APK y pide fotos).
 * Un solo archivo a la vez, en la caché privada de la app; se borra al pedir el siguiente. Sin dependencias (no usa
 * androidx.core.FileProvider): no se exporta, y la cámara entra sólo con el permiso de esa vez (grantUriPermissions).
 */
public class Fotos extends ContentProvider {
    static final String AUTORIDAD = "com.maurogasta.casapuntos.fotos";

    private static File carpeta(Context c) { File d = new File(c.getCacheDir(), "fotos"); d.mkdirs(); return d; }

    /** Una dirección nueva para la próxima foto (y fuera la anterior). */
    static Uri nueva(Context c) {
        File[] viejas = carpeta(c).listFiles();
        if (viejas != null) for (File f : viejas) f.delete();
        return Uri.parse("content://" + AUTORIDAD + "/foto-" + System.currentTimeMillis() + ".jpg");
    }

    /** El archivo de una dirección nuestra, o null si no lo es. */
    static File archivo(Context c, Uri u) {
        String n = u == null ? null : u.getLastPathSegment();
        if (n == null || !n.matches("foto-\\d+\\.jpg") || !AUTORIDAD.equals(u.getAuthority())) return null;
        return new File(carpeta(c), n);
    }

    @Override public boolean onCreate() { return true; }
    @Override public String getType(Uri u) { return "image/jpeg"; }

    @Override public ParcelFileDescriptor openFile(Uri u, String modo) throws FileNotFoundException {
        File f = archivo(getContext(), u);
        if (f == null) throw new FileNotFoundException("no es una foto de la ficha");
        return ParcelFileDescriptor.open(f, ParcelFileDescriptor.parseMode(modo));
    }

    @Override public Cursor query(Uri u, String[] cols, String sel, String[] args, String orden) {
        File f = archivo(getContext(), u);
        if (f == null) return null;
        MatrixCursor c = new MatrixCursor(new String[] { OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE });
        c.addRow(new Object[] { f.getName(), f.length() });
        return c;
    }

    @Override public Uri insert(Uri u, ContentValues v) { return null; }
    @Override public int delete(Uri u, String s, String[] a) { return 0; }
    @Override public int update(Uri u, ContentValues v, String s, String[] a) { return 0; }
}
