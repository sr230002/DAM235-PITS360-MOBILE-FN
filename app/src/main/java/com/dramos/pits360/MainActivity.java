package com.dramos.pits360;

import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.content.Context;
import android.net.ConnectivityManager;
import android.os.Build;
import android.net.Network;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.GravityCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.splashscreen.SplashScreen;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.navigation.NavController;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;
import com.dramos.pits360.data.api.TokenStore;
import com.dramos.pits360.data.sync.SyncWorker;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.navigation.NavigationView;

public class MainActivity extends AppCompatActivity {

    private static final String PREFS_NAME = "pits360_prefs";
    private static final String KEY_THEME_MODE = "theme_mode";
    private static final int ROLE_NONE = -1;
    private static final int ROLE_CLIENTE = 0;
    private static final int ROLE_TECNICO = 1;
    private static final int ROLE_ADMIN = 2;

    private NavController navController;
    private BottomNavigationView bottomNav;
    private int inflatedMenuRole = ROLE_NONE;
    private boolean syncingSelection = false;
    private DrawerLayout drawerLayout;
    private NavigationView navDrawer;
    private int inflatedDrawerRole = ROLE_NONE;
    private int lastImeExtraBottom = 0;
    private ConnectivityManager connectivityManager;
    private ConnectivityManager.NetworkCallback networkCallback;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // Tema persistido: aplicar antes de inflar la UI.
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        String themeMode = prefs.getString(KEY_THEME_MODE, null);
        if ("dark".equals(themeMode)) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
        } else if ("light".equals(themeMode)) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        }
        // Splash del SO unificado (pre y post API 31) + fundido de salida del icono.
        SplashScreen splashScreen = SplashScreen.installSplashScreen(this);
        splashScreen.setOnExitAnimationListener(splashScreenViewProvider -> {
            View splashView = splashScreenViewProvider.getView();
            splashView.animate().alpha(0f).setDuration(200)
                    .withEndAction(splashScreenViewProvider::remove).start();
        });
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Android 10+: quita el scrim automatico del nav/status del sistema para
        // que el fondo de la app (bg_app) se vea continuo hasta el borde.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            getWindow().setNavigationBarContrastEnforced(false);
            getWindow().setStatusBarContrastEnforced(false);
        }

        // Edge-to-edge: insets en content_root (top + nav bar) y IME solo en
        // nav_host (alternativa elegida para no mover bottom_nav con teclado).
        View contentRoot = findViewById(R.id.content_root);
        View navHostView = findViewById(R.id.nav_host_fragment);
        bottomNav = findViewById(R.id.bottom_nav);
        ViewCompat.setOnApplyWindowInsetsListener(contentRoot, (v, windowInsets) -> {
            Insets bars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars());
            Insets cutout = windowInsets.getInsets(WindowInsetsCompat.Type.displayCutout());
            // El cutout ya incluye el area de la barra de estado en algunos devices;
            // sumarlos duplica el espacio superior.
            int top = Math.max(bars.top, cutout.top);
            v.setPadding(0, top, 0, bars.bottom);
            Insets ime = windowInsets.getInsets(WindowInsetsCompat.Type.ime());
            lastImeExtraBottom = Math.max(0, ime.bottom - bars.bottom);
            applyNavHostBottomPadding(navHostView);
            // El bottom_nav ya queda por encima del nav del sistema gracias al
            // padding de content_root; NO le sumamos bars.bottom aqui (lo
            // aplastaba y cortaba los iconos).
            // Slider (drawer): safe area para que el header y el menu no queden
            // bajo la barra de estado ni el nav del sistema.
            if (navDrawer != null) {
                navDrawer.setPadding(0, top, 0, bars.bottom);
            }
            return windowInsets;
        });

        // Auto-sync: periodico (WorkManager) + inmediato al recuperar la red.
        // El boton "Sincronizar" del perfil sigue disponible para el disparo manual.
        SyncWorker.schedule(this);
        // SyncWorker.runNow(this);
        registerNetworkCallback();

        // Abre Room temprano para que el Database Inspector de Android Studio
        // detecte la base de datos (lazy init de Room).
        new Thread(() -> {
            try {
                com.dramos.pits360.data.db.AppDatabase.getInstance(this).vehiculoDao().getAll();
            } catch (Exception ignored) {
            }
        }).start();

        NavHostFragment navHostFragment = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.nav_host_fragment);
        navController = navHostFragment.getNavController();

        bottomNav = findViewById(R.id.bottom_nav);
        // Centra contenido y libera espacio para labels (pad los colapsaba a alto 0)
        bottomNav.setItemPaddingTop(0);
        bottomNav.setItemPaddingBottom(0);
        bottomNav.setItemGravity(com.google.android.material.navigation.NavigationBarView.ITEM_GRAVITY_CENTER);
        setBottomNavVisible(false);

        navController.addOnDestinationChangedListener((controller, destination, arguments) -> {
            int id = destination.getId();
            int role = roleOfDestination(id);
            if (role == ROLE_NONE) {
                setBottomNavVisible(false);
                return;
            }
            setBottomNavVisible(true);
            // Re-infla menu solo al cambiar de rol (clear+inflate perdia la seleccion)
            if (inflatedMenuRole != role) {
                bottomNav.getMenu().clear();
                bottomNav.inflateMenu(menuOfRole(role));
                inflatedMenuRole = role;
            }
            int menuId = tabOfDestination(id, role);
            if (bottomNav.getSelectedItemId() != menuId) {
                // Sincroniza seleccion sin disparar navegacion (evita bucle/bounce)
                syncingSelection = true;
                bottomNav.setSelectedItemId(menuId);
                syncingSelection = false;
            }
        });

        bottomNav.setOnItemSelectedListener(item -> {
            if (syncingSelection) {
                return true;
            }
            int itemId = item.getItemId();
            navigateTab(tabOfItem(itemId), startOfRole(roleOfItem(itemId)), argsOfTab(itemId));
            return true;
        });
        // Re-pulsar "Citas" estando ya en la pantalla vuelve al segmento de citas
        bottomNav.setOnItemReselectedListener(item -> {
            if (item.getItemId() == R.id.c8_mis_ordenes) {
                navigateTab(R.id.misCitasFragment, startOfRole(ROLE_CLIENTE), argsOfTab(item.getItemId()));
            }
        });

        // Menu lateral (hamburger): menu por rol inflado en el momento de abrir
        drawerLayout = findViewById(R.id.root);
        navDrawer = findViewById(R.id.nav_drawer);
        navDrawer.setNavigationItemSelectedListener(this::onDrawerItemSelected);
    }

    // Item del drawer: navega al destino (ids = destinos) o cierra sesion
    private boolean onDrawerItemSelected(MenuItem item) {
        drawerLayout.closeDrawer(GravityCompat.START, false);
        int id = item.getItemId();
        if (id == R.id.nav_tema) {
            boolean dark = (getResources().getConfiguration().uiMode
                    & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
            SharedPreferences p = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
            if (dark) {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
                p.edit().putString(KEY_THEME_MODE, "light").apply();
            } else {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
                p.edit().putString(KEY_THEME_MODE, "dark").apply();
            }
            recreate();
            return true;
        }
        if (id == R.id.menu_cerrar_sesion) {
            TokenStore tokenStore = new TokenStore(this);
            // Logout deliberado: no auto-login al reabrir; el login queda prellenado.
            // El switch sigue guardando las credenciales cifradas, no la sesion.
            tokenStore.marcarLogoutExplicito();
            tokenStore.clear();
            // Cache de citas de la sesion que se va: otro taller daba 403 al aprobar.
            new com.dramos.pits360.data.CitaRepositoryImpl(this).limpiarCache();
            SyncWorker.cancel(this);
            NavOptions options = new NavOptions.Builder()
                    .setPopUpTo(R.id.splashFragment, true)
                    .build();
            navController.navigate(R.id.loginFragment, null, options);
            return true;
        }
        // Perfil admin: solo se llega por el drawer, no tiene tab propio.
        if (id == R.id.perfilAdminFragment) {
            navigateTab(R.id.perfilAdminFragment, startOfRole(ROLE_ADMIN));
            return true;
        }
        // Tecnicos del admin: igual, sin tab en el bottom nav.
        if (id == R.id.tecnicosAdminFragment) {
            navigateTab(R.id.tecnicosAdminFragment, startOfRole(ROLE_ADMIN));
            return true;
        }
        // Administracion global: solo super_admin, sin tab en el bottom nav.
        if (id == R.id.adminGlobalFragment) {
            navigateTab(R.id.adminGlobalFragment, startOfRole(ROLE_ADMIN));
            return true;
        }
        int role = roleOfDestination(id);
        if (role != ROLE_NONE) {
            navigateTab(id, startOfRole(role));
        }
        return true;
    }

    // Al recuperar red dispara una sincronizacion inmediata: el periodico es de 15 min.
    private void registerNetworkCallback() {
        connectivityManager = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        if (connectivityManager == null) {
            return;
        }
        ConnectivityManager.NetworkCallback callback = new ConnectivityManager.NetworkCallback() {
            @Override
            public void onAvailable(@NonNull Network network) {
                SyncWorker.runNow(MainActivity.this);
            }
        };
        connectivityManager.registerDefaultNetworkCallback(callback);
        networkCallback = callback;
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (connectivityManager != null && networkCallback != null) {
            connectivityManager.unregisterNetworkCallback(networkCallback);
            networkCallback = null;
        }
    }

    // Llaman los fragments con icono dehaze: abre el drawer con el menu del rol actual
    public void openDrawer() {
        if (inflatedMenuRole != ROLE_NONE && inflatedDrawerRole != inflatedMenuRole) {
            navDrawer.getMenu().clear();
            navDrawer.inflateMenu(menuOfDrawer(inflatedMenuRole));
            inflatedDrawerRole = inflatedMenuRole;
        }
        pintarCabeceraDrawer();
        MenuItem globalItem = navDrawer.getMenu().findItem(R.id.adminGlobalFragment);
        if (globalItem != null) {
            // El admin scoped no gestiona otras sucursales ni usuarios fuera de su taller.
            globalItem.setVisible("super_admin".equalsIgnoreCase(
                    new TokenStore(this).getUserRol()));
        }
        MenuItem temaItem = navDrawer.getMenu().findItem(R.id.nav_tema);
        if (temaItem != null) {
            boolean dark = (getResources().getConfiguration().uiMode
                    & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
            temaItem.setTitle(dark ? "Tema claro" : "Tema oscuro");
        }
        drawerLayout.openDrawer(GravityCompat.START);
    }

    /** Header del drawer: iniciales, nombre y email desde TokenStore (sin red). */
    private void pintarCabeceraDrawer() {
        View header = navDrawer.getHeaderView(0);
        if (header == null) return;
        TokenStore tokenStore = new TokenStore(this);
        String nombre = limpiar(tokenStore.getUserNombre());
        String email = limpiar(tokenStore.getUserEmail());
        if (email == null) {
            email = emailDelToken(tokenStore.getToken());
        }
        TextView tvAvatar = header.findViewById(R.id.tv_drawer_avatar);
        TextView tvNombre = header.findViewById(R.id.tv_drawer_nombre);
        TextView tvEmail = header.findViewById(R.id.tv_drawer_email);

        // Iniciales: dos primeras palabras del nombre o, sin nombre, la del email.
        String base = nombre != null ? nombre : (email != null ? email : "");
        StringBuilder iniciales = new StringBuilder();
        for (String palabra : base.split("\\s+")) {
            if (!palabra.isEmpty()) {
                iniciales.append(palabra.substring(0, 1).toUpperCase());
                if (iniciales.length() == 2) break;
            }
        }
        tvAvatar.setText(iniciales.toString());

        tvNombre.setText(nombre);
        tvNombre.setVisibility(nombre == null ? View.GONE : View.VISIBLE);
        tvEmail.setText(email);
        tvEmail.setVisibility(email == null ? View.GONE : View.VISIBLE);
    }

    private static String limpiar(String texto) {
        return texto == null || texto.trim().isEmpty() ? null : texto.trim();
    }

    /** Email del claim del JWT, para sesiones sin perfil guardado en local. */
    private static String emailDelToken(String token) {
        if (token == null) return null;
        String[] partes = token.split("\\.");
        if (partes.length < 2) return null;
        try {
            byte[] datos = android.util.Base64.decode(partes[1],
                    android.util.Base64.URL_SAFE | android.util.Base64.NO_PADDING
                            | android.util.Base64.NO_WRAP);
            String email = new org.json.JSONObject(new String(datos, "UTF-8"))
                    .optString("email", null);
            return limpiar(email);
        } catch (Exception e) {
            return null;
        }
    }

    // Navegacion de tabs: sin apilar copias (popUpTo al inicio del rol + singleTop)
    private void navigateTab(int destId, int startId) {
        navigateTab(destId, startId, null);
    }

    private void navigateTab(int destId, int startId, Bundle args) {
        int currentId = navController.getCurrentDestination() != null
                ? navController.getCurrentDestination().getId() : 0;
        if (currentId == destId && args == null) {
            return;
        }
        NavOptions options = new NavOptions.Builder()
                .setPopUpTo(startId, false)
                .setLaunchSingleTop(true)
                .build();
        navController.navigate(destId, args, options);
    }

    /** "Citas" abre MisCitasFragment en el segmento de citas. */
    private Bundle argsOfTab(int itemId) {
        if (itemId != R.id.c8_mis_ordenes) {
            return null;
        }
        Bundle args = new Bundle();
        args.putString("tab", "citas");
        return args;
    }

    private int roleOfDestination(int id) {
        if (id == R.id.homeFragment || id == R.id.garajeFragment
                || id == R.id.detalleVehiculoFragment || id == R.id.anadirVehiculoFragment
                || id == R.id.directorioFragment || id == R.id.detalleTallerFragment
                || id == R.id.reservaPaso1Fragment || id == R.id.reservaPaso2Fragment
                || id == R.id.reservaPaso3Fragment
                || id == R.id.misCitasFragment || id == R.id.citaDetalleFragment
                || id == R.id.detalleOtClienteFragment || id == R.id.perfilClienteFragment
                || id == R.id.mapFragment) {
            return ROLE_CLIENTE;
        }
        if (id == R.id.tecnicoOrdenesFragment || id == R.id.tecnicoDetalleOtFragment
                || id == R.id.tecnicoPerfilFragment) {
            return ROLE_TECNICO;
        }
        if (id == R.id.dashboardAdminFragment || id == R.id.solicitudesFragment
                || id == R.id.ordenesAdminFragment || id == R.id.detalleOtAdminFragment
                || id == R.id.catalogoFragment || id == R.id.configuracionFragment) {
            return ROLE_ADMIN;
        }
        return ROLE_NONE;
    }

    private int roleOfItem(int itemId) {
        if (itemId == R.id.t1_ordenes || itemId == R.id.t3_perfil) {
            return ROLE_TECNICO;
        }
        if (itemId == R.id.d1_dashboard || itemId == R.id.d2_solicitudes
                || itemId == R.id.d3_ordenes || itemId == R.id.d6_catalogo
                || itemId == R.id.d7_configuracion) {
            return ROLE_ADMIN;
        }
        return ROLE_CLIENTE;
    }

    private int tabOfDestination(int id, int role) {
        if (role == ROLE_CLIENTE) {
            if (id == R.id.homeFragment) {
                return R.id.c1_home;
            }
            if (id == R.id.garajeFragment || id == R.id.detalleVehiculoFragment
                    || id == R.id.anadirVehiculoFragment) {
                return R.id.c2_garaje;
            }
            if (id == R.id.misCitasFragment
                    || id == R.id.citaDetalleFragment || id == R.id.detalleOtClienteFragment) {
                return R.id.c8_mis_ordenes;
            }
            if (id == R.id.perfilClienteFragment) {
                return R.id.c10_perfil;
            }
            if (id == R.id.mapFragment) {
                return R.id.c5_directorio;
            }
            return R.id.c5_directorio;
        }
        if (role == ROLE_TECNICO) {
            return id == R.id.tecnicoPerfilFragment ? R.id.t3_perfil : R.id.t1_ordenes;
        }
        if (id == R.id.dashboardAdminFragment) {
            return R.id.d1_dashboard;
        }
        if (id == R.id.solicitudesFragment) {
            return R.id.d2_solicitudes;
        }
        if (id == R.id.catalogoFragment) {
            return R.id.d6_catalogo;
        }
        if (id == R.id.configuracionFragment) {
            return R.id.d7_configuracion;
        }
        return R.id.d3_ordenes;
    }

    private int tabOfItem(int itemId) {
        if (itemId == R.id.c1_home) {
            return R.id.homeFragment;
        }
        if (itemId == R.id.c2_garaje) {
            return R.id.garajeFragment;
        }
        if (itemId == R.id.c5_directorio) {
            return R.id.directorioFragment;
        }
        if (itemId == R.id.c8_mis_ordenes) {
            return R.id.misCitasFragment;
        }
        if (itemId == R.id.c10_perfil) {
            return R.id.perfilClienteFragment;
        }
        if (itemId == R.id.t1_ordenes) {
            return R.id.tecnicoOrdenesFragment;
        }
        if (itemId == R.id.t3_perfil) {
            return R.id.tecnicoPerfilFragment;
        }
        if (itemId == R.id.d1_dashboard) {
            return R.id.dashboardAdminFragment;
        }
        if (itemId == R.id.d2_solicitudes) {
            return R.id.solicitudesFragment;
        }
        if (itemId == R.id.d3_ordenes) {
            return R.id.ordenesAdminFragment;
        }
        if (itemId == R.id.d6_catalogo) {
            return R.id.catalogoFragment;
        }
        if (itemId == R.id.d7_configuracion) {
            return R.id.configuracionFragment;
        }
        return R.id.homeFragment;
    }

    private int startOfRole(int role) {
        if (role == ROLE_CLIENTE) {
            return R.id.homeFragment;
        }
        if (role == ROLE_TECNICO) {
            return R.id.tecnicoOrdenesFragment;
        }
        return R.id.dashboardAdminFragment;
    }

    private int menuOfRole(int role) {
        if (role == ROLE_CLIENTE) {
            return R.menu.bottom_nav_cliente;
        }
        if (role == ROLE_TECNICO) {
            return R.menu.bottom_nav_tecnico;
        }
        return R.menu.bottom_nav_admin;
    }

    private int menuOfDrawer(int role) {
        if (role == ROLE_CLIENTE) {
            return R.menu.drawer_cliente;
        }
        if (role == ROLE_TECNICO) {
            return R.menu.drawer_tecnico;
        }
        return R.menu.drawer_admin;
    }

    // BottomNav overlay: reserva espacio en NavHost para que el contenido no quede detras
    private void applyNavHostBottomPadding(View navHostView) {
        // Con el teclado abierto el bottom_nav queda tapado por el IME: reservarle
        // 80dp dejaba una banda vacia entre el ultimo campo y el teclado.
        int base = (lastImeExtraBottom == 0 && bottomNav != null
                && bottomNav.getVisibility() == View.VISIBLE)
                ? getResources().getDimensionPixelSize(R.dimen.pits360_bottom_nav_height)
                : 0;
        navHostView.setPadding(0, 0, 0, base + lastImeExtraBottom);
    }

    private void setBottomNavVisible(boolean visible) {
        bottomNav.setVisibility(visible ? View.VISIBLE : View.GONE);
        View navHostView = findViewById(R.id.nav_host_fragment);
        applyNavHostBottomPadding(navHostView);
    }

    public NavController getNavController() {
        return navController;
    }

    public BottomNavigationView getBottomNav() {
        return bottomNav;
    }
}
