package com.example;

import android.app.Application;

import com.example.preferences.SessionManager;
import com.example.repositories.CampusDataSource;
import com.example.repositories.ItemRepository;
import com.example.repositories.SyncRepository;
import com.example.services.SyncScheduler;
import com.example.utils.NotificationHelper;

/**
 * Application entry point initializing theme preference, SQLite persistence,
 * Retrofit sync delegate, notification channels, and periodic WorkManager background synchronization.
 */
public class CampusLostFoundApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        new SessionManager(this).applySavedTheme();
        NotificationHelper.createNotificationChannels(this);
        CampusDataSource.init(this);
        SyncRepository.setRemoteDelegate(new ItemRepository(this));
        try {
            SyncScheduler.schedulePeriodicSync(this);
        } catch (IllegalStateException ignored) {
            // Safe guard for isolated test runners
        }
    }
}
