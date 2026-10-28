package com.dramos.pits360.ui.auth;

import android.animation.Animator;
import android.animation.AnimatorInflater;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavController;
import androidx.navigation.Navigation;
import androidx.navigation.NavOptions;
import com.dramos.pits360.R;
import com.dramos.pits360.data.AuthRepositoryImpl;
import com.dramos.pits360.data.Callback;
import com.dramos.pits360.data.api.TokenStore;
import com.dramos.pits360.data.auth.CredencialesStore;
import com.dramos.pits360.data.sync.SyncRepository;
import com.dramos.pits360.model.User;

public class SplashFragment extends Fragment {

    private final Handler handler = new Handler(Looper.getMainLooper());
    @Nullable
    private Runnable navigateRunnable;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_splash, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        startSplashAnimations(view);
        navigateRunnable = () -> {
            if (!isAdded()) {
                return;
            }
            validarSesion(view);
        };
        handler.postDelayed(navigateRunnable, 2500); // 2.5 s pedido 17-10
    }

    /** Con token guardado valida contra la API; si caduco, reintenta con la clave cifrada. */
    private void validarSesion(@NonNull View view) {
        TokenStore tokenStore = new TokenStore(requireContext());
        CredencialesStore credenciales = new CredencialesStore(requireContext());
        if (tokenStore.isLogoutExplicito()) {
            // Logout deliberado: nunca auto-login; login con email y clave prellenados.
            // El flag se limpia al iniciar sesion, no aqui: cerrar la app sin entrar
            // y reabrir tampoco debe rebotar al home.
            tokenStore.clear();
            irLogin(view, null);
            return;
        }
        if (!tokenStore.hasSession() || !tokenStore.isRemember()) {
            // Sin sesion o sin "recordar": el token no sobrevive al cierre.
            tokenStore.clear();
            intentarAutoLogin(view, tokenStore, credenciales);
            return;
        }
        new AuthRepositoryImpl(requireContext()).getMe(new Callback<User>() {
            @Override
            public void onSuccess(User user) {
                if (!isAdded()) return;
                irAlRol(view, user.rol != null ? user.rol : tokenStore.getUserRol());
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                // Sin red se entra con la cache local; con red el token ya no sirve.
                if (SyncRepository.getInstance(requireContext()).isOnline()) {
                    tokenStore.clear();
                    intentarAutoLogin(view, tokenStore, credenciales);
                } else {
                    irAlRol(view, tokenStore.getUserRol());
                }
            }
        });
    }

    /** Entra solo con la clave cifrada guardada; si la API la rechaza, se borra. */
    private void intentarAutoLogin(@NonNull View view, TokenStore tokenStore, CredencialesStore credenciales) {
        String email = tokenStore.getRememberedEmail();
        String password = credenciales.passwordDe(email);
        if (password == null) {
            irLogin(view, null);
            return;
        }
        new AuthRepositoryImpl(requireContext()).login(email, password, new Callback<User>() {
            @Override
            public void onSuccess(User user) {
                if (!isAdded()) return;
                tokenStore.setRemember(true);
                tokenStore.limpiarLogoutExplicito();
                irAlRol(view, user != null && user.rol != null ? user.rol : tokenStore.getUserRol());
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                if (SyncRepository.getInstance(requireContext()).isOnline()) {
                    // La clave guardada ya no sirve: se borra y el usuario la escribe.
                    credenciales.limpiar();
                    irLogin(view, getString(R.string.login_auto_error));
                } else {
                    // Fallo de red: se conservan las credenciales para el proximo arranque.
                    irLogin(view, null);
                }
            }
        });
    }

    private void irAlRol(@NonNull View view, @Nullable String rol) {
        Bundle args = new Bundle();
        args.putString("rol", rol != null ? rol : "cliente");
        Navigation.findNavController(view).navigate(R.id.roleFragment, args,
                new NavOptions.Builder()
                        .setLaunchSingleTop(true)
                        .setPopUpTo(R.id.splashFragment, true)
                        .build());
    }

    private void irLogin(@NonNull View view, @Nullable String error) {
        Bundle args = new Bundle();
        if (error != null) {
            args.putString(LoginFragment.ARG_ERROR, error);
        }
        Navigation.findNavController(view).navigate(R.id.loginFragment, args,
                new NavOptions.Builder()
                        .setLaunchSingleTop(true)
                        .setPopUpTo(R.id.splashFragment, true)
                        .build());
    }

    private void startSplashAnimations(@NonNull View root) {
        // Animaciones del sistema desactivadas: no animar, solo navegar a los 2.5 s
        float scale = Settings.Global.getFloat(root.getContext().getContentResolver(),
                Settings.Global.ANIMATOR_DURATION_SCALE, 1f);
        if (scale == 0f) {
            return;
        }

        View logoBox = root.findViewById(R.id.logo_box);
        if (logoBox != null) {
            logoBox.startAnimation(loadAnim(R.anim.splash_logo_enter, 0));
        }
        View glyph = root.findViewById(R.id.glyph);
        if (glyph != null) {
            glyph.startAnimation(loadAnim(R.anim.splash_logo_enter, 250));
        }
        View badge = root.findViewById(R.id.badge);
        if (badge != null) {
            badge.startAnimation(loadAnim(R.anim.splash_logo_enter, 600));
        }

        View ring = root.findViewById(R.id.ring);
        if (ring != null) {
            ring.startAnimation(loadAnim(R.anim.splash_ring_pulse, 0));
        }

        int[] dotIds = {R.id.dot_1, R.id.dot_2, R.id.dot_3, R.id.dot_4};
        long[] dotDelays = {0, 150, 300, 450};
        for (int i = 0; i < dotIds.length; i++) {
            View dot = root.findViewById(dotIds[i]);
            if (dot != null) {
                Animation anim = loadAnim(R.anim.splash_dots_pulse, dotDelays[i]);
                anim.setRepeatCount(Animation.INFINITE);
                dot.startAnimation(anim);
            }
        }

        View progressBar = root.findViewById(R.id.progress_bar);
        if (progressBar != null) {
            Animation anim = loadAnim(R.anim.splash_progress, 200);
            anim.setRepeatCount(Animation.INFINITE);
            progressBar.startAnimation(anim);
        }

        floatIn(root.findViewById(R.id.tv_pits), 300);
        floatIn(root.findViewById(R.id.tv_360), 450);
        floatIn(root.findViewById(R.id.tv_tagline), 600);
        floatIn(root.findViewById(R.id.chip_enterprise), 750);
    }

    @NonNull
    private Animation loadAnim(int animRes, long startDelay) {
        Animation animation = AnimationUtils.loadAnimation(requireContext(), animRes);
        animation.setStartOffset(startDelay);
        return animation;
    }

    private void floatIn(@Nullable View target, long startDelay) {
        if (target == null) {
            return;
        }
        Animator animator = AnimatorInflater.loadAnimator(requireContext(), R.animator.splash_text_fade_up);
        animator.setTarget(target);
        animator.setStartDelay(startDelay);
        animator.start();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (navigateRunnable != null) {
            handler.removeCallbacks(navigateRunnable);
            navigateRunnable = null;
        }
    }
}