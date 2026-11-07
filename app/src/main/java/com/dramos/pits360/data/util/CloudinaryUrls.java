package com.dramos.pits360.data.util;

/**
 * Deriva la variante de entrega de una URL de Cloudinary. La misma imagen viaja
 * liviana a la lista y nitida al detalle, sin migrar las URLs ya guardadas.
 */
public final class CloudinaryUrls {

    public static final String LISTA = "f_auto,q_auto,w_400,c_fill";
    public static final String DETALLE = "f_auto,q_auto,w_1080,c_limit";

    private static final String MARCA = "/upload/";

    private CloudinaryUrls() {}

    public static String paraLista(String url) {
        return con(url, LISTA);
    }

    public static String paraDetalle(String url) {
        return con(url, DETALLE);
    }

    /**
     * Inserta (o reemplaza) la transformacion tras /upload/. Idempotente y null-safe.
     * Sin /upload/ (URL local o de otro host) devuelve la URL tal cual.
     */
    static String con(String url, String transformacion) {
        if (url == null || url.isEmpty()) {
            return url;
        }
        int marca = url.indexOf(MARCA);
        if (marca < 0) {
            return url;
        }
        int inicio = marca + MARCA.length();
        int fin = url.indexOf('/', inicio);
        if (fin < 0) {
            return url;
        }
        String segmento = url.substring(inicio, fin);
        // Un segmento de transformacion siempre lleva comas (f_auto,q_auto,...);
        // si no, es la version (v1790...) o una carpeta y se conserva entero.
        boolean esTransformacion = segmento.indexOf(',') >= 0
                && segmento.matches("[a-z0-9_.,-]+");
        String resto = esTransformacion ? url.substring(fin) : "/" + url.substring(inicio);
        return url.substring(0, inicio) + transformacion + resto;
    }
}
