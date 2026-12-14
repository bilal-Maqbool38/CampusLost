package com.example.repositories;

import android.content.Context;

import com.example.R;
import com.example.database.DatabaseHelper;
import com.example.models.CampusItem;
import com.example.models.ItemCategory;
import com.example.models.RecoveryRequest;
import com.example.services.SyncScheduler;

import java.util.ArrayList;
import java.util.List;

/**
 * Offline-first SQLite repository for CampusLostFound items, categories, and recovery requests.
 * Queues local writes with pending sync statuses and triggers WorkManager background sync.
 */
public class CampusDataSource {

    public static final String CATEGORY_ALL = "All";

    private static CampusDataSource instance;
    private Context appContext;
    private DatabaseHelper dbHelper;

    private CampusDataSource(Context context) {
        if (context != null) {
            this.appContext = context.getApplicationContext();
            this.dbHelper = DatabaseHelper.getInstance(this.appContext);
        }
    }

    public static synchronized void init(Context context) {
        if (instance == null) {
            instance = new CampusDataSource(context);
        } else if (instance.dbHelper == null && context != null) {
            instance.appContext = context.getApplicationContext();
            instance.dbHelper = DatabaseHelper.getInstance(instance.appContext);
        }
    }

    public static synchronized CampusDataSource getInstance() {
        if (instance == null) {
            throw new IllegalStateException("CampusDataSource must be initialized in CampusLostFoundApp");
        }
        return instance;
    }

    public DatabaseHelper getDatabaseHelper() {
        return dbHelper;
    }

    public List<ItemCategory> getCategories() {
        return dbHelper.getAllCategories();
    }

    public List<String> getEditableCategoryNames() {
        List<String> names = new ArrayList<>();
        for (ItemCategory cat : getCategories()) {
            if (!CATEGORY_ALL.equals(cat.getName())) {
                names.add(cat.getName());
            }
        }
        return names;
    }

    public int getCategoryIconRes(String categoryName) {
        if (categoryName != null) {
            for (ItemCategory cat : getCategories()) {
                if (cat.getName().equalsIgnoreCase(categoryName)) {
                    return cat.getIconRes();
                }
            }
        }
        return R.drawable.ic_category_other;
    }

    public List<CampusItem> getAllItems() {
        return dbHelper.queryItems(null, null, null, null);
    }

    public List<CampusItem> getLostItems() {
        return dbHelper.queryItems(CampusItem.TYPE_LOST, null, null, null);
    }

    public List<CampusItem> getFoundItems() {
        return dbHelper.queryItems(CampusItem.TYPE_FOUND, null, null, null);
    }

    public List<CampusItem> getMyReports(String userId) {
        if (userId == null || userId.isEmpty()) return new ArrayList<>();
        return dbHelper.queryItems(null, userId, null, null);
    }

    public int getRecoveredCount() {
        return dbHelper.countRecoveredItems();
    }

    public CampusItem findById(String itemId) {
        return dbHelper.getItemById(itemId);
    }

    public List<CampusItem> filterItems(List<CampusItem> source, String query, String category) {
        List<CampusItem> filtered = new ArrayList<>();
        String q = query == null ? "" : query.trim().toLowerCase(java.util.Locale.US);
        boolean filterCat = category != null && !category.isEmpty() && !CATEGORY_ALL.equalsIgnoreCase(category);

        for (CampusItem item : source) {
            if (filterCat && !item.getCategory().equalsIgnoreCase(category)) {
                continue;
            }
            if (!q.isEmpty()) {
                String haystack = (item.getTitle() + " " + item.getDescription() + " "
                        + item.getLocation() + " " + item.getCategory()).toLowerCase(java.util.Locale.US);
                if (!haystack.contains(q)) {
                    continue;
                }
            }
            filtered.add(item);
        }
        return filtered;
    }

    /**
     * Filters campus items by query, category, and status (OPEN / RECOVERED / ALL),
     * then sorts chronologically by report date.
     */
    public List<CampusItem> filterAndSortItems(
            List<CampusItem> source,
            String query,
            String category,
            String statusFilter,
            boolean newestFirst
    ) {
        List<CampusItem> base = filterItems(source, query, category);
        List<CampusItem> result = new ArrayList<>();
        boolean applyStatus = statusFilter != null
                && !statusFilter.isEmpty()
                && !"ALL".equalsIgnoreCase(statusFilter);
        for (CampusItem item : base) {
            if (applyStatus && !statusFilter.equalsIgnoreCase(item.getStatus())) {
                continue;
            }
            result.add(item);
        }
        result.sort((a, b) -> {
            String da = a.getDate() != null ? a.getDate() : "";
            String db = b.getDate() != null ? b.getDate() : "";
            return newestFirst ? db.compareTo(da) : da.compareTo(db);
        });
        return result;
    }

    public CampusItem addItem(CampusItem item) {
        item.setSynced(false);
        dbHelper.insertOrUpdateItem(item, DatabaseHelper.SYNC_PENDING_CREATE);
        enqueueSyncSafely();
        return item;
    }

    public boolean updateItem(CampusItem updated) {
        updated.setSynced(false);
        String currentSync = dbHelper.getItemSyncStatus(updated.getItemId());
        String nextSync = DatabaseHelper.SYNC_PENDING_CREATE.equals(currentSync)
                ? DatabaseHelper.SYNC_PENDING_CREATE
                : DatabaseHelper.SYNC_PENDING_UPDATE;
        boolean ok = dbHelper.updateItem(updated, nextSync);
        if (ok) enqueueSyncSafely();
        return ok;
    }

    public boolean markAsRecovered(String itemId) {
        String currentSync = dbHelper.getItemSyncStatus(itemId);
        String nextSync = DatabaseHelper.SYNC_PENDING_CREATE.equals(currentSync)
                ? DatabaseHelper.SYNC_PENDING_CREATE
                : DatabaseHelper.SYNC_PENDING_UPDATE;
        boolean ok = dbHelper.markItemRecovered(itemId, nextSync);
        if (ok) enqueueSyncSafely();
        return ok;
    }

    public boolean deleteItem(String itemId) {
        String currentSync = dbHelper.getItemSyncStatus(itemId);
        boolean ok;
        if (DatabaseHelper.SYNC_PENDING_CREATE.equals(currentSync)) {
            ok = dbHelper.deleteItemPermanently(itemId);
        } else {
            ok = dbHelper.markItemPendingDelete(itemId);
        }
        if (ok) enqueueSyncSafely();
        return ok;
    }

    public RecoveryRequest submitRecoveryRequest(String itemId, String requesterId, String requesterName, String message) {
        return dbHelper.insertRecoveryRequest(itemId, requesterId, requesterName, message);
    }

    public List<RecoveryRequest> getRequestsForItem(String itemId) {
        return dbHelper.getRecoveryRequestsForItem(itemId);
    }

    private void enqueueSyncSafely() {
        try {
            if (appContext != null) {
                SyncScheduler.scheduleImmediateSync(appContext);
            }
        } catch (IllegalStateException ignored) {
            // WorkManager may not be initialized in isolated unit test environments
        }
    }
}
