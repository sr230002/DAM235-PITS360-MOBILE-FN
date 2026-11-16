package com.dramos.pits360.data.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.os.Looper;

import com.dramos.pits360.data.Callback;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.List;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, manifest = Config.NONE)
public class PeticionUnicaTest {

    @Test
    public void dosLlamadasIguales_enMismaClave_lanzanUnaSolaPeticion() {
        List<String> recibidos = new ArrayList<>();
        // Red diferida: el callback se responde despues, como un enqueue real.
        List<Callback<String>> pendientes = new ArrayList<>();
        PeticionUnica.Peticion<String> peticion = cb -> {
            pendientes.add(cb);
        };

        PeticionUnica.ejecutar("vehiculos", apuntar(recibidos), peticion);
        PeticionUnica.ejecutar("vehiculos", apuntar(recibidos), peticion);
        assertEquals(1, pendientes.size());

        pendientes.get(0).onSuccess("ok");
        idle();
        assertEquals(2, recibidos.size());

        // Al terminar se libera la clave: la siguiente vuelve a pedir.
        PeticionUnica.ejecutar("vehiculos", apuntar(recibidos), peticion);
        assertEquals(2, pendientes.size());
        pendientes.get(1).onSuccess("ok");
        idle();
        assertEquals(3, recibidos.size());
    }

    @Test
    public void timestamps_sinMarcaNoEsFrescoYTrasMarcarSi() {
        Context app = RuntimeEnvironment.getApplication();

        assertFalse(Timestamps.fresco(app, Timestamps.VEHICULOS));
        assertFalse(Timestamps.fresco(null, Timestamps.VEHICULOS));

        Timestamps.marcar(app, Timestamps.VEHICULOS);
        assertTrue(Timestamps.fresco(app, Timestamps.VEHICULOS));
        assertFalse(Timestamps.fresco(app, Timestamps.CITAS));
    }

    private static Callback<String> apuntar(List<String> recibidos) {
        return new Callback<String>() {
            @Override
            public void onSuccess(String result) {
                recibidos.add(result);
            }

            @Override
            public void onError(String message) {
                recibidos.add("error: " + message);
            }
        };
    }

    private static void idle() {
        Shadows.shadowOf(Looper.getMainLooper()).idle();
    }
}
