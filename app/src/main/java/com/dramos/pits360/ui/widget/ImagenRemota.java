package com.dramos.pits360.ui.widget;

import android.animation.ValueAnimator;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.dramos.pits360.R;
import com.dramos.pits360.data.util.CloudinaryUrls;

import coil.Coil;
import coil.request.ErrorResult;
import coil.request.ImageRequest;
import coil.request.SuccessResult;

/**
 * Carga una foto remota con Coil: skeleton animado mientras llega, fallback si
 * falla o si no hay url. Seguro con url null/vacia.
 */
public final class ImagenRemota {

    private ImagenRemota() {}

    public static void cargar(@Nullable ImageView view, @Nullable String url,
                              @DrawableRes int fallbackRes) {
        if (view == null) {
            return;
        }
        detenerSkeleton(view);
        if (url == null || url.trim().isEmpty()) {
            view.setImageResource(fallbackRes);
            return;
        }
        Skeleton skeleton = new Skeleton(view);
        view.setTag(skeleton);
        skeleton.start();
        ImageRequest request = new ImageRequest.Builder(view.getContext())
                .data(url)
                .placeholder(R.drawable.bg_skeleton)
                .error(fallbackRes)
                .crossfade(true)
                .target(view)
                .listener(new ImageRequest.Listener() {
                    @Override
                    public void onStart(@NonNull ImageRequest request) {
                    }

                    @Override
                    public void onSuccess(@NonNull ImageRequest request, @NonNull SuccessResult result) {
                        skeleton.stop();
                    }

                    @Override
                    public void onError(@NonNull ImageRequest request, @NonNull ErrorResult result) {
                        skeleton.stop();
                    }

                    @Override
                    public void onCancel(@NonNull ImageRequest request) {
                        skeleton.stop();
                    }
                })
                .build();
        Coil.imageLoader(view.getContext()).enqueue(request);
    }

    /**
     * Avatar sobre las iniciales: la imagen tapa el TextView del fallback cuando carga.
     * Sin placeholder ni error, si la url falta o falla quedan las iniciales visibles.
     */
    public static void cargarAvatar(@Nullable ImageView view, @Nullable String url) {
        cargarAvatar(view, url, null, null);
    }

    /**
     * Avatar con fallback explicito: oculta las iniciales si hay url y las vuelve a
     * mostrar si la descarga falla. El TextView hereda su texto de {@code iniciales}.
     */
    public static void cargarAvatar(@Nullable ImageView view, @Nullable String url,
                                    @Nullable TextView tvFallback, @Nullable String iniciales) {
        if (view == null) {
            return;
        }
        view.setImageDrawable(null);
        if (url == null || url.trim().isEmpty()) {
            if (tvFallback != null) {
                tvFallback.setText(iniciales != null ? iniciales : "—");
                tvFallback.setVisibility(View.VISIBLE);
            }
            return;
        }
        if (tvFallback != null) {
            tvFallback.setVisibility(View.GONE);
        }
        Coil.imageLoader(view.getContext()).enqueue(new ImageRequest.Builder(view.getContext())
                .data(CloudinaryUrls.paraLista(url))
                .crossfade(true)
                .target(view)
                .listener(new ImageRequest.Listener() {
                    @Override
                    public void onStart(@NonNull ImageRequest request) {
                    }

                    @Override
                    public void onSuccess(@NonNull ImageRequest request, @NonNull SuccessResult result) {
                    }

                    @Override
                    public void onError(@NonNull ImageRequest request, @NonNull ErrorResult result) {
                        view.setImageDrawable(null);
                        if (tvFallback != null) {
                            tvFallback.setText(iniciales != null ? iniciales : "—");
                            tvFallback.setVisibility(View.VISIBLE);
                        }
                    }

                    @Override
                    public void onCancel(@NonNull ImageRequest request) {
                    }
                })
                .build());
    }

    private static void detenerSkeleton(ImageView view) {
        Object tag = view.getTag();
        if (tag instanceof Skeleton) {
            ((Skeleton) tag).stop();
        }
    }

    /** Opacidad 0.4 -> 1.0 en bucle; se detiene al cargar o al desadjuntar la vista. */
    private static final class Skeleton implements View.OnAttachStateChangeListener {
        private final ImageView view;
        private final ValueAnimator animator;

        Skeleton(ImageView view) {
            this.view = view;
            animator = ValueAnimator.ofFloat(0.4f, 1f);
            animator.setDuration(900L);
            animator.setRepeatCount(ValueAnimator.INFINITE);
            animator.setRepeatMode(ValueAnimator.REVERSE);
            animator.addUpdateListener(a -> view.setAlpha((float) a.getAnimatedValue()));
        }

        void start() {
            view.addOnAttachStateChangeListener(this);
            animator.start();
        }

        void stop() {
            animator.cancel();
            view.removeOnAttachStateChangeListener(this);
            // Un request viejo puede terminar sobre un skeleton nuevo: no lo pisa.
            if (view.getTag() == this) {
                view.setTag(null);
                view.setAlpha(1f);
            }
        }

        @Override
        public void onViewAttachedToWindow(View v) {
        }

        @Override
        public void onViewDetachedFromWindow(View v) {
            stop();
        }
    }
}
