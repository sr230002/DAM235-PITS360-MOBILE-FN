package com.dramos.pits360.data.util;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

/**
 * Catalogo offline de marcas y modelos populares en El Salvador. Se extiende
 * agregando una linea: {@code marca("Marca", "Modelo1", "Modelo2")}.
 */
public final class CatalogoVehiculos {

    private static final Map<String, List<String>> MARCAS = new LinkedHashMap<>();

    static {
        marca("Toyota", "Corolla", "Yaris", "Hilux", "RAV4", "Prado", "Hiace", "Prius", "Avanza");
        marca("Nissan", "Sentra", "Versa", "Kicks", "X-Trail", "Frontier", "March", "Note");
        marca("Honda", "Civic", "CR-V", "City", "Accord", "HR-V", "Fit");
        marca("Mitsubishi", "Lancer", "Montero Sport", "Outlander", "L200", "Mirage");
        marca("Hyundai", "Accent", "Tucson", "Elantra", "Santa Fe", "Creta", "i10", "Venue");
        marca("Kia", "Rio", "Sportage", "Sorento", "Picanto", "Forte", "Seltos");
        marca("Suzuki", "Swift", "Vitara", "Jimny", "Ertiga", "Dzire");
        marca("Mazda", "Mazda2", "Mazda3", "CX-5", "CX-30", "BT-50");
        marca("Ford", "Ranger", "F-150", "Escape", "Explorer", "EcoSport");
        marca("Chevrolet", "Spark", "Aveo", "Cruze", "Captiva", "Silverado", "Tracker", "Onix");
        marca("Isuzu", "D-Max", "Rodeo");
        marca("Volkswagen", "Golf", "Jetta", "Tiguan", "Amarok", "Polo");
        marca("Jeep", "Wrangler", "Grand Cherokee", "Compass");
        marca("Renault", "Duster", "Logan", "Kwid");
        marca("Peugeot", "208", "2008", "3008");
        marca("BMW", "Serie 3", "Serie 5", "X1", "X3");
        marca("Mercedes-Benz", "Clase C", "Clase E", "GLC");
        marca("Audi", "A3", "A4", "Q3", "Q5");
        marca("Dodge", "Durango", "Journey", "Ram 1500");
        marca("Fiat", "Uno", "Mobi");
    }

    private CatalogoVehiculos() {}

    private static void marca(String nombre, String... modelos) {
        List<String> lista = new ArrayList<>();
        for (String modelo : modelos) {
            lista.add(modelo);
        }
        MARCAS.put(nombre, lista);
    }

    public static List<String> marcas() {
        return new ArrayList<>(MARCAS.keySet());
    }

    /** Modelos de la marca (sin distinguir mayusculas); lista plana si no esta en el catalogo. */
    public static List<String> modelos(String marca) {
        if (marca != null) {
            for (Map.Entry<String, List<String>> e : MARCAS.entrySet()) {
                if (e.getKey().equalsIgnoreCase(marca.trim())) {
                    return e.getValue();
                }
            }
        }
        return todosLosModelos();
    }

    private static List<String> todosLosModelos() {
        LinkedHashSet<String> todos = new LinkedHashSet<>();
        for (List<String> modelos : MARCAS.values()) {
            todos.addAll(modelos);
        }
        return new ArrayList<>(todos);
    }
}
