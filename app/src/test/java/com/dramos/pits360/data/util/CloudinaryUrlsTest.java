package com.dramos.pits360.data.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

public class CloudinaryUrlsTest {

    private static final String BASE = "https://res.cloudinary.com/pits/image/upload/";
    private static final String ARCHIVO = "v1790123456/garaje/foto.png";

    @Test
    public void paraLista_insertaTransformacionAntesDeLaVersion() {
        assertEquals(BASE + "f_auto,q_auto,w_400,c_fill/" + ARCHIVO,
                CloudinaryUrls.paraLista(BASE + ARCHIVO));
    }

    @Test
    public void paraDetalle_reemplazaLaTransformacionExistente() {
        String conTransformacion = BASE + "f_auto,q_auto,w_1200,c_limit/" + ARCHIVO;
        assertEquals(BASE + "f_auto,q_auto,w_1080,c_limit/" + ARCHIVO,
                CloudinaryUrls.paraDetalle(conTransformacion));
    }

    @Test
    public void urlsSinCloudinarySeDevuelvenIgual() {
        String local = "file:///data/user/0/com.dramos.pits360/files/foto.jpg";
        assertEquals(local, CloudinaryUrls.paraLista(local));
        assertNull(CloudinaryUrls.paraDetalle(null));
    }
}
