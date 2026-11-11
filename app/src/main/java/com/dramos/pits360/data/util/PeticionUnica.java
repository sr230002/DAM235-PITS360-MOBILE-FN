package com.dramos.pits360.data.util;

import android.os.Handler;
import android.os.Looper;

import com.dramos.pits360.data.Callback;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Una sola peticion por clave en vuelo. Si dos pantallas piden lo mismo a la vez,
 * la segunda espera y recibe la misma respuesta; la red se toca una sola vez.
 * Todos los callbacks llegan en el hilo principal.
 */
public final class PeticionUnica {

    /** Lo que dispara la peticion: la llamada de red con su callback. */
    public interface Peticion<T> {
        void lanzar(Callback<T> callback);
    }

    private static final Map<String, List<Callback<?>>> enVuelo = new HashMap<>();

    private PeticionUnica() {}

    public static <T> void ejecutar(String clave, Callback<T> callback, Peticion<T> peticion) {
        synchronized (enVuelo) {
            List<Callback<?>> espera = enVuelo.get(clave);
            if (espera != null) {
                espera.add(callback);
                return;
            }
            espera = new ArrayList<>();
            espera.add(callback);
            enVuelo.put(clave, espera);
        }
        Callback<T> respuesta = new Callback<T>() {
            @Override
            public void onSuccess(T result) {
                responder(clave, result, null);
            }

            @Override
            public void onError(String message) {
                responder(clave, null, message != null ? message : "");
            }
        };
        try {
            peticion.lanzar(respuesta);
        } catch (Exception e) {
            // Sin lanzar nunca responderia: se libera la clave y se avisa a todos.
            responder(clave, null, e.getMessage() != null ? e.getMessage() : "Error de red");
        }
    }

    private static <T> void responder(String clave, T resultado, String error) {
        List<Callback<?>> espera;
        synchronized (enVuelo) {
            espera = enVuelo.remove(clave);
        }
        if (espera == null) {
            return;
        }
        new Handler(Looper.getMainLooper()).post(() -> {
            for (Callback<?> c : espera) {
                @SuppressWarnings("unchecked")
                Callback<T> callback = (Callback<T>) c;
                if (error == null) {
                    callback.onSuccess(resultado);
                } else {
                    callback.onError(error);
                }
            }
        });
    }
}
