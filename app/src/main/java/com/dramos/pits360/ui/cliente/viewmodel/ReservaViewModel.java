package com.dramos.pits360.ui.cliente.viewmodel;

import android.app.Application;
import androidx.lifecycle.AndroidViewModel;

import com.dramos.pits360.data.Callback;
import com.dramos.pits360.data.CitaRepository;
import com.dramos.pits360.data.CitaRepositoryImpl;
import com.dramos.pits360.data.DisponibilidadRepository;
import com.dramos.pits360.data.DisponibilidadRepositoryImpl;
import com.dramos.pits360.data.ServicioRepository;
import com.dramos.pits360.data.ServicioRepositoryImpl;
import com.dramos.pits360.data.TallerRepository;
import com.dramos.pits360.data.TallerRepositoryImpl;
import com.dramos.pits360.data.VehiculoRepository;
import com.dramos.pits360.data.VehiculoRepositoryImpl;
import com.dramos.pits360.model.Cita;
import com.dramos.pits360.model.Servicio;
import com.dramos.pits360.model.Slot;
import com.dramos.pits360.model.Taller;
import com.dramos.pits360.model.Vehiculo;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class ReservaViewModel extends AndroidViewModel {

    /** Meses tal cual los escribe el blueprint. */
    private static final String[] MESES = {"Enero", "Febrero", "Marzo", "Abril", "Mayo",
            "Junio", "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre"};
    /** Cabecera de dias del calendario: "L M M J V S D", domingo primero. */
    private static final String[] DIAS_CABECERA = {"L", "M", "M", "J", "V", "S", "D"};
    private static final String[] DIAS_CORTOS = {"Dom", "Lun", "Mar", "Mié", "Jue", "Vie", "Sáb"};
    private static final String[] DIAS_LARGOS =
            {"Domingo", "Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado"};

    private final VehiculoRepository vehiculoRepository;
    private final ServicioRepository servicioRepository;
    private final TallerRepository tallerRepository;
    private final DisponibilidadRepository disponibilidadRepository;
    private final CitaRepository citaRepository;

    private String tallerId;
    private String servicioId;
    private Vehiculo selectedVehiculo;
    private Servicio selectedServicio;
    private Taller selectedTaller;
    private final List<Servicio> serviciosTaller = new ArrayList<>();

    /**
     * Fuente UNICA de la fecha de la reserva. Antes el paso 2 la escribia como texto
     * suelto ("Lun 1 Sep") mientras el grid usaba Calendar.getInstance(), y por eso el
     * calendario decia "Octubre 2026" y el resumen "Lun 1 Sep". Ahora se guardan los
     * campos del Calendar que se pinto y todo se formatea desde ahi.
     */
    private int[] selectedFecha = null; // {dia, mes0, anio, dayOfWeek}
    private String selectedHora;

    public ReservaViewModel(Application application) {
        super(application);
        this.vehiculoRepository = new VehiculoRepositoryImpl(application);
        this.servicioRepository = new ServicioRepositoryImpl(application);
        this.tallerRepository = new TallerRepositoryImpl(application);
        this.disponibilidadRepository = new DisponibilidadRepositoryImpl(application);
        this.citaRepository = new CitaRepositoryImpl(application);
    }

    /** Args de navegacion: se conservan durante los tres pasos. */
    public void setDestino(String tallerId, String servicioId) {
        // Otro taller invalida el servicio y la hora del paso 1 anterior.
        if (tallerId != null && !tallerId.isEmpty() && !tallerId.equals(this.tallerId)) {
            this.selectedServicio = null;
            this.servicioId = null;
            this.selectedHora = null;
        }
        if (tallerId != null && !tallerId.isEmpty()) this.tallerId = tallerId;
        if (servicioId != null && !servicioId.isEmpty() && !servicioId.equals(this.servicioId)) {
            this.servicioId = servicioId;
            this.selectedServicio = null;
            this.selectedHora = null;
        }
        if (this.tallerId != null
                && (selectedTaller == null || !this.tallerId.equals(selectedTaller.id))) {
            cargarTaller(this.tallerId, null);
        }
    }

    public String getTallerId() { return tallerId; }
    public String getServicioId() { return servicioId; }

    private void cargarTaller(String id, Callback<Taller> callback) {
        tallerRepository.getTalleres(new Callback<List<Taller>>() {
            @Override
            public void onSuccess(List<Taller> result) {
                // Otra reserva pudo cambiar de taller mientras llegaba la respuesta.
                if (!id.equals(tallerId)) return;
                for (Taller t : result) {
                    if (id.equals(t.id)) {
                        selectedTaller = t;
                        if (callback != null) callback.onSuccess(t);
                        return;
                    }
                }
                if (callback != null) callback.onError("Taller no encontrado: " + id);
            }

            @Override
            public void onError(String message) {
                if (callback != null) callback.onError(message);
            }
        });
    }

    /** Datos del taller de la reserva (la UI muestra su nombre, no el id). */
    public void loadTaller(Callback<Taller> callback) {
        if (tallerId == null) {
            callback.onError("Sin taller");
            return;
        }
        if (selectedTaller != null && tallerId.equals(selectedTaller.id)) {
            callback.onSuccess(selectedTaller);
            return;
        }
        cargarTaller(tallerId, callback);
    }

    public void loadVehiculos(Callback<List<Vehiculo>> callback) {
        vehiculoRepository.getVehiculos(callback);
    }

    /** Talleres activos para el selector del paso 1. */
    public void loadTalleres(Callback<List<Taller>> callback) {
        tallerRepository.getTalleres(new Callback<List<Taller>>() {
            @Override
            public void onSuccess(List<Taller> result) {
                List<Taller> activos = new ArrayList<>();
                if (result != null) {
                    for (Taller t : result) {
                        if (t.activo) activos.add(t);
                    }
                }
                callback.onSuccess(activos);
            }

            @Override
            public void onError(String message) {
                callback.onError(message);
            }
        });
    }

    public void setVehiculoId(String id) {
        if (id == null || id.isEmpty()) return;
        if (selectedVehiculo != null && id.equals(selectedVehiculo.id)) return;
        vehiculoRepository.getVehiculo(id, new Callback<Vehiculo>() {
            @Override
            public void onSuccess(Vehiculo result) { selectedVehiculo = result; }

            @Override
            public void onError(String message) { }
        });
    }

    public void loadServiciosDelTaller(Callback<List<Servicio>> callback) {
        if (tallerId == null) {
            callback.onSuccess(new ArrayList<>());
            return;
        }
        servicioRepository.serviciosPorTaller(tallerId, new Callback<List<Servicio>>() {
            @Override
            public void onSuccess(List<Servicio> result) {
                serviciosTaller.clear();
                if (result != null) serviciosTaller.addAll(result);
                resolverServicio();
                callback.onSuccess(new ArrayList<>(serviciosTaller));
            }

            @Override
            public void onError(String message) {
                callback.onError(message);
            }
        });
    }

    /** Restaura el servicio elegido tras recrear el ViewModel (muerte de proceso). */
    public void asegurarServicio() {
        if (selectedServicio != null) return;
        if (!serviciosTaller.isEmpty()) {
            resolverServicio();
            return;
        }
        loadServiciosDelTaller(new Callback<List<Servicio>>() {
            @Override
            public void onSuccess(List<Servicio> result) { }
            @Override
            public void onError(String message) { }
        });
    }

    private void resolverServicio() {
        if (selectedServicio != null || servicioId == null) return;
        for (Servicio s : serviciosTaller) {
            if (servicioId.equals(s.id)) {
                selectedServicio = s;
                return;
            }
        }
    }

    public void loadDisponibilidad(Callback<List<Slot>> callback) {
        String fecha = getSelectedFechaIso();
        if (tallerId == null || fecha == null) {
            callback.onError("Selecciona una fecha");
            return;
        }
        disponibilidadRepository.disponibilidad(tallerId, fecha, servicioId, callback);
    }

    public void confirmar(Callback<Cita> callback) {
        if (selectedVehiculo == null || tallerId == null || servicioId == null
                || getSelectedFechaIso() == null || selectedHora == null) {
            callback.onError("Faltan datos de la reserva");
            return;
        }
        Cita cita = new Cita();
        cita.fecha = getSelectedFechaIso();
        cita.hora = getSelectedHoraIso();
        cita.servicioId = servicioId;
        cita.vehiculo = selectedVehiculo;
        // El id manda: el nombre solo se usa si corresponde a la reserva actual.
        cita.taller = new Taller();
        cita.taller.id = tallerId;
        if (selectedTaller != null && tallerId.equals(selectedTaller.id)) {
            cita.taller = selectedTaller;
        }
        citaRepository.crear(cita, callback);
    }

    public Vehiculo getSelectedVehiculo() { return selectedVehiculo; }
    public void setSelectedVehiculo(Vehiculo v) { this.selectedVehiculo = v; }

    public Taller getSelectedTaller() { return selectedTaller; }
    public Servicio getSelectedServicio() { return selectedServicio; }

    public void setSelectedServicio(Servicio servicio) {
        if (servicio == null) return;
        selectedServicio = servicio;
        servicioId = servicio.id;
        selectedHora = null;
    }

    public static String nombreMes(int mes0) { return MESES[mes0]; }

    public static String[] diasCabecera() { return DIAS_CABECERA.clone(); }

    public void setSelectedFecha(Calendar cal) {
        selectedFecha = new int[]{cal.get(Calendar.DAY_OF_MONTH), cal.get(Calendar.MONTH),
                cal.get(Calendar.YEAR), cal.get(Calendar.DAY_OF_WEEK)};
    }

    public void setSelectedFechaIso(String iso) {
        if (iso == null || iso.isEmpty()) return;
        try {
            Date date = new SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(iso);
            if (date == null) return;
            Calendar cal = Calendar.getInstance();
            cal.setTime(date);
            setSelectedFecha(cal);
        } catch (Exception ignored) {
        }
    }

    public boolean hasSelectedFecha() { return selectedFecha != null; }

    public Calendar getSelectedFecha() {
        if (selectedFecha == null) return null;
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.YEAR, selectedFecha[2]);
        cal.set(Calendar.MONTH, selectedFecha[1]);
        cal.set(Calendar.DAY_OF_MONTH, selectedFecha[0]);
        return cal;
    }

    /** Pill del pie del calendario: "Viernes 18 de Octubre". */
    public String getSelectedFechaLarga() {
        if (selectedFecha == null) return "";
        return DIAS_LARGOS[selectedFecha[3] - 1] + " " + selectedFecha[0]
                + " de " + MESES[selectedFecha[1]];
    }

    /** Resumen del paso 3: "Vie 18 Oct" (mismo dato, forma corta). */
    public String getSelectedFechaCorta() {
        if (selectedFecha == null) return "";
        return DIAS_CORTOS[selectedFecha[3] - 1] + " " + selectedFecha[0] + " " + MESES[selectedFecha[1]].substring(0, 3);
    }

    public String getSelectedHora() { return selectedHora; }
    public void setSelectedHora(String hora) { this.selectedHora = hora; }

    /** Fecha en formato ISO yyyy-MM-dd para el backend (ADR-9). */
    public String getSelectedFechaIso() {
        if (selectedFecha == null) return null;
        return String.format(java.util.Locale.US, "%04d-%02d-%02d",
                selectedFecha[2], selectedFecha[1] + 1, selectedFecha[0]);
    }

    /** Hora en formato HH:mm (24h) para el backend (ADR-9). */
    public String getSelectedHoraIso() {
        return selectedHora;
    }

    /** La API entrega HH:mm; la UI del blueprint usa 12h. */
    public static String horaVisible(String hora) {
        if (hora == null) return "";
        try {
            Date date = new SimpleDateFormat("HH:mm", Locale.US).parse(hora);
            if (date == null) return hora;
            return new SimpleDateFormat("hh:mm a", Locale.US).format(date);
        } catch (Exception e) {
            return hora;
        }
    }

    public double getTotal() {
        return selectedServicio != null ? selectedServicio.precio : 0;
    }

    /** Nueva reserva: no reutiliza vehiculo/fecha/hora de la anterior. */
    public void reset() {
        tallerId = null;
        selectedTaller = null;
        selectedVehiculo = null;
        selectedServicio = null;
        selectedHora = null;
        selectedFecha = null;
        servicioId = null;
        serviciosTaller.clear();
    }
}
