package com.dramos.pits360.ui.admin;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.dramos.pits360.MainActivity;
import com.dramos.pits360.R;
import com.dramos.pits360.data.AdminCatalogoRepository;
import com.dramos.pits360.data.AdminCatalogoRepositoryImpl;
import com.dramos.pits360.data.Callback;
import com.dramos.pits360.data.ServicioRepository;
import com.dramos.pits360.data.ServicioRepositoryImpl;
import com.dramos.pits360.data.TallerRepository;
import com.dramos.pits360.data.TallerRepositoryImpl;
import com.dramos.pits360.data.entity.TecnicoEntity;
import com.dramos.pits360.data.util.CloudinaryUrls;
import com.dramos.pits360.databinding.FragmentConfiguracionBinding;
import com.dramos.pits360.model.Servicio;
import com.dramos.pits360.model.Taller;
import com.dramos.pits360.ui.Pits360Ui;
import com.dramos.pits360.ui.widget.ImagenRemota;
import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.List;

/**
 * D7-Configuracion-Taller. Los accesos provisionales se sustituyen por los reales
 * al catalogo: dialogos de seleccion y navegacion a los formularios con el tallerId.
 */
public class ConfiguracionFragment extends Fragment {

    private FragmentConfiguracionBinding binding;
    private TallerRepository tallerRepository;
    private ServicioRepository servicioRepository;
    private AdminCatalogoRepository adminRepository;
    /** Accion pendiente del ultimo selector abierto; el resultado llega por fragment result. */
    private OnItem onItemElegido;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentConfiguracionBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        tallerRepository = new TallerRepositoryImpl(requireContext());
        servicioRepository = new ServicioRepositoryImpl(requireContext());
        adminRepository = new AdminCatalogoRepositoryImpl(requireContext());

        Pits360Ui.onBellClicked(binding.topAppBar, binding.getRoot());
        binding.topAppBar.setNavigationOnClickListener(v ->
                ((MainActivity) requireActivity()).openDrawer());

        boolean scoped = TalleresVisibles.scoped(requireContext());
        binding.btnEditarTaller.setOnClickListener(v -> abrirMiTaller(scoped));
        binding.rowTalleres.setOnClickListener(v -> abrirMiTaller(scoped));
        binding.rowServicios.setOnClickListener(v -> seleccionarTaller(
                R.string.cat_servicios, this::mostrarServicios));
        binding.rowTecnicos.setOnClickListener(v -> seleccionarTaller(
                R.string.cat_tecnicos, this::mostrarTecnicos));
        binding.rowHorarios.setOnClickListener(v -> seleccionarTaller(
                R.string.cat_horarios, this::abrirHorarios));

        getParentFragmentManager().setFragmentResultListener(ListaSelectSheet.RESULT_KEY,
                getViewLifecycleOwner(), (key, resultado) -> {
                    if (onItemElegido != null) {
                        onItemElegido.elegido(resultado.getString(ListaSelectSheet.RESULT_ID));
                    }
                });
    }

    @Override
    public void onResume() {
        super.onResume();
        cargarTallerPrincipal();
    }

    // Ficha del taller ---------------------------------------------------

    private void cargarTallerPrincipal() {
        tallerRepository.getTalleres(new Callback<List<Taller>>() {
            @Override
            public void onSuccess(List<Taller> result) {
                List<Taller> visibles = TalleresVisibles.de(requireContext(), result);
                if (!isAdded() || binding == null || visibles.isEmpty()) {
                    return;
                }
                Taller taller = visibles.get(0);
                binding.tvTallerNombre.setText(taller.nombre);
                binding.tvTallerSub.setText(taller.descripcion != null
                        ? taller.descripcion : taller.direccion);
                binding.tvTallerDireccion.setText(taller.direccion);
                binding.tvTallerTelefono.setText(taller.telefono);
                cargarFotoTaller(taller.fotoUrl);
            }

            @Override
            public void onError(String message) {
                // Sin red se mantiene el contenido de diseno.
            }
        });
    }

    /** Foto del taller (w_1080); sin url se conserva el icono del layout. */
    private void cargarFotoTaller(@Nullable String fotoUrl) {
        boolean conFoto = fotoUrl != null && !fotoUrl.trim().isEmpty();
        binding.ivTallerFoto.setImageTintList(conFoto ? null
                : ContextCompat.getColorStateList(requireContext(), R.color.text_muted));
        ImagenRemota.cargar(binding.ivTallerFoto, CloudinaryUrls.paraDetalle(fotoUrl),
                R.drawable.ic_directions_car);
    }

    // Selecciones --------------------------------------------------------

    private interface OnTaller {
        void elegido(Taller taller);
    }

    private interface OnItem {
        void elegido(@Nullable String id);
    }

    private void seleccionarTaller(@StringRes int titulo, OnTaller onTaller) {
        tallerRepository.getTalleres(new Callback<List<Taller>>() {
            @Override
            public void onSuccess(List<Taller> result) {
                if (!isAdded() || binding == null) {
                    return;
                }
                List<Taller> visibles = TalleresVisibles.de(requireContext(), result);
                if (visibles.isEmpty()) {
                    snackbar(getString(R.string.cat_err_taller));
                    return;
                }
                abrirSelector(getString(titulo), null, null,
                        itemsTalleres(visibles, false), id -> {
                            for (Taller taller : visibles) {
                                if (taller.id.equals(id)) {
                                    onTaller.elegido(taller);
                                    return;
                                }
                            }
                        });
            }

            @Override
            public void onError(String message) {
                snackbar(message);
            }
        });
    }

    /** Abre el selector generico y deja la accion pendiente hasta el fragment result. */
    private void abrirSelector(String titulo, @Nullable String subtitulo,
                               @Nullable String seleccionadoId,
                               List<ListaSelectSheet.Item> items, OnItem onItem) {
        if (!isAdded() || binding == null) {
            return;
        }
        onItemElegido = onItem;
        ListaSelectSheet.newInstance(titulo, subtitulo, seleccionadoId, items)
                .show(getParentFragmentManager(), "lista_select");
    }

    private List<ListaSelectSheet.Item> itemsTalleres(List<Taller> talleres, boolean crear) {
        List<ListaSelectSheet.Item> items = new ArrayList<>();
        if (crear) {
            items.add(new ListaSelectSheet.Item(null,
                    getString(R.string.cat_nuevo_taller), null, R.drawable.ic_add));
        }
        for (Taller taller : talleres) {
            String detalle = taller.ciudad != null && !taller.ciudad.trim().isEmpty()
                    ? taller.ciudad : taller.direccion;
            items.add(new ListaSelectSheet.Item(taller.id, taller.nombre, detalle));
        }
        return items;
    }

    /** Admin scoped: edita directamente su taller, sin lista ni alta de sucursales. */
    private void abrirMiTaller(boolean scoped) {
        if (!scoped) {
            mostrarTalleres();
            return;
        }
        String propio = TalleresVisibles.propio(requireContext());
        if (propio == null) {
            snackbar(getString(R.string.cat_solo_tu_taller));
            return;
        }
        abrirTaller(propio);
    }

    private void mostrarTalleres() {
        tallerRepository.getTalleres(new Callback<List<Taller>>() {
            @Override
            public void onSuccess(List<Taller> result) {
                if (!isAdded() || binding == null) {
                    return;
                }
                List<Taller> visibles = TalleresVisibles.de(requireContext(), result);
                if (visibles.isEmpty()) {
                    if (TalleresVisibles.scoped(requireContext())) {
                        snackbar(getString(R.string.cat_solo_tu_taller));
                        return;
                    }
                    abrirTaller(null);
                    return;
                }
                // Crear sucursales es solo para el admin global.
                boolean crear = !TalleresVisibles.scoped(requireContext());
                abrirSelector(getString(R.string.cat_talleres),
                        getString(R.string.cat_talleres_sub), null,
                        itemsTalleres(visibles, crear), ConfiguracionFragment.this::abrirTaller);
            }

            @Override
            public void onError(String message) {
                snackbar(message);
            }
        });
    }

    private void mostrarServicios(Taller taller) {
        servicioRepository.getServicios(new Callback<List<Servicio>>() {
            @Override
            public void onSuccess(List<Servicio> result) {
                if (!isAdded() || binding == null) {
                    return;
                }
                List<ListaSelectSheet.Item> items = new ArrayList<>();
                items.add(new ListaSelectSheet.Item(null,
                        getString(R.string.cat_nuevo_servicio), null, R.drawable.ic_add));
                for (Servicio servicio : result) {
                    if (taller.id.equals(servicio.tallerId)) {
                        items.add(new ListaSelectSheet.Item(servicio.id, servicio.nombre, null));
                    }
                }
                abrirSelector(getString(R.string.cat_servicios), taller.nombre, null, items,
                        id -> abrirServicio(taller.id, id));
            }

            @Override
            public void onError(String message) {
                snackbar(message);
            }
        });
    }

    private void mostrarTecnicos(Taller taller) {
        adminRepository.listarTecnicos(taller.id, new Callback<List<TecnicoEntity>>() {
            @Override
            public void onSuccess(List<TecnicoEntity> result) {
                if (!isAdded() || binding == null) {
                    return;
                }
                List<ListaSelectSheet.Item> items = new ArrayList<>();
                items.add(new ListaSelectSheet.Item(null,
                        getString(R.string.cat_nuevo_tecnico), null, R.drawable.ic_add));
                for (TecnicoEntity tecnico : result) {
                    items.add(new ListaSelectSheet.Item(tecnico.id, tecnico.nombre,
                            tecnico.email));
                }
                abrirSelector(getString(R.string.cat_tecnicos), taller.nombre, null, items,
                        id -> abrirTecnico(taller.id, id));
            }

            @Override
            public void onError(String message) {
                snackbar(message);
            }
        });
    }

    // Navegacion ---------------------------------------------------------

    private void abrirTaller(@Nullable String tallerId) {
        Bundle args = new Bundle();
        if (tallerId != null) {
            args.putString("tallerId", tallerId);
        }
        navegar(R.id.action_configuracionFragment_to_tallerFormFragment, args);
    }

    private void abrirServicio(String tallerId, @Nullable String servicioId) {
        Bundle args = new Bundle();
        args.putString("tallerId", tallerId);
        if (servicioId != null) {
            args.putString("servicioId", servicioId);
        }
        navegar(R.id.action_configuracionFragment_to_servicioFormFragment, args);
    }

    private void abrirTecnico(String tallerId, @Nullable String tecnicoId) {
        Bundle args = new Bundle();
        args.putString("tallerId", tallerId);
        if (tecnicoId != null) {
            args.putString("tecnicoId", tecnicoId);
        }
        navegar(R.id.action_configuracionFragment_to_tecnicoFormFragment, args);
    }

    private void abrirHorarios(Taller taller) {
        Bundle args = new Bundle();
        args.putString("tallerId", taller.id);
        navegar(R.id.action_configuracionFragment_to_horarioTallerFragment, args);
    }

    private void navegar(int accion, Bundle args) {
        if (!isAdded() || binding == null) {
            return;
        }
        Navigation.findNavController(binding.getRoot()).navigate(accion, args);
    }

    private void snackbar(String mensaje) {
        if (!isAdded() || binding == null) {
            return;
        }
        Snackbar.make(binding.getRoot(), mensaje, Snackbar.LENGTH_SHORT).show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        onItemElegido = null;
        binding = null;
    }
}
