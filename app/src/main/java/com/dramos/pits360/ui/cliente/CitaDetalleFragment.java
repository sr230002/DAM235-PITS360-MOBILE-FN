package com.dramos.pits360.ui.cliente;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.dramos.pits360.R;
import com.dramos.pits360.data.Callback;
import com.dramos.pits360.data.CitaRepository;
import com.dramos.pits360.data.CitaRepositoryImpl;
import com.dramos.pits360.data.OrdenRepository;
import com.dramos.pits360.data.OrdenRepositoryImpl;
import com.dramos.pits360.data.ServicioRepository;
import com.dramos.pits360.data.ServicioRepositoryImpl;
import com.dramos.pits360.data.UsuarioPublicoRepository;
import com.dramos.pits360.data.UsuarioPublicoRepositoryImpl;
import com.dramos.pits360.databinding.FragmentCitaDetalleBinding;
import com.dramos.pits360.model.Cita;
import com.dramos.pits360.model.Orden;
import com.dramos.pits360.model.OrdenEvento;
import com.dramos.pits360.model.Servicio;
import com.dramos.pits360.model.Taller;
import com.dramos.pits360.model.User;
import com.dramos.pits360.model.Vehiculo;
import com.dramos.pits360.ui.common.Cargando;
import com.dramos.pits360.ui.common.EstadosCita;
import com.dramos.pits360.ui.common.Fechas;
import com.dramos.pits360.ui.widget.Timeline;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Detalle de una cita del cliente. Recibe solo {@code citaId}: la cita se busca en
 * Room primero y luego en la red, asi la pantalla sobrevive a muerte de proceso y
 * el estado puede refrescarse sin pasar objetos por args.
 */
public class CitaDetalleFragment extends Fragment {

    private FragmentCitaDetalleBinding binding;
    private CitaRepository citaRepository;
    private OrdenRepository ordenRepository;
    private ServicioRepository servicioRepository;
    private UsuarioPublicoRepository usuarios;

    private Cita cita;
    private Servicio servicio;
    private boolean ordenPedida;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentCitaDetalleBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        citaRepository = new CitaRepositoryImpl(requireContext().getApplicationContext());
        ordenRepository = new OrdenRepositoryImpl(requireContext().getApplicationContext());
        servicioRepository = new ServicioRepositoryImpl(requireContext().getApplicationContext());
        usuarios = UsuarioPublicoRepositoryImpl.getInstance(requireContext());

        binding.topAppBar.setNavigationOnClickListener(v ->
                Navigation.findNavController(v).popBackStack());
        binding.btnAgendar.setOnClickListener(this::agendar);

        String citaId = getArguments() != null ? getArguments().getString("citaId") : null;
        if (citaId == null) {
            mostrarVacio();
            return;
        }

        Cargando.tarjeta(binding.boxLoading);
        cargarCita(citaId);
    }

    /** Reprograma con el contexto de la cita; sin taller/servicio cae al directorio. */
    private void agendar(View v) {
        if (cita == null || cita.taller == null || cita.taller.id == null
                || cita.servicioId == null || cita.servicioId.isEmpty()) {
            Navigation.findNavController(v)
                    .navigate(R.id.action_citaDetalleFragment_to_directorioFragment);
            return;
        }
        Bundle args = new Bundle();
        args.putString("tallerId", cita.taller.id);
        args.putString("servicioId", cita.servicioId);
        if (cita.vehiculo != null && cita.vehiculo.id != null) {
            args.putString("vehiculoId", cita.vehiculo.id);
        }
        Navigation.findNavController(v)
                .navigate(R.id.action_citaDetalleFragment_to_reservaPaso1Fragment, args);
    }

    private void cargarCita(String citaId) {
        citaRepository.getCitasDeCache(new Callback<List<Cita>>() {
            @Override
            public void onSuccess(List<Cita> result) {
                Cita encontrada = porId(result, citaId);
                if (encontrada != null) pintar(encontrada);
            }

            @Override
            public void onError(String message) {
                // Sin cache: la red decide.
            }
        });
        citaRepository.getCitas(new Callback<List<Cita>>() {
            @Override
            public void onSuccess(List<Cita> result) {
                Cita encontrada = porId(result, citaId);
                if (encontrada != null) pintar(encontrada);
                else if (cita == null) mostrarVacio();
            }

            @Override
            public void onError(String message) {
                if (cita == null) mostrarVacio();
            }
        });
    }

    /** Duracion del servicio: la cita solo guarda el id y el nombre. */
    private void cargarServicio() {
        if (cita == null || cita.servicioId == null || servicio != null) return;
        String servicioId = cita.servicioId;
        servicioRepository.getServiciosDeCache(new Callback<List<Servicio>>() {
            @Override
            public void onSuccess(List<Servicio> result) {
                if (cita == null) return;
                for (Servicio s : result) {
                    if (servicioId.equals(s.id)) {
                        servicio = s;
                        pintarServicio();
                        return;
                    }
                }
            }

            @Override
            public void onError(String message) {
                // Sin cache: se pinta nombre y precio de la cita.
            }
        });
    }

    private void pintar(Cita c) {
        if (!isAdded() || binding == null) return;
        cita = c;
        Cargando.listo(binding.boxLoading);
        binding.boxEmpty.setVisibility(View.GONE);
        binding.boxContent.setVisibility(View.VISIBLE);

        pintarEstado(c);
        binding.tvCitaFecha.setText(getString(R.string.citas_fecha_hora_fmt,
                Fechas.formatearFecha(c.fecha), Fechas.formatearHora(c.hora)));
        pintarTaller(c.taller);
        pintarServicio();
        cargarServicio();
        pintarVehiculo(c.vehiculo);
        pintarTimeline(c);
        pintarOrden(c);
        // Otra cita solo tiene sentido cuando la actual ya no esta activa.
        boolean activa = "PROGRAMADA".equals(c.estado) || "CONFIRMADA".equals(c.estado);
        binding.btnAgendar.setVisibility(activa ? View.GONE : View.VISIBLE);
    }

    private void pintarEstado(Cita c) {
        String valor = c.estado != null ? c.estado : "";
        // Orden ya entregada: el pastillo acompania al estado real que muestra el texto.
        boolean ordenCerrada = "CONVERTIDA".equals(valor)
                && ("TERMINADA".equals(c.estadoOrden) || "PAGADA".equals(c.estadoOrden)
                || "FINALIZADA".equals(c.estadoOrden) || "ENTREGADA".equals(c.estadoOrden));
        int fondo;
        int texto;
        if (ordenCerrada) {
            fondo = R.color.status_success_bg;
            texto = R.color.status_success;
        } else {
            switch (valor) {
                case "CONFIRMADA":
                    fondo = R.color.status_success_bg;
                    texto = R.color.status_success;
                    break;
                case "CONVERTIDA":
                    fondo = R.color.action_subtle;
                    texto = R.color.text_action_strong;
                    break;
                case "CANCELADA":
                case "RECHAZADA":
                    fondo = R.color.status_danger_bg;
                    texto = R.color.status_danger;
                    break;
                default:
                    fondo = R.color.status_info_bg;
                    texto = R.color.status_info;
                    break;
            }
        }
        binding.tvCitaEstado.setText(EstadosCita.etiqueta(requireContext(), c));
        binding.tvCitaEstado.setBackgroundTintList(ContextCompat.getColorStateList(
                requireContext(), fondo));
        binding.tvCitaEstado.setTextColor(ContextCompat.getColor(requireContext(), texto));
    }

    private void pintarTaller(Taller taller) {
        if (taller == null) {
            binding.tvCitaTaller.setText("—");
            binding.tvCitaTallerDireccion.setText("");
            binding.btnLlamarTaller.setVisibility(View.GONE);
            binding.btnWazeTaller.setVisibility(View.GONE);
            return;
        }
        binding.tvCitaTaller.setText(taller.nombre != null ? taller.nombre : "—");
        binding.tvCitaTallerDireccion.setText(taller.direccion != null ? taller.direccion : "");

        boolean telefono = taller.telefono != null && !taller.telefono.trim().isEmpty();
        binding.btnLlamarTaller.setVisibility(telefono ? View.VISIBLE : View.GONE);
        binding.btnLlamarTaller.setOnClickListener(v -> {
            if (!telefono) return;
            startActivity(new Intent(Intent.ACTION_DIAL,
                    Uri.parse("tel:" + taller.telefono.replaceAll("[^\\d+]", ""))));
        });

        boolean coords = taller.latitud != 0 || taller.longitud != 0;
        binding.btnWazeTaller.setVisibility(coords ? View.VISIBLE : View.GONE);
        binding.btnWazeTaller.setOnClickListener(v -> abrirWaze(taller));
    }

    private void pintarServicio() {
        if (cita == null) return;
        String nombre = cita.servicio != null && !cita.servicio.trim().isEmpty()
                ? cita.servicio : "—";
        int duracion = servicio != null ? servicio.duracion : 0;
        double precio = servicio != null && servicio.precio > 0 ? servicio.precio : cita.precio;
        if (duracion > 0) {
            binding.tvCitaServicio.setText(getString(R.string.cita_servicio_fmt, nombre,
                    duracion, String.format(Locale.US, "$%.2f", precio)));
        } else {
            binding.tvCitaServicio.setText(getString(R.string.cita_servicio_sin_duracion_fmt,
                    nombre, String.format(Locale.US, "$%.2f", precio)));
        }
    }

    private void pintarVehiculo(Vehiculo vehiculo) {
        if (vehiculo == null) {
            binding.tvCitaVehiculo.setText("—");
            binding.tvCitaPlaca.setText("—");
            return;
        }
        String marca = vehiculo.marca != null ? vehiculo.marca : "";
        String modelo = vehiculo.modelo != null ? vehiculo.modelo : "";
        binding.tvCitaVehiculo.setText((marca + " " + modelo).trim());
        binding.tvCitaPlaca.setText(vehiculo.placa != null ? vehiculo.placa : "—");
    }

    /** Hitos reales del estado actual: sin eventos inventados. */
    private void pintarTimeline(Cita c) {
        String fecha = c.fecha != null && c.hora != null ? c.fecha + " " + c.hora : c.fecha;
        List<OrdenEvento> eventos = new ArrayList<>();
        eventos.add(evento(c.id, etiquetaEstado("PROGRAMADA"), fecha));
        if ("CONFIRMADA".equals(c.estado) || "CONVERTIDA".equals(c.estado)) {
            eventos.add(evento(c.id, etiquetaEstado("CONFIRMADA"), fecha));
        }
        if ("CONVERTIDA".equals(c.estado)) {
            eventos.add(evento(c.id, etiquetaEstado("CONVERTIDA"), fecha));
        }
        if ("CANCELADA".equals(c.estado) || "RECHAZADA".equals(c.estado)) {
            eventos.add(evento(c.id, etiquetaEstado(c.estado), fecha));
        }
        Timeline.render(binding.containerTimeline, eventos);
    }

    private void pintarOrden(Cita c) {
        boolean convertida = "CONVERTIDA".equals(c.estado);
        binding.cardOrdenCita.setVisibility(convertida ? View.VISIBLE : View.GONE);
        if (!convertida) return;
        binding.tvOtNumero.setText("—");
        binding.tvOtEstado.setText("");
        binding.tvOtTecnico.setText(R.string.admin_detalle_tecnico_sin_asignar);
        binding.tvOtTecnicoIni.setText("—");
        binding.btnVerOt.setVisibility(View.GONE);
        if (ordenPedida) return;
        ordenPedida = true;
        cargarOrden(c.id);
    }

    private void cargarOrden(String citaId) {
        ordenRepository.getOrdenesDeCache(new Callback<List<Orden>>() {
            @Override
            public void onSuccess(List<Orden> result) {
                Orden orden = porCita(result, citaId);
                if (orden != null) mostrarOrden(orden);
            }

            @Override
            public void onError(String message) {
                // Sin cache: la red decide.
            }
        });
        ordenRepository.getOrdenes(new Callback<List<Orden>>() {
            @Override
            public void onSuccess(List<Orden> result) {
                Orden orden = porCita(result, citaId);
                if (orden != null) mostrarOrden(orden);
            }

            @Override
            public void onError(String message) {
                // La card queda con el mensaje de sin orden.
            }
        });
    }

    private void mostrarOrden(Orden orden) {
        if (!isAdded() || binding == null) return;
        binding.tvOtNumero.setText(orden.numero != null && !orden.numero.isEmpty()
                ? orden.numero : "—");
        binding.tvOtEstado.setText(orden.estado != null ? orden.estado : "");
        pintarEstadoOrden(orden.estado);
        pintarTecnicoOrden(orden.tecnicoId);
        binding.btnVerOt.setVisibility(View.VISIBLE);
        binding.btnVerOt.setOnClickListener(v -> {
            Bundle args = new Bundle();
            args.putString("ordenId", orden.id);
            Navigation.findNavController(v)
                    .navigate(R.id.action_citaDetalleFragment_to_detalleOtClienteFragment, args);
        });
    }

    private void pintarEstadoOrden(String estado) {
        boolean entregada = "FINALIZADA".equals(estado) || "PAGADA".equals(estado)
                || "ENTREGADA".equals(estado);
        boolean cerrada = "CANCELADA".equals(estado);
        binding.tvOtEstado.setBackgroundTintList(ContextCompat.getColorStateList(
                requireContext(), cerrada ? R.color.status_danger_bg
                        : entregada ? R.color.status_success_bg : R.color.status_info_bg));
        binding.tvOtEstado.setTextColor(ContextCompat.getColor(requireContext(),
                cerrada ? R.color.status_danger
                        : entregada ? R.color.status_success : R.color.status_info));
    }

    private void pintarTecnicoOrden(String tecnicoId) {
        if (tecnicoId == null || tecnicoId.trim().isEmpty()) {
            binding.tvOtTecnico.setText(R.string.admin_detalle_tecnico_sin_asignar);
            binding.tvOtTecnicoIni.setText("—");
            return;
        }
        binding.tvOtTecnico.setText(tecnicoId);
        binding.tvOtTecnicoIni.setText(iniciales(tecnicoId));
        usuarios.getUsuario(tecnicoId, new Callback<User>() {
            @Override
            public void onSuccess(User user) {
                if (!isAdded() || binding == null || user == null || user.nombre == null) return;
                binding.tvOtTecnico.setText(user.nombre);
                binding.tvOtTecnicoIni.setText(iniciales(user.nombre));
            }

            @Override
            public void onError(String message) {
                // Se queda el id crudo: el dato existe aunque falte el perfil.
            }
        });
    }

    private void abrirWaze(Taller taller) {
        String coords = String.format(Locale.US, "%.6f,%.6f", taller.latitud, taller.longitud);
        try {
            startActivity(new Intent(Intent.ACTION_VIEW,
                    Uri.parse("waze://?ll=" + coords + "&navigate=yes")));
        } catch (ActivityNotFoundException e) {
            startActivity(new Intent(Intent.ACTION_VIEW,
                    Uri.parse("https://waze.com/ul?ll=" + coords + "&navigate=yes")));
        }
    }

    private void mostrarVacio() {
        if (!isAdded() || binding == null) return;
        Cargando.listo(binding.boxLoading);
        binding.boxContent.setVisibility(View.GONE);
        binding.boxEmpty.setVisibility(View.VISIBLE);
        TextView titulo = binding.boxEmpty.findViewById(R.id.tv_empty_title);
        if (titulo != null) titulo.setText(R.string.citas_empty);
    }

    private String etiquetaEstado(String estado) {
        return EstadosCita.etiquetaEstado(requireContext(), estado);
    }

    private static Cita porId(List<Cita> citas, String citaId) {
        if (citas == null) return null;
        for (Cita c : citas) {
            if (citaId.equals(c.id)) return c;
        }
        return null;
    }

    private static Orden porCita(List<Orden> ordenes, String citaId) {
        if (ordenes == null) return null;
        for (Orden o : ordenes) {
            if (citaId.equals(o.citaId)) return o;
        }
        return null;
    }

    private static OrdenEvento evento(String citaId, String estado, String fecha) {
        return new OrdenEvento(citaId, citaId, estado, null, null, fecha);
    }

    private static String iniciales(String valor) {
        if (valor == null || valor.trim().isEmpty()) return "—";
        String[] partes = valor.trim().split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < partes.length && i < 2; i++) {
            if (!partes[i].isEmpty()) {
                sb.append(Character.toUpperCase(partes[i].charAt(0)));
            }
        }
        return sb.length() > 0 ? sb.toString() : "—";
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
        ordenPedida = false;
    }
}
