package com.dramos.pits360.ui.cliente;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.dramos.pits360.model.Servicio;
import com.dramos.pits360.model.Taller;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class DirectorioFiltroTest {

    @Test
    public void ciudades_devuelveValoresDistintosYOrdenados() {
        List<Taller> talleres = Arrays.asList(
                taller("t1", "Taller A", "Calle 1", "Santa Ana"),
                taller("t2", "Taller B", "Calle 2", "san salvador"),
                taller("t3", "Taller C", "Calle 3", "Santa Ana"),
                taller("t4", "Taller D", "Calle 4", null),
                taller("t5", "Taller E", "Calle 5", "  "));

        List<String> ciudades = DirectorioFiltro.ciudades(talleres);

        assertEquals(2, ciudades.size());
        assertTrue(ciudades.contains("Santa Ana"));
        assertTrue(ciudades.contains("san salvador"));
    }

    @Test
    public void categorias_devuelveValoresDistintosYOrdenados() {
        List<Servicio> servicios = Arrays.asList(
                servicio("s1", "t1", "Frenos"),
                servicio("s2", "t2", "Mecánica General"),
                servicio("s3", "t1", "Frenos"),
                servicio("s4", "t3", null),
                servicio("s5", "t3", ""));

        List<String> categorias = DirectorioFiltro.categorias(servicios);

        assertEquals(2, categorias.size());
        assertEquals("Frenos", categorias.get(0));
        assertEquals("Mecánica General", categorias.get(1));
    }

    @Test
    public void filtrar_combinaCiudadCategoriaYTexto() {
        List<Taller> talleres = Arrays.asList(
                taller("t1", "Taller A", "Calle 1", "Santa Ana"),
                taller("t2", "Taller B", "Calle 2", "San Salvador"),
                taller("t3", "Taller C", "Calle 3", "San Salvador"));
        List<Servicio> servicios = Arrays.asList(
                servicio("s1", "t1", "Frenos"),
                servicio("s2", "t2", "Frenos"),
                servicio("s3", "t3", "Pintura"));

        List<Taller> resultado = DirectorioFiltro.filtrar(
                talleres, servicios, "San Salvador", "Frenos", "");

        assertEquals(1, resultado.size());
        assertEquals("t2", resultado.get(0).id);

        List<Taller> porTexto = DirectorioFiltro.filtrar(
                talleres, servicios, null, null, "calle 3");
        assertEquals(1, porTexto.size());
        assertEquals("t3", porTexto.get(0).id);
    }

    @Test
    public void filtrar_sinCoincidenciasDevuelveListaVacia() {
        List<Taller> talleres = new ArrayList<>();
        talleres.add(taller("t1", "Taller A", "Calle 1", "Santa Ana"));
        List<Servicio> servicios = new ArrayList<>();
        servicios.add(servicio("s1", "t1", "Frenos"));

        List<Taller> resultado = DirectorioFiltro.filtrar(
                talleres, servicios, null, "Pintura", null);

        assertTrue(resultado.isEmpty());
    }

    private static Taller taller(String id, String nombre, String direccion, String ciudad) {
        Taller taller = new Taller(id, nombre, direccion, "2222-2222", 4.5);
        taller.ciudad = ciudad;
        return taller;
    }

    private static Servicio servicio(String id, String tallerId, String categoria) {
        Servicio servicio = new Servicio(id, "Servicio " + id, "desc", 10, 30);
        servicio.tallerId = tallerId;
        servicio.categoria = categoria;
        return servicio;
    }
}
