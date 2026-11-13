package com.dramos.pits360.ui.cliente;

import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.dramos.pits360.R;
import com.dramos.pits360.data.Callback;
import com.dramos.pits360.data.CatalogoPrecarga;
import com.dramos.pits360.data.CitaRepository;
import com.dramos.pits360.data.CitaRepositoryImpl;
import com.dramos.pits360.data.OrdenRepository;
import com.dramos.pits360.data.OrdenRepositoryImpl;
import com.dramos.pits360.databinding.FragmentMisCitasBinding;
import com.dramos.pits360.databinding.SheetFiltroEstadoBinding;
import com.dramos.pits360.model.Cita;
import com.dramos.pits360.model.Orden;
import com.dramos.pits360.ui.Pits360Ui;
import com.dramos.pits360.ui.cliente.adapter.CitaAdapter;
import com.dramos.pits360.ui.cliente.adapter.OrdenAdapter;
import com.dramos.pits360.ui.common.Cargando;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.tabs.TabLayout;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

/** Citas y ordenes del cliente: tabs, filtro de placa y chips de estado. */
public class MisCitasFragment extends Fragment {

    private static final String ARG_TAB = "tab";
    private static final String KEY_FILTRO_PLACA = "filtro_placa";
    private static final String KEY_ORDENES = "ordenes";
    private static final String KEY_PLACA = "placa";

    private static final int TAB_CITAS = 0;
    private static final int TAB_ORDENES = 1;

    /** Etiqueta de cada chip de estado; el indice 0 es "Todas". */
    private static final int[] ETIQUETAS_CITA = {
            R.string.citas_filtro_sheet_all, R.string.home_cita_estado_programada,
            R.string.home_cita_estado_confirmada, R.string.citas_estado_convertida,
            R.string.citas_estado_cancelada, R.string.cita_estado_finalizada};
    private static final int[] ETIQUETAS_ORDEN = {
            R.string.citas_filtro_sheet_all, R.string.orden_estado_en_proceso,
            R.string.citas_filtro_repuestos, R.string.citas_filtro_lista,
            R.string.citas_filtro_entregada};

    /** Fecha DESC y, a igual fecha, hora DESC. No depende del orden de Room ni de la API. */
    private static final Comparator<Cita> ORDEN = (a, b) -> {
        int cmp = valor(b.fecha).compareTo(valor(a.fecha));
        return cmp != 0 ? cmp : valor(b.hora).compareTo(valor(a.hora));
    };

    /** Ordenes: fecha DESC y, a igual fecha, numero DESC (fecha ya es yyyy-MM-dd). */
    private static final Comparator<Orden> ORDEN_OT = (a, b) -> {
        int cmp = valor(b.fecha).compareTo(valor(a.fecha));
        return cmp != 0 ? cmp : valor(b.numero).compareTo(valor(a.numero));
    };

    private FragmentMisCitasBinding binding;
    private CitaRepository citaRepository;
    private OrdenRepository ordenRepository;
    private CitaAdapter adapter;
    private OrdenAdapter ordenAdapter;

    private final List<Cita> citas = new ArrayList<>();
    private final List<Orden> ordenes = new ArrayList<>();
    private boolean citasCargadas;
    private boolean citasCargando;
    private boolean ordenesCargadas;
    private boolean ordenesCargando;
    /** Indice del chip de estado de Citas; 0 = Todas. */
    private int filtroCitas;
    /** Indice del chip de estado de Ordenes; 0 = Todas. */
    private int filtroOrdenes;
    /** Placa filtrada de cada tab; null = todas. */
    private String placaCitas;
    private String placaOrdenes;
    /** Tab visible: false = citas, true = ordenes. */
    private boolean verOrdenes;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Sobrevive a la recreacion de la vista: el filtro se aplica desde memoria.
        getChildFragmentManager().setFragmentResultListener(KEY_FILTRO_PLACA, this,
                (requestKey, result) -> aplicarPlaca(result.getBoolean(KEY_ORDENES),
                        result.getString(KEY_PLACA)));
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentMisCitasBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        Pits360Ui.onBellClicked(binding.topAppBar, binding.getRoot());
        Pits360Ui.setupTopBar(binding.topAppBar, binding.getRoot());
        citaRepository = new CitaRepositoryImpl(requireContext().getApplicationContext());
        ordenRepository = new OrdenRepositoryImpl(requireContext().getApplicationContext());

        adapter = new CitaAdapter();
        adapter.setOnCitaClickListener(cita -> {
            Bundle args = new Bundle();
            args.putString("citaId", cita.id);
            Navigation.findNavController(requireView())
                    .navigate(R.id.action_misCitasFragment_to_citaDetalleFragment, args);
        });
        adapter.setOnVerOrdenListener(cita -> binding.tabs.selectTab(binding.tabs.getTabAt(TAB_ORDENES)));
        binding.recyclerCitas.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.recyclerCitas.setAdapter(adapter);
        binding.btnAgendar.setOnClickListener(v ->
                Navigation.findNavController(v)
                        .navigate(R.id.action_misCitasFragment_to_directorioFragment));

        ordenAdapter = new OrdenAdapter();
        ordenAdapter.setOnOrdenClickListener(orden -> {
            Bundle args = new Bundle();
            args.putString("ordenId", orden.id);
            Navigation.findNavController(requireView())
                    .navigate(R.id.action_misCitasFragment_to_detalleOtClienteFragment, args);
        });
        binding.recyclerOrdenes.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.recyclerOrdenes.setAdapter(ordenAdapter);

        binding.tabs.addTab(binding.tabs.newTab());
        binding.tabs.addTab(binding.tabs.newTab());
        binding.tabs.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                mostrarSegmento(tab.getPosition() == TAB_ORDENES);
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {
            }

            @Override
            public void onTabReselected(TabLayout.Tab tab) {
            }
        });
        binding.placaSelector.setOnClickListener(v -> abrirFiltroPlaca());

        Bundle args = getArguments();
        boolean inicioOrdenes = args != null && "ordenes".equals(args.getString(ARG_TAB));
        // select() dispara onTabSelected; el filtro solo se resetea si la tab cambia.
        binding.tabs.selectTab(binding.tabs.getTabAt(inicioOrdenes ? TAB_ORDENES : TAB_CITAS));
        mostrarSegmento(inicioOrdenes);
        // Vista recreada (back del detalle): el adapter nuevo se pinta con la lista ya cargada.
        actualizarTabs();
        if (!citas.isEmpty() || citasCargadas) pintarCitas();
        if (!ordenes.isEmpty() || ordenesCargadas) pintarOrdenes();
    }

    /** Etiquetas de estado del tab visible. */
    private int[] etiquetas() {
        return verOrdenes ? ETIQUETAS_ORDEN : ETIQUETAS_CITA;
    }

    private int filtro() {
        return verOrdenes ? filtroOrdenes : filtroCitas;
    }

    /** Contadores del tab: total de cada lista, sin filtros. */
    private void actualizarTabs() {
        if (binding == null) return;
        tabTexto(TAB_CITAS, R.string.citas_tab_citas, citas.size());
        tabTexto(TAB_ORDENES, R.string.citas_tab_ordenes, ordenes.size());
    }

    private void tabTexto(int posicion, int etiqueta, int total) {
        TabLayout.Tab tab = binding.tabs.getTabAt(posicion);
        if (tab != null) {
            tab.setText(getString(R.string.citas_tab_fmt, getString(etiqueta), total));
        }
    }

    /** Abre la hoja con las placas del tab visible y la elegida marcada. */
    private void abrirFiltroPlaca() {
        Set<String> placas = new LinkedHashSet<>();
        if (verOrdenes) {
            for (Orden orden : ordenes) {
                String placa = orden.vehiculo != null ? orden.vehiculo.placa : null;
                if (placa != null && !placa.trim().isEmpty()) placas.add(placa);
            }
        } else {
            for (Cita cita : citas) {
                String placa = cita.vehiculo != null ? cita.vehiculo.placa : null;
                if (placa != null && !placa.trim().isEmpty()) placas.add(placa);
            }
        }
        String actual = verOrdenes ? placaOrdenes : placaCitas;
        String[] textos = new String[placas.size() + 1];
        textos[0] = getString(R.string.citas_placa_todas);
        int i = 1;
        int marcada = 0;
        for (String placa : placas) {
            textos[i] = placa;
            if (Objects.equals(placa, actual)) marcada = i;
            i++;
        }
        FiltroPlacaSheet.newInstance(verOrdenes, textos, marcada)
                .show(getChildFragmentManager(), "filtro_placa");
    }

    /** Filtra por placa en memoria: nunca dispara una request nueva. */
    private void aplicarPlaca(boolean esOrdenes, String placa) {
        if (esOrdenes) {
            placaOrdenes = placa;
        } else {
            placaCitas = placa;
        }
        if (!isAdded() || binding == null) return;
        if (esOrdenes == verOrdenes) actualizarChips();
        if (esOrdenes) {
            if (!ordenes.isEmpty() || ordenesCargadas) pintarOrdenes();
        } else if (!citas.isEmpty() || citasCargadas) {
            pintarCitas();
        }
    }

    /** Selector de placa con su valor y chips del estado elegido en el tab visible. */
    private void actualizarChips() {
        if (binding == null) return;
        String placa = verOrdenes ? placaOrdenes : placaCitas;
        binding.tvPlacaSelector.setText(placa != null && !placa.isEmpty()
                ? placa : getString(R.string.citas_filtro_placa) + " \u25BE");

        LinearLayout fila = binding.chipsEstado;
        fila.removeAllViews();
        int[] etiquetas = etiquetas();
        int actual = filtro();
        for (int i = 0; i < etiquetas.length; i++) {
            TextView chip = new TextView(requireContext());
            chip.setText(etiquetas[i]);
            chip.setTextSize(12);
            chip.setTextColor(ContextCompat.getColorStateList(requireContext(), R.color.text_chip_filtro));
            chip.setBackgroundResource(R.drawable.bg_chip_filtro);
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(dp(10), 0, dp(10), 0);
            chip.setSelected(i == actual);
            chip.setFocusable(true);
            int indice = i;
            chip.setOnClickListener(v -> aplicarEstado(indice));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, dp(30));
            lp.setMarginStart(dp(i == 0 ? 12 : 6));
            fila.addView(chip, lp);
        }
    }

    /** El chip se aplica al instante y repinta desde memoria. */
    private void aplicarEstado(int indice) {
        if (verOrdenes) {
            filtroOrdenes = indice;
        } else {
            filtroCitas = indice;
        }
        actualizarChips();
        if (verOrdenes) {
            if (!ordenes.isEmpty() || ordenesCargadas) pintarOrdenes();
        } else if (!citas.isEmpty() || citasCargadas) {
            pintarCitas();
        }
    }

    private int dp(int valor) {
        return Math.round(valor * getResources().getDisplayMetrics().density);
    }

    /** Compara mayusculas, sin acentos ni separadores (EN_PROCESO = "En proceso"). */
    private static String normalizar(String texto) {
        if (texto == null) return "";
        String plano = Normalizer.normalize(texto, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return plano.toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]", "");
    }

    private static boolean esEstado(String estado, String... claves) {
        String valor = normalizar(estado);
        for (String clave : claves) {
            if (normalizar(clave).equals(valor)) return true;
        }
        return false;
    }

    /** Cita visible con el chip y la placa elegidos. */
    private boolean visible(Cita cita) {
        if (placaCitas != null && !normalizar(placaCitas).equals(
                normalizar(cita.vehiculo != null ? cita.vehiculo.placa : null))) return false;
        switch (filtroCitas) {
            case 1: return esEstado(cita.estado, "PROGRAMADA");
            case 2: return esEstado(cita.estado, "CONFIRMADA");
            case 3: return esEstado(cita.estado, "CONVERTIDA");
            case 4: return esEstado(cita.estado, "CANCELADA");
            // Finalizada = la OT de la cita ya cerro.
            case 5: return esEstado(cita.estadoOrden, "TERMINADA", "PAGADA", "FINALIZADA");
            default: return true;
        }
    }

    /** Orden visible con el chip y la placa elegidos. */
    private boolean visible(Orden orden) {
        if (placaOrdenes != null && !normalizar(placaOrdenes).equals(
                normalizar(orden.vehiculo != null ? orden.vehiculo.placa : null))) return false;
        switch (filtroOrdenes) {
            case 1: return esEstado(orden.estado, "EN_PROCESO", "ASIGNADA");
            // Sin equivalente en el back: la lista queda vacia con su mensaje.
            case 2: return false;
            case 3: return esEstado(orden.estado, "TERMINADA", "PAGADA");
            case 4: return esEstado(orden.estado, "FINALIZADA");
            default: return true;
        }
    }

    /** Cambia de tab; cada fuente se carga la primera vez que se muestra. */
    private void mostrarSegmento(boolean verOrdenes) {
        if (binding == null) return;
        boolean cambia = verOrdenes != this.verOrdenes;
        this.verOrdenes = verOrdenes;
        // El cambio de tab empieza siempre en "Todas".
        if (cambia) {
            if (verOrdenes) {
                filtroOrdenes = 0;
            } else {
                filtroCitas = 0;
            }
        }
        binding.boxCitas.setVisibility(verOrdenes ? View.GONE : View.VISIBLE);
        binding.boxOrdenes.setVisibility(verOrdenes ? View.VISIBLE : View.GONE);
        actualizarChips();
        if (verOrdenes) {
            if (!ordenesCargadas && !ordenesCargando) cargarOrdenes();
            else if (cambia) pintarOrdenes();
        } else if (!citasCargadas && !citasCargando) {
            cargarCitas();
        } else if (cambia) {
            pintarCitas();
        }
    }

    /** Room primero; sin cache, el skeleton se pinta hasta la red. */
    private void cargarOrdenes() {
        ordenesCargando = true;
        if (ordenes.isEmpty()) Cargando.lista(binding.boxLoadingOrdenes);
        ordenRepository.getOrdenesDeCache(new Callback<List<Orden>>() {
            @Override
            public void onSuccess(List<Orden> result) {
                mostrarOrdenes(result);
            }

            @Override
            public void onError(String message) {
                // Sin cache local: la red llena la lista.
            }
        });
        // Igual que Mis Ordenes: taller, servicio y vehiculo resueltos antes de pedir la red.
        CatalogoPrecarga.cargar(requireContext(), (talleres, servicios, vehiculos) -> {
            if (isAdded()) {
                cargarOrdenesRed();
            } else {
                ordenesCargando = false;
            }
        });
    }

    private void cargarOrdenesRed() {
        ordenRepository.getOrdenes(new Callback<List<Orden>>() {
            @Override
            public void onSuccess(List<Orden> result) {
                ordenesCargando = false;
                ordenesCargadas = true;
                mostrarOrdenes(result);
            }

            @Override
            public void onError(String message) {
                ordenesCargando = false;
                if (!isAdded() || binding == null || !ordenes.isEmpty()) return;
                ordenesCargadas = true;
                Cargando.listo(binding.boxLoadingOrdenes);
                mostrarOrdenes(Collections.emptyList());
            }
        });
    }

    private void mostrarOrdenes(List<Orden> result) {
        // Igual que las citas: la lista vive en el fragment y se repinta al volver.
        ordenes.clear();
        ordenes.addAll(result);
        if (!isAdded() || binding == null) return;
        actualizarTabs();
        pintarOrdenes();
    }

    private void pintarOrdenes() {
        if (!isAdded() || binding == null) return;
        Collections.sort(ordenes, ORDEN_OT);
        List<Orden> visibles = new ArrayList<>();
        for (Orden orden : ordenes) {
            if (visible(orden)) visibles.add(orden);
        }
        ordenAdapter.setOrdenes(visibles);

        Cargando.listo(binding.boxLoadingOrdenes);
        boolean vacio = visibles.isEmpty();
        binding.recyclerOrdenes.setVisibility(vacio ? View.GONE : View.VISIBLE);
        binding.tvOrdenesEmpty.setVisibility(vacio ? View.VISIBLE : View.GONE);
        binding.tvOrdenesEmpty.setText(filtroOrdenes == 0 && placaOrdenes == null || ordenes.isEmpty()
                ? R.string.ordenes_empty : R.string.ordenes_empty_filtro);
    }

    private void cargarCitas() {
        citasCargando = true;
        // Skeleton solo sin cache: con citas previas la lista se queda pintada.
        if (citas.isEmpty()) {
            binding.recyclerCitas.setVisibility(View.GONE);
            binding.loEmpty.setVisibility(View.GONE);
            Cargando.lista(binding.boxLoadingCitas);
        }
        // Room primero: la lista aparece sin esperar red. El repo solo pide si la cache vence.
        citaRepository.getCitasDeCache(new Callback<List<Cita>>() {
            @Override
            public void onSuccess(List<Cita> result) {
                mostrar(result);
            }

            @Override
            public void onError(String message) {
                // Sin cache local: la red llena la lista.
            }
        });

        citaRepository.getCitas(new Callback<List<Cita>>() {
            @Override
            public void onSuccess(List<Cita> result) {
                citasCargando = false;
                citasCargadas = true;
                mostrar(result);
            }

            @Override
            public void onError(String message) {
                citasCargando = false;
                if (!isAdded() || binding == null || !citas.isEmpty()) return;
                citasCargadas = true;
                Cargando.listo(binding.boxLoadingCitas);
                mostrar(Collections.emptyList());
            }
        });
    }

    private void mostrar(List<Cita> result) {
        // La lista vive en el fragment: si la vista ya no existe, se pinta al volver.
        citas.clear();
        citas.addAll(result);
        if (!isAdded() || binding == null) return;
        actualizarTabs();
        pintarCitas();
    }

    /** Ordena, filtra por chip y placa, y pinta el adapter desde la lista en memoria. */
    private void pintarCitas() {
        if (!isAdded() || binding == null) return;
        Collections.sort(citas, ORDEN);
        List<Cita> visibles = new ArrayList<>();
        for (Cita cita : citas) {
            if (visible(cita)) visibles.add(cita);
        }
        adapter.setCitas(visibles);

        Cargando.listo(binding.boxLoadingCitas);
        binding.progress.setVisibility(View.GONE);
        boolean vacio = visibles.isEmpty();
        binding.recyclerCitas.setVisibility(vacio ? View.GONE : View.VISIBLE);
        binding.loEmpty.setVisibility(vacio ? View.VISIBLE : View.GONE);
        binding.tvCitasEmpty.setText(filtroCitas == 0 && placaCitas == null || citas.isEmpty()
                ? R.string.citas_empty : R.string.citas_empty_filtro);
    }

    private static String valor(String texto) {
        return texto != null ? texto : "";
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    /** Hoja de seleccion unica de placa; entrega el resultado por FragmentResult. */
    public static class FiltroPlacaSheet extends BottomSheetDialogFragment {

        private static final String ARG_ORDENES = "ordenes";
        private static final String ARG_TEXTOS = "textos";
        private static final String ARG_ACTUAL = "actual";

        static FiltroPlacaSheet newInstance(boolean ordenes, String[] textos, int actual) {
            Bundle args = new Bundle();
            args.putBoolean(ARG_ORDENES, ordenes);
            args.putStringArray(ARG_TEXTOS, textos);
            args.putInt(ARG_ACTUAL, actual);
            FiltroPlacaSheet sheet = new FiltroPlacaSheet();
            sheet.setArguments(args);
            return sheet;
        }

        @Nullable
        @Override
        public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                                 @Nullable Bundle savedInstanceState) {
            SheetFiltroEstadoBinding sheet = SheetFiltroEstadoBinding.inflate(inflater, container, false);
            Bundle args = requireArguments();
            String[] textos = args.getStringArray(ARG_TEXTOS);
            int actual = args.getInt(ARG_ACTUAL);
            sheet.tvSheetTitle.setText(R.string.citas_filtro_placa);
            if (textos == null) return sheet.getRoot();

            for (int i = 0; i < textos.length; i++) {
                RadioButton opcion = new RadioButton(requireContext());
                opcion.setId(View.generateViewId());
                opcion.setText(textos[i]);
                opcion.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_primary));
                opcion.setTextSize(14);
                opcion.setChecked(i == actual);
                sheet.rgEstados.addView(opcion);
            }

            sheet.btnAplicar.setOnClickListener(v -> {
                int marcado = sheet.rgEstados.getCheckedRadioButtonId();
                int indice = sheet.rgEstados.indexOfChild(sheet.rgEstados.findViewById(marcado));
                Bundle result = new Bundle();
                result.putBoolean(KEY_ORDENES, args.getBoolean(ARG_ORDENES));
                result.putString(KEY_PLACA, indice > 0 && indice < textos.length ? textos[indice] : null);
                getParentFragmentManager().setFragmentResult(KEY_FILTRO_PLACA, result);
                dismiss();
            });
            return sheet.getRoot();
        }
    }
}
