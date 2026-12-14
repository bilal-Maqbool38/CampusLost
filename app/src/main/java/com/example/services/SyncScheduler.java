package com.example.services;

import android.content.Context;

import androidx.work.Constraints;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.ExistingWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.OneTimeWorkRequest;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;

import java.util.concurrent.TimeUnit;

/**
 * Schedules constrained WorkManager background synchronization jobs.
 */
public final class SyncScheduler {

    private static final String WORK_IMMEDIATE_SYNC = "campus_immediate_sync";
    private static final String WORK_PERIODIC_SYNC = "campus_periodic_sync";

    private SyncScheduler() {
    }

    public static void scheduleImmediateSync(Context context) {
        if (context == null) return;
        Constraints constraints = new Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build();

        OneTimeWorkRequest request = new OneTimeWorkRequest.Builder(SyncWorker.class)
                .setConstraints(constraints)
                .build();

        WorkManager.getInstance(context.getApplicationContext())
                .enqueueUniqueWork(WORK_IMMEDIATE_SYNC, ExistingWorkPolicy.REPLACE, request);
    }

    public static void schedulePeriodicSync(Context context) {
        if (context == null) return;
        Constraints constraints = new Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build();

        PeriodicWorkRequest periodicRequest = new PeriodicWorkRequest.Builder(
                SyncWorker.class, 15, TimeUnit.MINUTES)
                .setConstraints(constraints)
                .build();

        WorkManager.getInstance(context.getApplicationContext())
                .enqueueUniquePeriodicWork(
                        WORK_PERIODIC_SYNC,
                        ExistingPeriodicWorkPolicy.KEEP,
                        periodicRequest
                );
    }
}
