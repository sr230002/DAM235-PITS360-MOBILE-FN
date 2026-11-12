package com.dramos.pits360.ui.role;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavOptions;
import androidx.navigation.Navigation;
import com.dramos.pits360.R;
import com.dramos.pits360.databinding.FragmentRoleBinding;

public class RoleFragment extends Fragment {

    private FragmentRoleBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentRoleBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding.bottomNav.setVisibility(View.GONE);
        String rol = getArguments() != null ? getArguments().getString("rol", "cliente") : "cliente";
        // popUpTo(splash, inclusive) limpia auth: evita que BACK vuelva al rol (bucle)
        NavOptions opts = new NavOptions.Builder()
                .setPopUpTo(R.id.splashFragment, true)
                .build();
        if ("tecnico".equals(rol)) {
            Navigation.findNavController(view).navigate(R.id.tecnicoOrdenesFragment, null, opts);
        } else if ("admin".equals(rol) || "super_admin".equals(rol)) {
            Navigation.findNavController(view).navigate(R.id.dashboardAdminFragment, null, opts);
        } else {
            Navigation.findNavController(view).navigate(R.id.homeFragment, null, opts);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
