package com.dramos.pits360.data.util;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.net.Uri;

import androidx.annotation.Nullable;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * Re-encode de la foto elegida a JPEG: la API solo acepta image/jpeg, image/png
 * e image/webp y hasta 5 MB. Un HEIC de galeria (Samsung) se decodifica y sale
 * como .jpg, que es lo que sube OkHttp.
 */
public final class ImageOptimizer {

    /** Suficiente para una miniatura de catalogo; menos bytes, menos timeout. */
    private static final int LADO_MAX = 1600;
    private static final long MAX_BYTES = 5L * 1024 * 1024;
    private static final int CALIDAD = 85;
    private static final int CALIDAD_BAJA = 75;

    private ImageOptimizer() {}

    /** JPEG en cacheDir (lado mayor <= 1600, <= 5 MB) o null si no se pudo decodificar. */
    @Nullable
    public static File aJpeg(Context context, Uri uri) {
        if (context == null || uri == null) {
            return null;
        }
        Bitmap original = decodificar(context, uri);
        if (original == null) {
            return null;
        }
        Bitmap listo = ajustar(context, uri, original);
        File destino = new File(context.getCacheDir(),
                "foto_" + System.currentTimeMillis() + ".jpg");
        boolean ok = comprimir(listo, destino, CALIDAD);
        if (ok && destino.length() > MAX_BYTES) {
            ok = comprimir(listo, destino, CALIDAD_BAJA);
        }
        listo.recycle();
        if (!ok || destino.length() == 0 || destino.length() > MAX_BYTES) {
            destino.delete();
            return null;
        }
        return destino;
    }

    /** Decodifica con inSampleSize: nunca carga los 12 MP completos en memoria. */
    @Nullable
    private static Bitmap decodificar(Context context, Uri uri) {
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            try (InputStream in = context.getContentResolver().openInputStream(uri)) {
                if (in == null) {
                    return null;
                }
                BitmapFactory.decodeStream(in, null, bounds);
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                return null;
            }
            BitmapFactory.Options opciones = new BitmapFactory.Options();
            opciones.inSampleSize = muestra(bounds.outWidth, bounds.outHeight);
            try (InputStream in = context.getContentResolver().openInputStream(uri)) {
                if (in == null) {
                    return null;
                }
                return BitmapFactory.decodeStream(in, null, opciones);
            }
        } catch (Exception e) {
            // HEIC en API < 28 o uri ilegible: el caller avisa con snackbar.
            return null;
        }
    }

    private static int muestra(int ancho, int alto) {
        int mayor = Math.max(ancho, alto);
        int muestra = 1;
        while (mayor / (muestra * 2) >= LADO_MAX) {
            muestra *= 2;
        }
        return muestra;
    }

    /** Rota segun EXIF y deja el lado mayor en LADO_MAX. */
    private static Bitmap ajustar(Context context, Uri uri, Bitmap original) {
        int grados = gradosExif(context, uri);
        float escala = Math.min(1f,
                (float) LADO_MAX / Math.max(original.getWidth(), original.getHeight()));
        if (grados == 0 && escala >= 1f) {
            return original;
        }
        Matrix matriz = new Matrix();
        matriz.postRotate(grados);
        matriz.postScale(escala, escala);
        Bitmap rotado = Bitmap.createBitmap(original, 0, 0, original.getWidth(),
                original.getHeight(), matriz, true);
        if (rotado != original) {
            original.recycle();
        }
        return rotado;
    }

    // shortcut: ignora el espejo EXIF (ORIENTATION_FLIP_*); raro en fotos de galeria.
    private static int gradosExif(Context context, Uri uri) {
        try (InputStream in = context.getContentResolver().openInputStream(uri)) {
            if (in == null) {
                return 0;
            }
            int orientacion = new ExifInterface(in)
                    .getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
            if (orientacion == ExifInterface.ORIENTATION_ROTATE_90) {
                return 90;
            }
            if (orientacion == ExifInterface.ORIENTATION_ROTATE_180) {
                return 180;
            }
            if (orientacion == ExifInterface.ORIENTATION_ROTATE_270) {
                return 270;
            }
            return 0;
        } catch (Exception e) {
            return 0;
        }
    }

    private static boolean comprimir(Bitmap bitmap, File destino, int calidad) {
        try (OutputStream out = new FileOutputStream(destino)) {
            return bitmap.compress(Bitmap.CompressFormat.JPEG, calidad, out);
        } catch (Exception e) {
            return false;
        }
    }
}
