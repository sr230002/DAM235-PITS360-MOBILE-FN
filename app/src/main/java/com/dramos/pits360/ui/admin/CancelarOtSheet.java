package com.dramos.pits360.ui.admin;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.dramos.pits360.R;
import com.dramos.pits360.data.Callback;
import com.dramos.pits360.data.OrdenWorkflowRepository;
import com.dramos.pits360.data.OrdenWorkflowRepositoryImpl;
import com.dramos.pits360.databinding.FragmentCancelarOtSheetBinding;
import com.dramos.pits360.model.Orden;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.snackbar.Snackbar;

/**
 * Confirmacion de cancelacion de una OT. Envia el motivo al endpoint de cancelacion
 * y solo cierra la hoja en exito; el detalle refresca por fragment result.
 */
public class CancelarOtSheet extends BottomSheetDialogFragment {

    public static final String RESULT_KEY = "ot_cancelada";
    public static final String ARG_ORDEN_ID = "ordenId";
    public static final String ARG_NUMERO = "numero";

    private FragmentCancelarOtSheetBinding binding;
    private OrdenWorkflowRepository workflow;
    private String ordenId;

    public static CancelarOtSheet newInstance(String ordenId, String numero) {
        CancelarOtSheet fragment = new CancelarOtSheet();
        Bundle args = new Bundle();
        args.putString(ARG_ORDEN_ID, ordenId);
        args.putString(ARG_NUMERO, numero);
        fragment.setArguments(args);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentCancelarOtSheetBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        workflow = new OrdenWorkflowRepositoryImpl(requireContext().getApplicationContext());

        String numero = "—";
        if (getArguments() != null) {
            ordenId = getArguments().getString(ARG_ORDEN_ID);
            String arg = getArguments().getString(ARG_NUMERO);
            if (arg != null && !arg.isEmpty()) numero = arg;
        }
        binding.tvCancelarSub.setText(getString(R.string.cancelar_ot_sub, numero));

        binding.btnCerrarCancelar.setOnClickListener(v -> dismiss());
        binding.btnVolver.setOnClickListener(v -> dismiss());
        binding.btnCancelarOrden.setOnClickListener(v -> cancelar());
    }

    private void cancelar() {
        if (ordenId == null || binding.boxCancelando.getVisibility() == View.VISIBLE) return;

        String motivo = binding.etMotivo.getText() != null
                ? binding.etMotivo.getText().toString().trim() : "";
        binding.btnCancelarOrden.setVisibility(View.INVISIBLE);
        binding.boxCancelando.setVisibility(View.VISIBLE);

        workflow.cancelar(ordenId, motivo.isEmpty() ? null : motivo, new Callback<Orden>() {
            @Override
            public void onSuccess(Orden result) {
                if (!isAdded()) return;
                getParentFragmentManager().setFragmentResult(RESULT_KEY, new Bundle());
                dismiss();
            }

            @Override
            public void onError(String message) {
                if (!isAdded() || binding == null) return;
                binding.boxCancelando.setVisibility(View.GONE);
                binding.btnCancelarOrden.setVisibility(View.VISIBLE);
                Snackbar.make(binding.getRoot(), message, Snackbar.LENGTH_LONG).show();
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
