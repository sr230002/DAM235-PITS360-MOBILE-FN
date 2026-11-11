package com.dramos.pits360.ui.cliente;

import com.dramos.pits360.model.Servicio;
import com.dramos.pits360.model.Taller;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.TreeSet;

/**
 * Filtros del directorio sobre datos reales: ciudad del taller, categoria de
 * alguno de sus servicios y texto libre en nombre o direccion.
 * Sin Android: test JVM puro.
 */
final class DirectorioFiltro {

    private DirectorioFiltro() {}

    /** Valores distintos y no vacios, ordenados alfabeticamente. */
    static List<String> ciudades(List<Taller> talleres) {
        TreeSet<String> valores = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for (Taller t : talleres) {
            if (t.ciudad != null && !t.ciudad.trim().isEmpty()) {
                valores.add(t.ciudad.trim());
            }
        }
        return new ArrayList<>(valores);
    }

    static List<String> categorias(List<Servicio> servicios) {
        TreeSet<String> valores = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for (Servicio s : servicios) {
            if (s.categoria != null && !s.categoria.trim().isEmpty()) {
                valores.add(s.categoria.trim());
            }
        }
        return new ArrayList<>(valores);
    }

    /** ciudad/categoria en null = sin filtro. texto vacio = sin busqueda. */
    static List<Taller> filtrar(List<Taller> talleres, List<Servicio> servicios,
                                String ciudad, String categoria, String texto) {
        List<Taller> resultado = new ArrayList<>();
        String busqueda = texto == null ? "" : texto.trim().toLowerCase(Locale.ROOT);
        for (Taller taller : talleres) {
            if (ciudad != null && !ciudad.equalsIgnoreCase(taller.ciudad)) {
                continue;
            }
            if (categoria != null && !tieneCategoria(taller.id, categoria, servicios)) {
                continue;
            }
            if (!busqueda.isEmpty()
                    && !contiene(taller.nombre, busqueda)
                    && !contiene(taller.direccion, busqueda)) {
                continue;
            }
            resultado.add(taller);
        }
        return resultado;
    }

    private static boolean tieneCategoria(String tallerId, String categoria, List<Servicio> servicios) {
        for (Servicio servicio : servicios) {
            if (tallerId.equals(servicio.tallerId)
                    && servicio.categoria != null
                    && categoria.equalsIgnoreCase(servicio.categoria.trim())) {
                return true;
            }
        }
        return false;
    }

    private static boolean contiene(String valor, String busqueda) {
        return valor != null && valor.toLowerCase(Locale.ROOT).contains(busqueda);
    }
}
