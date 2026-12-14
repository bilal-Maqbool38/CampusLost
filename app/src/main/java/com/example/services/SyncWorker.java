package com.example.services;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.example.repositories.SyncRepository;
import com.example.utils.NotificationHelper;

/**
 * WorkManager Worker that synchronizes pending offline SQLite changes
 * once network connectivity is available.
 */
public class SyncWorker extends Worker {

    public SyncWorker(@NonNull Context context, @NonNull WorkerParameters workerParams) {
        super(context, workerParams);
    }

    @NonNull
    @Override
    public Result doWork() {
        SyncRepository syncRepository = new SyncRepository(getApplicationContext());
        SyncRepository.SyncResult result = syncRepository.synchronizeNow();
        if (result.success) {
            if (result.syncedCount > 0) {
                NotificationHelper.notifySyncCompleted(getApplicationContext(), result.syncedCount);
            }
            return Result.success();
        }
        return Result.retry();
    }
}
