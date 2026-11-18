package com.dramos.pits360.ui;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.fragment.app.Fragment;

import com.dramos.pits360.data.AdjuntoRepository;
import com.dramos.pits360.data.AdjuntoRepositoryImpl;
import com.dramos.pits360.data.Callback;
import com.dramos.pits360.data.FotoLocalStore;
import com.dramos.pits360.data.UsuarioRepository;
import com.dramos.pits360.data.UsuarioRepositoryImpl;
import com.dramos.pits360.data.api.TokenStore;
import com.dramos.pits360.data.api.dto.AdjuntoDto;
import com.dramos.pits360.data.api.dto.PerfilRequest;
import com.dramos.pits360.data.sync.SyncRepository;
import com.dramos.pits360.model.User;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Foto del perfil propio (cualquier rol): copia local, subida y pintado del avatar.
 * Reutiliza PUT /api/perfil y la subida de adjuntos del perfil de cliente;
 * las pantallas solo aportan su ImageView/TextView y un Runnable de repintado.
 */
public final class PerfilEditor {

    /** Categoria existente del backend: el servidor solo valida las conocidas. */
    private static final String CATEGORIA_FOTO = "CLIENTE_PERFIL";

    private static final ExecutorService IO = Executors.newSingleThreadExecutor();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    /** Tope del avatar remoto: una foto de perfil nunca pesa mas. */
    private static final int MAX_AVATAR_BYTES = 6 * 1024 * 1024;
    /** Lado mayor al decodificar el avatar: mas pixeles no se ven en el ImageView. */
    private static final int AVATAR_LADO_MAX = 512;

    private PerfilEditor() {}

    public interface OnCambio {
        void onCambio();
    }

    // Foto ------------------------------------------------------------------

    /**
     * Copia la foto elegida a disco, la sube como adjunto y guarda la URL en el
     * perfil. Sin red queda solo la ruta local (el repintado la lee del disco).
     */
    public static void subirFoto(Fragment fragment, Uri uri, OnCambio onCambio) {
        if (!fragment.isAdded() || uri == null) return;
        Context app = fragment.requireContext().getApplicationContext();
        TokenStore tokenStore = new TokenStore(app);

        IO.execute(() -> {
            String ruta = FotoLocalStore.guardar(app, uri);
            if (ruta == null) {
                MAIN.post(() -> toast(fragment, "No se pudo copiar la foto"));
                return;
            }
            if (!SyncRepository.getInstance(app).isOnline()) {
                guardarFotoLocal(tokenStore, ruta);
                MAIN.post(() -> {
                    toast(fragment, "Sin conexión: la foto se guardó localmente");
                    if (onCambio != null) onCambio.onCambio();
                });
                return;
            }
            AdjuntoRepository adjuntos = new AdjuntoRepositoryImpl(app);
            adjuntos.subirAdjunto(uri, CATEGORIA_FOTO, null, null, null,
                    new Callback<AdjuntoDto>() {
                        @Override
                        public void onSuccess(AdjuntoDto result) {
                            String url = result != null ? result.url : null;
                            if (url == null || url.isEmpty()) {
                                guardarFotoLocal(tokenStore, ruta);
                                MAIN.post(() -> {
                                    toast(fragment, "La foto se guardó localmente");
                                    if (onCambio != null) onCambio.onCambio();
                                });
                                return;
                            }
                            guardarFotoRemota(fragment, tokenStore, url, onCambio);
                        }

                        @Override
                        public void onError(String message) {
                            // La copia local ya existe: la foto no se pierde.
                            guardarFotoLocal(tokenStore, ruta);
                            MAIN.post(() -> {
                                toast(fragment, "No se pudo subir la foto: " + message);
                                if (onCambio != null) onCambio.onCambio();
                            });
                        }
                    });
        });
    }

    /** Envia la URL remota al perfil y avisa al fragment. */
    private static void guardarFotoRemota(Fragment fragment, TokenStore tokenStore,
                                          String url, OnCambio onCambio) {
        Context app = fragment.requireContext().getApplicationContext();
        new UsuarioRepositoryImpl(app).actualizarPerfil(
                new PerfilRequest(tokenStore.getUserNombre(), tokenStore.getUserTelefono(),
                        tokenStore.getUserCiudad(), tokenStore.getUserEmail(), url, null, null),
                new Callback<User>() {
                    @Override
                    public void onSuccess(User result) {
                        tokenStore.saveProfile(tokenStore.getUserId(), tokenStore.getUserNombre(),
                                tokenStore.getUserEmail(), tokenStore.getUserRol(), url);
                        MAIN.post(() -> {
                            toast(fragment, "Foto de perfil actualizada");
                            if (onCambio != null) onCambio.onCambio();
                        });
                    }

                    @Override
                    public void onError(String message) {
                        guardarFotoLocal(tokenStore, url);
                        MAIN.post(() -> {
                            toast(fragment, "No se pudo actualizar la foto: " + message);
                            if (onCambio != null) onCambio.onCambio();
                        });
                    }
                });
    }

    private static void guardarFotoLocal(TokenStore tokenStore, String ruta) {
        tokenStore.saveProfile(tokenStore.getUserId(), tokenStore.getUserNombre(),
                tokenStore.getUserEmail(), tokenStore.getUserRol(), ruta);
    }

    /** Pinta la foto del perfil: ruta local del disco o URL remota. Sin foto: iniciales. */
    public static void pintarAvatar(ImageView ivAvatar, TextView tvIniciales,
                                    String foto, String nombre) {
        if (ivAvatar == null || tvIniciales == null) return;
        if (foto == null || foto.isEmpty()) {
            ivAvatar.setImageDrawable(null);
            tvIniciales.setText(iniciales(nombre));
            tvIniciales.setVisibility(TextView.VISIBLE);
            return;
        }
        IO.execute(() -> {
            Bitmap bmp = null;
            try {
                if (foto.startsWith("http")) {
                    bmp = leerRemota(foto);
                } else {
                    bmp = FotoLocalStore.leer(foto);
                }
            } catch (Exception e) {
                // Sin imagen: se conservan las iniciales.
            }
            Bitmap resultado = bmp;
            MAIN.post(() -> {
                if (ivAvatar.getParent() == null) return;
                if (resultado == null) {
                    ivAvatar.setImageDrawable(null);
                    tvIniciales.setText(iniciales(nombre));
                    tvIniciales.setVisibility(TextView.VISIBLE);
                    return;
                }
                ivAvatar.setImageBitmap(resultado);
                tvIniciales.setVisibility(TextView.GONE);
            });
        });
    }

    /** Avatar remoto con timeout y tope de tamano; corre siempre fuera del hilo principal. */
    private static Bitmap leerRemota(String url) throws IOException {
        HttpURLConnection conn = (HttpURLConnection) URI.create(url).toURL().openConnection();
        try {
            conn.setConnectTimeout(5000);
            conn.setReadTimeout(10000);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            try (InputStream in = conn.getInputStream()) {
                int n;
                while ((n = in.read(buf)) != -1) {
                    if (out.size() + n > MAX_AVATAR_BYTES) return null;
                    out.write(buf, 0, n);
                }
            }
            byte[] datos = out.toByteArray();
            // shortcut: decodifica con inSampleSize en vez de ImageOptimizer (que trabaja con Uri local); basta para un avatar de 512px.
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeByteArray(datos, 0, datos.length, bounds);
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null;
            BitmapFactory.Options opciones = new BitmapFactory.Options();
            opciones.inSampleSize = muestra(bounds.outWidth, bounds.outHeight);
            return BitmapFactory.decodeByteArray(datos, 0, datos.length, opciones);
        } finally {
            conn.disconnect();
        }
    }

    /** Potencia de 2 que deja el lado mayor cerca de AVATAR_LADO_MAX. */
    private static int muestra(int ancho, int alto) {
        int mayor = Math.max(ancho, alto);
        int muestra = 1;
        while (mayor / (muestra * 2) >= AVATAR_LADO_MAX) {
            muestra *= 2;
        }
        return muestra;
    }

    /** Iniciales del nombre (texto de respaldo del avatar). */    public static String iniciales(String nombre) {
        if (nombre == null || nombre.trim().isEmpty()) return "?";
        String[] partes = nombre.trim().split("\\s+");
        if (partes.length == 1) {
            return partes[0].substring(0, Math.min(2, partes[0].length()))
                    .toUpperCase(Locale.ROOT);
        }
        return ("" + partes[0].charAt(0) + partes[partes.length - 1].charAt(0))
                .toUpperCase(Locale.ROOT);
    }

    // Helpers ---------------------------------------------------------------

    private static void toast(Fragment fragment, String mensaje) {
        if (!fragment.isAdded()) return;
        Toast.makeText(fragment.requireContext(), mensaje, Toast.LENGTH_SHORT).show();
    }
}
