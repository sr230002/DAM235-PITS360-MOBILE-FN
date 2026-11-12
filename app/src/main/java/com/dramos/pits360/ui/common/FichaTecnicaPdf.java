package com.dramos.pits360.ui.common;

import android.content.ContentValues;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;

import androidx.annotation.NonNull;
import androidx.core.content.FileProvider;

import com.dramos.pits360.R;
import com.dramos.pits360.data.util.Combustible;
import com.dramos.pits360.model.Orden;
import com.dramos.pits360.model.Vehiculo;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Ficha tecnica del vehiculo en PDF, generada en el dispositivo con PdfDocument.
 * API 29+: MediaStore.Downloads (visible en Descargas). API 24-28: carpeta privada
 * de documentos + FileProvider para abrirla o compartirla.
 */
public final class FichaTecnicaPdf {

    private static final int ANCHO = 595;   // A4 en puntos
    private static final int ALTO = 842;
    private static final int MARGEN = 40;
    private static final int NARANJA = 0xFFF97316;
    private static final int FILA_PAR = 0xFFF1F5F9;
    private static final int BORDE = 0xFFE2E8F0;
    private static final int TEXTO = 0xFF0F172A;
    private static final int TEXTO_SUAVE = 0xFF64748B;

    /** Cabecera de columnas del historial (x, ancho). */
    private static final float[] COL_X = {MARGEN, 120, 200, 295, 455};
    private static final float[] COL_W = {80, 80, 95, 160, 100};

    private FichaTecnicaPdf() {}

    /** PDF guardado y su ruta legible para el usuario. */
    public static final class Resultado {
        public final Uri uri;
        public final String ruta;

        Resultado(Uri uri, String ruta) {
            this.uri = uri;
            this.ruta = ruta;
        }
    }

    public static Resultado generar(@NonNull Context ctx, @NonNull Vehiculo vehiculo,
                                    List<Orden> ordenes) throws IOException {
        PdfDocument documento = new PdfDocument();
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        Resultado resultado;
        try {
            PdfDocument.Page page = nuevaPagina(documento, 1);
            int y = dibujarCabecera(ctx, page.getCanvas(), vehiculo);
            y = dibujarDatos(ctx, page.getCanvas(), vehiculo, y);
            dibujarHistorial(ctx, documento, page, paint, y, ordenes);
            // Todas las paginas estan cerradas: se escribe antes de close().
            resultado = guardar(ctx, nombreArchivo(vehiculo), bytes(documento));
        } finally {
            documento.close();
        }
        return resultado;
    }

    /** Autochequeo: un PDF sin bytes es un fallo, no un archivo valido. */
    private static byte[] bytes(PdfDocument documento) throws IOException {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        documento.writeTo(buffer);
        byte[] pdf = buffer.toByteArray();
        if (pdf.length == 0) throw new IOException("PDF vacío");
        return pdf;
    }

    // Contenido ----------------------------------------------------------

    private static int dibujarCabecera(Context ctx, Canvas lienzo, Vehiculo vehiculo) {
        Paint fondo = new Paint(Paint.ANTI_ALIAS_FLAG);
        fondo.setColor(NARANJA);
        lienzo.drawRect(0, 0, ANCHO, 80, fondo);

        Paint texto = new Paint(Paint.ANTI_ALIAS_FLAG);
        texto.setColor(Color.WHITE);
        texto.setFakeBoldText(true);
        texto.setTextSize(18);
        lienzo.drawText(ctx.getString(R.string.ficha_titulo), MARGEN, 42, texto);

        texto.setFakeBoldText(false);
        texto.setTextSize(10);
        lienzo.drawText(vehiculo.marca + " " + vehiculo.modelo + " · " + vehiculo.placa
                + " · " + fechaHoy(), MARGEN, 62, texto);
        return 80;
    }

    private static int dibujarDatos(Context ctx, Canvas lienzo, Vehiculo vehiculo, int y) {
        Paint texto = new Paint(Paint.ANTI_ALIAS_FLAG);
        texto.setTextSize(12);
        texto.setColor(TEXTO);

        int fila = y + 16;
        fila = dato(ctx, lienzo, texto, R.string.ficha_marca,
                vehiculo.marca + " " + vehiculo.modelo, fila);
        fila = dato(ctx, lienzo, texto, R.string.ficha_anio, String.valueOf(vehiculo.anio), fila);
        fila = dato(ctx, lienzo, texto, R.string.ficha_placa, vehiculo.placa, fila);
        if (vehiculo.vin != null && !vehiculo.vin.trim().isEmpty()) {
            fila = dato(ctx, lienzo, texto, R.string.ficha_vin, vehiculo.vin.trim(), fila);
        }
        fila = dato(ctx, lienzo, texto, R.string.ficha_km,
                String.format(Locale.US, "%,d km", vehiculo.kilometraje), fila);
        String combustible = Combustible.etiqueta(vehiculo.combustible);
        if (combustible != null) {
            fila = dato(ctx, lienzo, texto, R.string.ficha_combustible, combustible, fila);
        }
        return fila + 10;
    }

    private static int dato(Context ctx, Canvas lienzo, Paint texto, int etiqueta, String valor,
                            int y) {
        Paint negrita = new Paint(texto);
        negrita.setFakeBoldText(true);
        negrita.setColor(TEXTO_SUAVE);
        lienzo.drawText(ctx.getString(etiqueta), MARGEN, y, negrita);
        lienzo.drawText(valor == null ? "—" : valor, MARGEN + 180, y, texto);
        return y + 20;
    }

    private static void dibujarHistorial(Context ctx, PdfDocument doc, PdfDocument.Page page,
                                         Paint paint, int y, List<Orden> ordenes) {
        int numeroPagina = 1;
        Canvas lienzo = page.getCanvas();
        Paint cabecera = new Paint(Paint.ANTI_ALIAS_FLAG);
        cabecera.setFakeBoldText(true);
        cabecera.setTextSize(12);
        cabecera.setColor(TEXTO);
        lienzo.drawText(ctx.getString(R.string.ficha_historial), MARGEN, y + 8, cabecera);

        Paint celda = new Paint(Paint.ANTI_ALIAS_FLAG);
        celda.setTextSize(10);
        celda.setColor(TEXTO);

        float filaY = filaCabecera(ctx, lienzo, paint, y + 22);
        if (ordenes == null || ordenes.isEmpty()) {
            lienzo.drawText(ctx.getString(R.string.ficha_sin_historial), MARGEN + 4, filaY + 16, celda);
            doc.finishPage(page);
            return;
        }

        int n = 0;
        for (Orden o : ordenes) {
            if (o == null) continue;
            // Salto de pagina: el historial sigue sin repetir la cabecera naranja.
            if (filaY + 18 > ALTO - MARGEN) {
                doc.finishPage(page);
                page = nuevaPagina(doc, ++numeroPagina);
                lienzo = page.getCanvas();
                filaY = filaCabecera(ctx, lienzo, paint, MARGEN + 10);
            }
            if (n % 2 == 1) {
                paint.setColor(FILA_PAR);
                lienzo.drawRect(MARGEN, filaY, ANCHO - MARGEN, filaY + 18, paint);
            }
            paint.setColor(BORDE);
            paint.setStrokeWidth(0.5f);
            lienzo.drawLine(MARGEN, filaY + 18, ANCHO - MARGEN, filaY + 18, paint);

            float base = filaY + 13;
            textoColumna(lienzo, celda, o.numero, 0, base);
            textoColumna(lienzo, celda, Fechas.formatearFecha(o.fecha), 1, base);
            textoColumna(lienzo, celda, o.estado, 2, base);
            textoColumna(lienzo, celda, o.trabajos, 3, base);
            textoColumna(lienzo, celda, String.format(Locale.US, "$%.2f", o.total), 4, base);
            filaY += 18;
            n++;
        }
        doc.finishPage(page);
    }

    private static float filaCabecera(Context ctx, Canvas lienzo, Paint paint, float y) {
        paint.setColor(FILA_PAR);
        lienzo.drawRect(MARGEN, y, ANCHO - MARGEN, y + 18, paint);
        Paint texto = new Paint(Paint.ANTI_ALIAS_FLAG);
        texto.setTextSize(10);
        texto.setFakeBoldText(true);
        texto.setColor(TEXTO);
        textoColumna(lienzo, texto, ctx.getString(R.string.ficha_numero), 0, y + 13);
        textoColumna(lienzo, texto, ctx.getString(R.string.ficha_fecha), 1, y + 13);
        textoColumna(lienzo, texto, ctx.getString(R.string.ficha_estado), 2, y + 13);
        textoColumna(lienzo, texto, ctx.getString(R.string.ficha_servicio), 3, y + 13);
        textoColumna(lienzo, texto, ctx.getString(R.string.ficha_total), 4, y + 13);
        return y + 18;
    }

    /** Escribe una celda recortada al ancho de su columna; el total va a la derecha. */
    private static void textoColumna(Canvas lienzo, Paint paint, String valor, int col, float base) {
        boolean total = col == COL_W.length - 1;
        String texto = recorta(paint, valor == null || valor.trim().isEmpty() ? "—" : valor.trim(),
                COL_W[col] - 6);
        float x = total ? COL_X[col] + COL_W[col] - paint.measureText(texto) : COL_X[col] + 3;
        lienzo.drawText(texto, x, base, paint);
    }

    private static String recorta(Paint paint, String texto, float ancho) {
        if (paint.measureText(texto) <= ancho) return texto;
        String corte = texto;
        while (corte.length() > 1 && paint.measureText(corte + "…") > ancho) {
            corte = corte.substring(0, corte.length() - 1);
        }
        return corte + "…";
    }

    private static PdfDocument.Page nuevaPagina(PdfDocument doc, int numero) {
        PdfDocument.PageInfo info = new PdfDocument.PageInfo.Builder(ANCHO, ALTO, numero).create();
        return doc.startPage(info);
    }

    // Guardado -----------------------------------------------------------

    private static Resultado guardar(Context ctx, String nombre, byte[] pdf)
            throws IOException {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContentValues valores = new ContentValues();
            valores.put(MediaStore.MediaColumns.DISPLAY_NAME, nombre);
            valores.put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf");
            valores.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);
            valores.put(MediaStore.MediaColumns.IS_PENDING, 1);
            Uri uri = ctx.getContentResolver()
                    .insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, valores);
            if (uri == null) {
                throw new IOException("MediaStore rechazó el archivo");
            }
            try (OutputStream salida = ctx.getContentResolver().openOutputStream(uri)) {
                if (salida == null) throw new IOException("Sin salida en MediaStore");
                salida.write(pdf);
            } catch (IOException e) {
                ctx.getContentResolver().delete(uri, null, null);
                throw e;
            }
            valores.clear();
            valores.put(MediaStore.MediaColumns.IS_PENDING, 0);
            ctx.getContentResolver().update(uri, valores, null, null);
            return new Resultado(uri, Environment.DIRECTORY_DOWNLOADS + "/" + nombre);
        }
        // shortcut: API<29 guarda en la carpeta privada de documentos (no en Descargas); pasar a SAF al subir minSdk.
        File carpeta = ctx.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS);
        if (carpeta == null) throw new IOException("Sin almacenamiento externo");
        File archivo = new File(carpeta, nombre);
        try (FileOutputStream salida = new FileOutputStream(archivo)) {
            salida.write(pdf);
        }
        Uri uri = FileProvider.getUriForFile(ctx, ctx.getPackageName() + ".fileprovider", archivo);
        return new Resultado(uri, archivo.getAbsolutePath());
    }

    private static String nombreArchivo(Vehiculo vehiculo) {
        String placa = vehiculo.placa == null
                ? "vehiculo" : vehiculo.placa.replaceAll("[^A-Za-z0-9]", "");
        String sello = new SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(new Date());
        return "Ficha_" + placa + "_" + sello + ".pdf";
    }

    private static String fechaHoy() {
        return new SimpleDateFormat("dd/MM/yyyy", Locale.US).format(new Date());
    }
}
