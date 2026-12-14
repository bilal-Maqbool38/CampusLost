package com.example.repositories;

import android.content.Context;

import com.example.database.DatabaseHelper;
import com.example.models.CampusItem;
import com.example.preferences.SessionManager;
import com.example.utils.NetworkUtils;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Coordinates offline-first SQLite operations with cloud/remote synchronization.
 * Uploads pending creates, updates, and deletes when connectivity is available,
 * prevents duplicate item_ids, and records sync timestamps in SessionManager.
 */
public class SyncRepository {

    public interface RemoteSyncDelegate {
        boolean pushCreateOrUpdate(CampusItem item);
        boolean pushDelete(String itemId);
        List<CampusItem> pullRemoteItems();
    }

    public static class SyncResult {
        public final boolean success;
        public final int syncedCount;
        public final String message;

        public SyncResult(boolean success, int syncedCount, String message) {
            this.success = success;
            this.syncedCount = syncedCount;
            this.message = message;
        }
    }

    private static RemoteSyncDelegate remoteDelegate;

    private final Context context;
    private final DatabaseHelper dbHelper;
    private final SessionManager sessionManager;

    public SyncRepository(Context context) {
        this.context = context.getApplicationContext();
        this.dbHelper = DatabaseHelper.getInstance(this.context);
        this.sessionManager = new SessionManager(this.context);
    }

    public static void setRemoteDelegate(RemoteSyncDelegate delegate) {
        remoteDelegate = delegate;
    }

    public int getPendingSyncCount() {
        return dbHelper.getPendingSyncItems().size();
    }

    public SyncResult synchronizeNow() {
        if (!NetworkUtils.isOnline(context)) {
            return new SyncResult(false, 0, "Offline");
        }

        List<CampusItem> pending = dbHelper.getPendingSyncItems();
        int syncedCount = 0;

        for (CampusItem item : pending) {
            String status = dbHelper.getItemSyncStatus(item.getItemId());
            if (DatabaseHelper.SYNC_PENDING_DELETE.equals(status)) {
                boolean remoteOk = remoteDelegate == null || remoteDelegate.pushDelete(item.getItemId());
                if (remoteOk) {
                    dbHelper.deleteItemPermanently(item.getItemId());
                    syncedCount++;
                }
            } else {
                boolean remoteOk = remoteDelegate == null || remoteDelegate.pushCreateOrUpdate(item);
                if (remoteOk) {
                    dbHelper.updateItemSyncStatus(item.getItemId(), DatabaseHelper.SYNC_SYNCED);
                    syncedCount++;
                }
            }
        }

        if (remoteDelegate != null) {
            List<CampusItem> remoteItems = remoteDelegate.pullRemoteItems();
            if (remoteItems != null) {
                for (CampusItem remote : remoteItems) {
                    // Only overwrite if there is no unpushed local edit for this item_id
                    String localSyncStatus = dbHelper.getItemSyncStatus(remote.getItemId());
                    if (DatabaseHelper.SYNC_SYNCED.equals(localSyncStatus)) {
                        dbHelper.insertOrUpdateItem(remote, DatabaseHelper.SYNC_SYNCED);
                    }
                }
            }
        }

        String formattedTime = new SimpleDateFormat("MMM dd, HH:mm", Locale.US).format(new Date());
        sessionManager.setLastSyncTime(formattedTime);

        return new SyncResult(true, syncedCount, "Synced");
    }
}
