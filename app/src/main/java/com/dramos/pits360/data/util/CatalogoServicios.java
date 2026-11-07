package com.dramos.pits360.data.util;

import androidx.annotation.Nullable;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Catalogo fijo de categorias de servicio: el combo del form no deja escribir
 * texto libre nuevo, igual que marcas/modelos de vehiculo.
 */
public final class CatalogoServicios {

    public static final List<String> CATEGORIAS = Collections.unmodifiableList(Arrays.asList(
            "Mantenimiento preventivo",
            "Frenos",
            "Diagnóstico",
            "Alineación y balanceo",
            "Suspensión",
            "Sistema eléctrico",
            "Transmisión",
            "Aire acondicionado",
            "Limpieza y detailing",
            "Otros"));

    private CatalogoServicios() {}

    /**
     * Valor canonico del catalogo si el texto coincide (sin mayusculas ni espacios
     * sobrantes). Si no coincide se devuelve el texto tal cual: una categoria vieja
     * guardada en el servidor no se borra al editar.
     */
    @Nullable
    public static String normalizar(@Nullable String valor) {
        if (valor == null) {
            return null;
        }
        String limpio = valor.trim();
        for (String categoria : CATEGORIAS) {
            if (categoria.equalsIgnoreCase(limpio)) {
                return categoria;
            }
        }
        return limpio;
    }
}
