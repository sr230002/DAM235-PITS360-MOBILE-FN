package com.dramos.pits360.data;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.UUID;

/**
 * Fotos en el almacenamiento privado del dispositivo (filesDir/fotos).
 * Sobreviven al reinicio y se ven sin red: la ruta se guarda en Room
 * (VehiculoEntity.fotoLocalPath) y el archivo vive en el disco.
 */
public final class FotoLocalStore {

    private static final String CARPETA = "fotos";

    private FotoLocalStore() {}

    /** Copia el contenido del Uri a filesDir/fotos/<uuid>.jpg. null si no se pudo. */
    public static String guardar(Context context, Uri uri) {
        if (context == null || uri == null) return null;
        File dir = new File(context.getFilesDir(), CARPETA);
        if (!dir.exists() && !dir.mkdirs()) return null;
        File destino = new File(dir, UUID.randomUUID() + ".jpg");
        try (InputStream in = context.getContentResolver().openInputStream(uri)) {
            if (in == null) return null;
            try (OutputStream out = new FileOutputStream(destino)) {
                byte[] buffer = new byte[8192];
                int leidos;
                while ((leidos = in.read(buffer)) != -1) {
                    out.write(buffer, 0, leidos);
                }
            }
            return destino.getAbsolutePath();
        } catch (Exception e) {
            // No queda un archivo a medias.
            destino.delete();
            return null;
        }
    }

    /** Lee la foto del disco. null si no existe o no se puede decodificar. */
    public static Bitmap leer(String ruta) {
        if (ruta == null || ruta.isEmpty()) return null;
        File f = new File(ruta);
        if (!f.exists()) return null;
        return BitmapFactory.decodeFile(ruta);
    }

    /** Borra la foto local. Silencioso si ya no existe. */
    public static void borrar(String ruta) {
        if (ruta == null || ruta.isEmpty()) return;
        new File(ruta).delete();
    }
}
