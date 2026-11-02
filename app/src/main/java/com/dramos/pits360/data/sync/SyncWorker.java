package com.dramos.pits360.data.sync;

import android.content.Context;

import com.dramos.pits360.data.api.TokenStore;

import androidx.annotation.NonNull;
import androidx.work.Constraints;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.ExistingWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.OneTimeWorkRequest;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import java.util.concurrent.TimeUnit;

public class SyncWorker extends Worker {

    public static final String WORK_NAME = "pits360_sync";

    public SyncWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    @NonNull
    @Override
    public Result doWork() {
        if (new TokenStore(getApplicationContext()).getToken() == null) {
            return Result.success();
        }
        SyncRepository repository = SyncRepository.getInstance(getApplicationContext());
        // Push antes del pull: lo local se sube primero y el pull ya trae el estado final.
        // doWork corre en el hilo del worker: Room y HTTP bloqueante son seguros aqui.
        repository.pushPendingChanges();
        repository.syncAll();
        if (repository.contarPendientes() > 0) {
            // Quedan cambios sin subir (servidor caido): se reintenta.
            return Result.retry();
        }
        SyncStatus.State state = repository.getSyncStatus().getCurrent();
        if (state == SyncStatus.State.ERROR) {
            return Result.retry();
        }
        return Result.success();
    }

    /**
     * Agenda la sincronizacion periodica (cada 15 min, con red).
     * 15 min es el minimo de WorkManager; al recuperar red dispara {@link #runNow}.
     * Se llama una vez desde MainActivity.
     */
    public static void schedule(Context context) {
        Constraints constraints = new Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build();

        PeriodicWorkRequest request = new PeriodicWorkRequest.Builder(
                        SyncWorker.class, 15, TimeUnit.MINUTES)
                .setConstraints(constraints)
                .build();

        WorkManager.getInstance(context.getApplicationContext())
                .enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request);
    }

    /**
     * Dispara la sincronizacion ahora (al arrancar o al recuperar red).
     * WorkManager no admite periodos menores a 15 min, asi que el periodico queda en
     * 15 min y estos disparos inmediatos cubren el caso "vuelve la red".
     */
    public static void runNow(Context context) {
        Constraints constraints = new Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build();

        OneTimeWorkRequest request = new OneTimeWorkRequest.Builder(SyncWorker.class)
                .setConstraints(constraints)
                .build();

        WorkManager.getInstance(context.getApplicationContext())
                .enqueueUniqueWork(WORK_NAME + "_now", ExistingWorkPolicy.KEEP, request);
    }

    /** Cancela la sincronizacion periodica: se llama en los puntos de logout. */
    public static void cancel(Context context) {
        WorkManager.getInstance(context.getApplicationContext())
                .cancelUniqueWork(WORK_NAME);
    }
}
