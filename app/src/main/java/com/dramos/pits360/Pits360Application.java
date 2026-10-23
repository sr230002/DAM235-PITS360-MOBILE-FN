package com.dramos.pits360;

import android.app.Application;

import androidx.annotation.NonNull;

import java.io.File;

import coil.ImageLoader;
import coil.ImageLoaderFactory;
import coil.disk.DiskCache;
import coil.memory.MemoryCache;

/** Registra un ImageLoader unico: memoria + disco compartidos entre lista y detalle. */
public class Pits360Application extends Application implements ImageLoaderFactory {

    private static final long DISCO_IMAGENES_BYTES = 100L * 1024 * 1024;

    @NonNull
    @Override
    public ImageLoader newImageLoader() {
        return new ImageLoader.Builder(this)
                .memoryCache(new MemoryCache.Builder(this).maxSizePercent(0.25).build())
                .diskCache(new DiskCache.Builder()
                        .directory(new File(getCacheDir(), "image_cache"))
                        .maxSizeBytes(DISCO_IMAGENES_BYTES)
                        .build())
                .crossfade(true)
                .build();
    }
}
