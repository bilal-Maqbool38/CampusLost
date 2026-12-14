package com.example.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteException;
import android.database.sqlite.SQLiteOpenHelper;
import android.text.TextUtils;
import android.util.Log;

import com.example.R;
import com.example.models.CampusItem;
import com.example.models.ItemCategory;
import com.example.models.RecoveryRequest;
import com.example.models.User;
import com.example.utils.PasswordUtils;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * SQLiteOpenHelper managing local persistent storage for CampusLostFound.
 * Tables: Users, Items, RecoveryRequests, Categories.
 * All queries are parameterized to prevent SQL injection.
 */
public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String TAG = "DatabaseHelper";
    public static final String DATABASE_NAME = "campus_lost_found.db";
    public static final int DATABASE_VERSION = 1;

    // Table Names
    public static final String TABLE_USERS = "Users";
    public static final String TABLE_ITEMS = "Items";
    public static final String TABLE_RECOVERY_REQUESTS = "RecoveryRequests";
    public static final String TABLE_CATEGORIES = "Categories";

    // Users Columns
    public static final String COL_USER_ID = "user_id";
    public static final String COL_USER_NAME = "name";
    public static final String COL_USER_EMAIL = "email";
    public static final String COL_PASSWORD_HASH = "password_hash";
    public static final String COL_STUDENT_ID = "student_id";
    public static final String COL_CREATED_AT = "created_at";

    // Items Columns
    public static final String COL_ITEM_ID = "item_id";
    public static final String COL_ITEM_TITLE = "title";
    public static final String COL_ITEM_DESCRIPTION = "description";
    public static final String COL_ITEM_CATEGORY = "category";
    public static final String COL_ITEM_TYPE = "item_type";
    public static final String COL_ITEM_LOCATION = "location";
    public static final String COL_ITEM_IMAGE_PATH = "image_path";
    public static final String COL_ITEM_DATE = "date";
    public static final String COL_ITEM_STATUS = "status";
    public static final String COL_ITEM_REPORTER_NAME = "reporter_name";
    public static final String COL_ITEM_REPORTER_EMAIL = "reporter_email";
    public static final String COL_ITEM_LAT = "latitude";
    public static final String COL_ITEM_LNG = "longitude";
    public static final String COL_SYNC_STATUS = "sync_status";
    public static final String COL_UPDATED_AT = "updated_at";

    public static final String SYNC_SYNCED = "SYNCED";
    public static final String SYNC_PENDING_CREATE = "PENDING_CREATE";
    public static final String SYNC_PENDING_UPDATE = "PENDING_UPDATE";
    public static final String SYNC_PENDING_DELETE = "PENDING_DELETE";

    // RecoveryRequests Columns
    public static final String COL_REQUEST_ID = "request_id";
    public static final String COL_REQUESTER_ID = "requester_id";
    public static final String COL_REQUESTER_NAME = "requester_name";
    public static final String COL_REQUEST_MESSAGE = "message";
    public static final String COL_REQUEST_STATUS = "request_status";

    // Categories Columns
    public static final String COL_CATEGORY_ID = "category_id";
    public static final String COL_CATEGORY_NAME = "category_name";
    public static final String COL_CATEGORY_ICON = "icon";

    private static DatabaseHelper instance;

    public static synchronized DatabaseHelper getInstance(Context context) {
        if (instance == null) {
            instance = new DatabaseHelper(context.getApplicationContext());
        }
        return instance;
    }

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String createUsersTable = "CREATE TABLE " + TABLE_USERS + " ("
                + COL_USER_ID + " TEXT PRIMARY KEY, "
                + COL_USER_NAME + " TEXT NOT NULL, "
                + COL_USER_EMAIL + " TEXT NOT NULL UNIQUE, "
                + COL_PASSWORD_HASH + " TEXT NOT NULL, "
                + COL_STUDENT_ID + " TEXT, "
                + COL_CREATED_AT + " TEXT NOT NULL"
                + ")";

        String createItemsTable = "CREATE TABLE " + TABLE_ITEMS + " ("
                + COL_ITEM_ID + " TEXT PRIMARY KEY, "
                + COL_ITEM_TITLE + " TEXT NOT NULL, "
                + COL_ITEM_DESCRIPTION + " TEXT NOT NULL, "
                + COL_ITEM_CATEGORY + " TEXT NOT NULL, "
                + COL_ITEM_TYPE + " TEXT NOT NULL CHECK(" + COL_ITEM_TYPE + " IN ('LOST','FOUND')), "
                + COL_ITEM_LOCATION + " TEXT NOT NULL, "
                + COL_ITEM_IMAGE_PATH + " TEXT, "
                + COL_ITEM_DATE + " TEXT NOT NULL, "
                + COL_ITEM_STATUS + " TEXT NOT NULL DEFAULT 'OPEN', "
                + COL_USER_ID + " TEXT NOT NULL, "
                + COL_ITEM_REPORTER_NAME + " TEXT, "
                + COL_ITEM_REPORTER_EMAIL + " TEXT, "
                + COL_ITEM_LAT + " REAL DEFAULT 37.4275, "
                + COL_ITEM_LNG + " REAL DEFAULT -122.1697, "
                + COL_SYNC_STATUS + " TEXT NOT NULL DEFAULT '" + SYNC_SYNCED + "', "
                + COL_UPDATED_AT + " INTEGER DEFAULT 0"
                + ")";

        String createRecoveryTable = "CREATE TABLE " + TABLE_RECOVERY_REQUESTS + " ("
                + COL_REQUEST_ID + " TEXT PRIMARY KEY, "
                + COL_ITEM_ID + " TEXT NOT NULL, "
                + COL_REQUESTER_ID + " TEXT NOT NULL, "
                + COL_REQUESTER_NAME + " TEXT, "
                + COL_REQUEST_MESSAGE + " TEXT NOT NULL, "
                + COL_REQUEST_STATUS + " TEXT NOT NULL DEFAULT 'PENDING', "
                + COL_CREATED_AT + " TEXT NOT NULL, "
                + "FOREIGN KEY(" + COL_ITEM_ID + ") REFERENCES " + TABLE_ITEMS + "(" + COL_ITEM_ID + ") ON DELETE CASCADE"
                + ")";

        String createCategoriesTable = "CREATE TABLE " + TABLE_CATEGORIES + " ("
                + COL_CATEGORY_ID + " TEXT PRIMARY KEY, "
                + COL_CATEGORY_NAME + " TEXT NOT NULL UNIQUE, "
                + COL_CATEGORY_ICON + " TEXT NOT NULL"
                + ")";

        db.execSQL(createUsersTable);
        db.execSQL(createItemsTable);
        db.execSQL(createRecoveryTable);
        db.execSQL(createCategoriesTable);

        seedInitialData(db);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < newVersion) {
            db.execSQL("DROP TABLE IF EXISTS " + TABLE_RECOVERY_REQUESTS);
            db.execSQL("DROP TABLE IF EXISTS " + TABLE_ITEMS);
            db.execSQL("DROP TABLE IF EXISTS " + TABLE_CATEGORIES);
            db.execSQL("DROP TABLE IF EXISTS " + TABLE_USERS);
            onCreate(db);
        }
    }

    private void seedInitialData(SQLiteDatabase db) {
        // Seed Demo Student User
        ContentValues demoUser = new ContentValues();
        demoUser.put(COL_USER_ID, "usr_demo_001");
        demoUser.put(COL_USER_NAME, "Alex Morgan");
        demoUser.put(COL_USER_EMAIL, "student@campus.edu");
        demoUser.put(COL_PASSWORD_HASH, PasswordUtils.hashPassword("Campus@123"));
        demoUser.put(COL_STUDENT_ID, "CS-2026-104");
        demoUser.put(COL_CREATED_AT, "Sept 2026");
        db.insertWithOnConflict(TABLE_USERS, null, demoUser, SQLiteDatabase.CONFLICT_IGNORE);

        // Seed Categories
        String[][] cats = {
                {"cat_all", "All", "ic_reports"},
                {"cat_electronics", "Electronics", "ic_category_electronics"},
                {"cat_id", "ID & Cards", "ic_category_id_card"},
                {"cat_books", "Books & Notes", "ic_category_books"},
                {"cat_keys", "Keys & Bags", "ic_category_keys"},
                {"cat_accessories", "Accessories", "ic_category_accessories"},
                {"cat_other", "Other", "ic_category_other"}
        };
        for (String[] cat : cats) {
            ContentValues cv = new ContentValues();
            cv.put(COL_CATEGORY_ID, cat[0]);
            cv.put(COL_CATEGORY_NAME, cat[1]);
            cv.put(COL_CATEGORY_ICON, cat[2]);
            db.insertWithOnConflict(TABLE_CATEGORIES, null, cv, SQLiteDatabase.CONFLICT_IGNORE);
        }

        // Seed Sample Campus Items
        long now = System.currentTimeMillis();
        insertSeedItem(db, "itm_101", "MacBook Air USB-C Charger",
                "White 67W Apple USB-C power adapter with braided cable left near outlet row B.",
                "Electronics", CampusItem.TYPE_LOST, "Main Library - 2nd Floor Study Hall",
                "2026-12-12", CampusItem.STATUS_OPEN, "usr_demo_001", "Alex Morgan", "student@campus.edu",
                37.4279, -122.1675, now - 4000);

        insertSeedItem(db, "itm_102", "University Student ID Card",
                "Found student ID card near the North Science Lecture Hall entrance desk.",
                "ID & Cards", CampusItem.TYPE_FOUND, "Science Block - Room 204",
                "2026-12-13", CampusItem.STATUS_OPEN, "usr_other_002", "Maya Patel", "maya.p@campus.edu",
                37.4268, -122.1712, now - 2000);

        insertSeedItem(db, "itm_103", "TI-84 Plus Graphing Calculator",
                "Black TI-84 calculator with initials 'A.M.' scratched lightly on the protective slide cover.",
                "Electronics", CampusItem.TYPE_LOST, "Student Union Cafeteria",
                "2026-12-11", CampusItem.STATUS_OPEN, "usr_demo_001", "Alex Morgan", "student@campus.edu",
                37.4245, -122.1701, now - 5000);

        insertSeedItem(db, "itm_104", "Matte Black HydroFlask 32oz",
                "Insulated water bottle with a blue robotics club sticker on the side.",
                "Accessories", CampusItem.TYPE_FOUND, "Engineering Quad Benches",
                "2026-12-14", CampusItem.STATUS_OPEN, "usr_other_003", "Daniel Kim", "d.kim@campus.edu",
                37.4284, -122.1731, now - 1000);

        insertSeedItem(db, "itm_105", "Data Structures & Algorithms Textbook",
                "Hardcover algorithms textbook with yellow sticky notes in chapters 4 and 7.",
                "Books & Notes", CampusItem.TYPE_LOST, "Computer Science Lab 3B",
                "2026-12-10", CampusItem.STATUS_OPEN, "usr_other_004", "Sofia Rossi", "s.rossi@campus.edu",
                37.4292, -122.1739, now - 6000);

        insertSeedItem(db, "itm_106", "Silver Dorm Keyring & Lanyard",
                "Navy blue university lanyard holding two brass keys and a small silver flash drive.",
                "Keys & Bags", CampusItem.TYPE_FOUND, "Campus Recreation Center Lobby",
                "2026-12-09", CampusItem.STATUS_RECOVERED, "usr_demo_001", "Alex Morgan", "student@campus.edu",
                37.4252, -122.1649, now - 7000);
    }

    private void insertSeedItem(
            SQLiteDatabase db, String id, String title, String desc, String category,
            String type, String location, String date, String status, String userId,
            String reporterName, String reporterEmail, double lat, double lng, long updatedAt
    ) {
        ContentValues cv = new ContentValues();
        cv.put(COL_ITEM_ID, id);
        cv.put(COL_ITEM_TITLE, title);
        cv.put(COL_ITEM_DESCRIPTION, desc);
        cv.put(COL_ITEM_CATEGORY, category);
        cv.put(COL_ITEM_TYPE, type);
        cv.put(COL_ITEM_LOCATION, location);
        cv.put(COL_ITEM_IMAGE_PATH, "");
        cv.put(COL_ITEM_DATE, date);
        cv.put(COL_ITEM_STATUS, status);
        cv.put(COL_USER_ID, userId);
        cv.put(COL_ITEM_REPORTER_NAME, reporterName);
        cv.put(COL_ITEM_REPORTER_EMAIL, reporterEmail);
        cv.put(COL_ITEM_LAT, lat);
        cv.put(COL_ITEM_LNG, lng);
        cv.put(COL_SYNC_STATUS, SYNC_SYNCED);
        cv.put(COL_UPDATED_AT, updatedAt);
        db.insertWithOnConflict(TABLE_ITEMS, null, cv, SQLiteDatabase.CONFLICT_IGNORE);
    }

    // ==================== USERS CRUD ====================

    public boolean insertUser(User user) {
        if (user == null || TextUtils.isEmpty(user.getEmail()) || TextUtils.isEmpty(user.getPasswordHash())) {
            return false;
        }
        try {
            SQLiteDatabase db = getWritableDatabase();
            ContentValues cv = new ContentValues();
            cv.put(COL_USER_ID, user.getUserId());
            cv.put(COL_USER_NAME, user.getName());
            cv.put(COL_USER_EMAIL, user.getEmail().trim().toLowerCase(Locale.US));
            cv.put(COL_PASSWORD_HASH, user.getPasswordHash());
            cv.put(COL_STUDENT_ID, user.getStudentId());
            cv.put(COL_CREATED_AT, user.getCreatedAt());
            long rowId = db.insert(TABLE_USERS, null, cv);
            return rowId != -1;
        } catch (SQLiteException e) {
            Log.e(TAG, "Error inserting user", e);
            return false;
        }
    }

    public User getUserByEmail(String email) {
        if (TextUtils.isEmpty(email)) return null;
        String normalized = email.trim().toLowerCase(Locale.US);
        try (Cursor cursor = getReadableDatabase().query(
                TABLE_USERS,
                null,
                COL_USER_EMAIL + " = ?",
                new String[]{normalized},
                null, null, null
        )) {
            if (cursor.moveToFirst()) {
                return new User(
                        cursor.getString(cursor.getColumnIndexOrThrow(COL_USER_ID)),
                        cursor.getString(cursor.getColumnIndexOrThrow(COL_USER_NAME)),
                        cursor.getString(cursor.getColumnIndexOrThrow(COL_USER_EMAIL)),
                        cursor.getString(cursor.getColumnIndexOrThrow(COL_PASSWORD_HASH)),
                        cursor.getString(cursor.getColumnIndexOrThrow(COL_STUDENT_ID)),
                        cursor.getString(cursor.getColumnIndexOrThrow(COL_CREATED_AT))
                );
            }
        } catch (SQLiteException e) {
            Log.e(TAG, "Error querying user by email", e);
        }
        return null;
    }

    public boolean updateUserPassword(String email, String newPasswordHash) {
        if (TextUtils.isEmpty(email) || TextUtils.isEmpty(newPasswordHash)) return false;
        try {
            ContentValues cv = new ContentValues();
            cv.put(COL_PASSWORD_HASH, newPasswordHash);
            int rows = getWritableDatabase().update(
                    TABLE_USERS,
                    cv,
                    COL_USER_EMAIL + " = ?",
                    new String[]{email.trim().toLowerCase(Locale.US)}
            );
            return rows > 0;
        } catch (SQLiteException e) {
            Log.e(TAG, "Error updating user password", e);
            return false;
        }
    }

    // ==================== CATEGORIES CRUD ====================

    public List<ItemCategory> getAllCategories() {
        List<ItemCategory> list = new ArrayList<>();
        try (Cursor cursor = getReadableDatabase().query(
                TABLE_CATEGORIES, null, null, null, null, null, null
        )) {
            while (cursor.moveToNext()) {
                String id = cursor.getString(cursor.getColumnIndexOrThrow(COL_CATEGORY_ID));
                String name = cursor.getString(cursor.getColumnIndexOrThrow(COL_CATEGORY_NAME));
                String iconKey = cursor.getString(cursor.getColumnIndexOrThrow(COL_CATEGORY_ICON));
                list.add(new ItemCategory(id, name, resolveIconRes(iconKey)));
            }
        } catch (SQLiteException e) {
            Log.e(TAG, "Error reading categories", e);
        }
        return list;
    }

    private int resolveIconRes(String iconKey) {
        if ("ic_reports".equals(iconKey)) return R.drawable.ic_reports;
        if ("ic_category_electronics".equals(iconKey)) return R.drawable.ic_category_electronics;
        if ("ic_category_id_card".equals(iconKey)) return R.drawable.ic_category_id_card;
        if ("ic_category_books".equals(iconKey)) return R.drawable.ic_category_books;
        if ("ic_category_keys".equals(iconKey)) return R.drawable.ic_category_keys;
        if ("ic_category_accessories".equals(iconKey)) return R.drawable.ic_category_accessories;
        return R.drawable.ic_category_other;
    }

    // ==================== ITEMS CRUD & SEARCH ====================

    public boolean insertOrUpdateItem(CampusItem item, String syncStatus) {
        if (item == null || TextUtils.isEmpty(item.getTitle()) || TextUtils.isEmpty(item.getLocation())) {
            return false;
        }
        if (TextUtils.isEmpty(item.getItemId())) {
            item.setItemId("itm_" + UUID.randomUUID().toString().substring(0, 8));
        }
        try {
            ContentValues cv = toItemContentValues(item, syncStatus);
            long res = getWritableDatabase().insertWithOnConflict(
                    TABLE_ITEMS, null, cv, SQLiteDatabase.CONFLICT_REPLACE);
            return res != -1;
        } catch (SQLiteException e) {
            Log.e(TAG, "Error saving item", e);
            return false;
        }
    }

    public boolean updateItem(CampusItem item, String syncStatus) {
        if (item == null || TextUtils.isEmpty(item.getItemId())) return false;
        try {
            ContentValues cv = toItemContentValues(item, syncStatus);
            int rows = getWritableDatabase().update(
                    TABLE_ITEMS,
                    cv,
                    COL_ITEM_ID + " = ?",
                    new String[]{item.getItemId()}
            );
            return rows > 0;
        } catch (SQLiteException e) {
            Log.e(TAG, "Error updating item", e);
            return false;
        }
    }

    public boolean markItemRecovered(String itemId, String syncStatus) {
        if (TextUtils.isEmpty(itemId)) return false;
        try {
            ContentValues cv = new ContentValues();
            cv.put(COL_ITEM_STATUS, CampusItem.STATUS_RECOVERED);
            cv.put(COL_SYNC_STATUS, syncStatus);
            cv.put(COL_UPDATED_AT, System.currentTimeMillis());
            int rows = getWritableDatabase().update(
                    TABLE_ITEMS,
                    cv,
                    COL_ITEM_ID + " = ?",
                    new String[]{itemId}
            );
            return rows > 0;
        } catch (SQLiteException e) {
            Log.e(TAG, "Error marking item recovered", e);
            return false;
        }
    }

    public boolean deleteItemPermanently(String itemId) {
        if (TextUtils.isEmpty(itemId)) return false;
        try {
            int rows = getWritableDatabase().delete(
                    TABLE_ITEMS,
                    COL_ITEM_ID + " = ?",
                    new String[]{itemId}
            );
            return rows > 0;
        } catch (SQLiteException e) {
            Log.e(TAG, "Error deleting item", e);
            return false;
        }
    }

    public boolean markItemPendingDelete(String itemId) {
        if (TextUtils.isEmpty(itemId)) return false;
        try {
            ContentValues cv = new ContentValues();
            cv.put(COL_SYNC_STATUS, SYNC_PENDING_DELETE);
            cv.put(COL_UPDATED_AT, System.currentTimeMillis());
            int rows = getWritableDatabase().update(
                    TABLE_ITEMS,
                    cv,
                    COL_ITEM_ID + " = ?",
                    new String[]{itemId}
            );
            return rows > 0;
        } catch (SQLiteException e) {
            Log.e(TAG, "Error marking item pending delete", e);
            return false;
        }
    }

    public CampusItem getItemById(String itemId) {
        if (TextUtils.isEmpty(itemId)) return null;
        try (Cursor cursor = getReadableDatabase().query(
                TABLE_ITEMS,
                null,
                COL_ITEM_ID + " = ? AND " + COL_SYNC_STATUS + " != ?",
                new String[]{itemId, SYNC_PENDING_DELETE},
                null, null, null
        )) {
            if (cursor.moveToFirst()) {
                return itemFromCursor(cursor);
            }
        } catch (SQLiteException e) {
            Log.e(TAG, "Error querying item by id", e);
        }
        return null;
    }

    public List<CampusItem> queryItems(String typeFilter, String userIdFilter, String query, String categoryFilter) {
        List<CampusItem> results = new ArrayList<>();
        StringBuilder selection = new StringBuilder(COL_SYNC_STATUS + " != ?");
        List<String> args = new ArrayList<>();
        args.add(SYNC_PENDING_DELETE);

        if (!TextUtils.isEmpty(typeFilter)) {
            selection.append(" AND ").append(COL_ITEM_TYPE).append(" = ?");
            args.add(typeFilter);
        }
        if (!TextUtils.isEmpty(userIdFilter)) {
            selection.append(" AND ").append(COL_USER_ID).append(" = ?");
            args.add(userIdFilter);
        }
        if (!TextUtils.isEmpty(categoryFilter) && !"All".equalsIgnoreCase(categoryFilter)) {
            selection.append(" AND ").append(COL_ITEM_CATEGORY).append(" = ?");
            args.add(categoryFilter);
        }
        if (!TextUtils.isEmpty(query)) {
            String likePattern = "%" + query.trim() + "%";
            selection.append(" AND (")
                    .append(COL_ITEM_TITLE).append(" LIKE ? OR ")
                    .append(COL_ITEM_DESCRIPTION).append(" LIKE ? OR ")
                    .append(COL_ITEM_LOCATION).append(" LIKE ? OR ")
                    .append(COL_ITEM_CATEGORY).append(" LIKE ?)");
            args.add(likePattern);
            args.add(likePattern);
            args.add(likePattern);
            args.add(likePattern);
        }

        try (Cursor cursor = getReadableDatabase().query(
                TABLE_ITEMS,
                null,
                selection.toString(),
                args.toArray(new String[0]),
                null,
                null,
                COL_UPDATED_AT + " DESC"
        )) {
            while (cursor.moveToNext()) {
                results.add(itemFromCursor(cursor));
            }
        } catch (SQLiteException e) {
            Log.e(TAG, "Error querying items", e);
        }
        return results;
    }

    public List<CampusItem> getPendingSyncItems() {
        List<CampusItem> results = new ArrayList<>();
        try (Cursor cursor = getReadableDatabase().query(
                TABLE_ITEMS,
                null,
                COL_SYNC_STATUS + " != ?",
                new String[]{SYNC_SYNCED},
                null, null, COL_UPDATED_AT + " ASC"
        )) {
            while (cursor.moveToNext()) {
                results.add(itemFromCursor(cursor));
            }
        } catch (SQLiteException e) {
            Log.e(TAG, "Error reading pending sync items", e);
        }
        return results;
    }

    public String getItemSyncStatus(String itemId) {
        if (TextUtils.isEmpty(itemId)) return SYNC_SYNCED;
        try (Cursor cursor = getReadableDatabase().query(
                TABLE_ITEMS,
                new String[]{COL_SYNC_STATUS},
                COL_ITEM_ID + " = ?",
                new String[]{itemId},
                null, null, null
        )) {
            if (cursor.moveToFirst()) {
                return cursor.getString(0);
            }
        } catch (SQLiteException e) {
            Log.e(TAG, "Error reading sync status", e);
        }
        return SYNC_SYNCED;
    }

    public void updateItemSyncStatus(String itemId, String syncStatus) {
        try {
            ContentValues cv = new ContentValues();
            cv.put(COL_SYNC_STATUS, syncStatus);
            getWritableDatabase().update(TABLE_ITEMS, cv, COL_ITEM_ID + " = ?", new String[]{itemId});
        } catch (SQLiteException e) {
            Log.e(TAG, "Error updating sync status", e);
        }
    }

    public int countRecoveredItems() {
        try (Cursor cursor = getReadableDatabase().rawQuery(
                "SELECT COUNT(*) FROM " + TABLE_ITEMS + " WHERE " + COL_ITEM_STATUS + " = ? AND " + COL_SYNC_STATUS + " != ?",
                new String[]{CampusItem.STATUS_RECOVERED, SYNC_PENDING_DELETE}
        )) {
            if (cursor.moveToFirst()) {
                return cursor.getInt(0);
            }
        } catch (SQLiteException e) {
            Log.e(TAG, "Error counting recovered items", e);
        }
        return 0;
    }

    // ==================== RECOVERY REQUESTS CRUD ====================

    public RecoveryRequest insertRecoveryRequest(String itemId, String requesterId, String requesterName, String message) {
        if (TextUtils.isEmpty(itemId) || TextUtils.isEmpty(message)) return null;
        String createdAt = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(new Date());
        RecoveryRequest req = new RecoveryRequest(
                "req_" + UUID.randomUUID().toString().substring(0, 8),
                itemId,
                requesterId,
                requesterName,
                message.trim(),
                "PENDING",
                createdAt
        );
        try {
            ContentValues cv = new ContentValues();
            cv.put(COL_REQUEST_ID, req.getRequestId());
            cv.put(COL_ITEM_ID, req.getItemId());
            cv.put(COL_REQUESTER_ID, req.getRequesterId());
            cv.put(COL_REQUESTER_NAME, req.getRequesterName());
            cv.put(COL_REQUEST_MESSAGE, req.getMessage());
            cv.put(COL_REQUEST_STATUS, req.getRequestStatus());
            cv.put(COL_CREATED_AT, req.getCreatedAt());
            long res = getWritableDatabase().insert(TABLE_RECOVERY_REQUESTS, null, cv);
            return res != -1 ? req : null;
        } catch (SQLiteException e) {
            Log.e(TAG, "Error inserting recovery request", e);
            return null;
        }
    }

    public List<RecoveryRequest> getRecoveryRequestsForItem(String itemId) {
        List<RecoveryRequest> list = new ArrayList<>();
        if (TextUtils.isEmpty(itemId)) return list;
        try (Cursor cursor = getReadableDatabase().query(
                TABLE_RECOVERY_REQUESTS,
                null,
                COL_ITEM_ID + " = ?",
                new String[]{itemId},
                null, null,
                COL_CREATED_AT + " DESC"
        )) {
            while (cursor.moveToNext()) {
                list.add(new RecoveryRequest(
                        cursor.getString(cursor.getColumnIndexOrThrow(COL_REQUEST_ID)),
                        cursor.getString(cursor.getColumnIndexOrThrow(COL_ITEM_ID)),
                        cursor.getString(cursor.getColumnIndexOrThrow(COL_REQUESTER_ID)),
                        cursor.getString(cursor.getColumnIndexOrThrow(COL_REQUESTER_NAME)),
                        cursor.getString(cursor.getColumnIndexOrThrow(COL_REQUEST_MESSAGE)),
                        cursor.getString(cursor.getColumnIndexOrThrow(COL_REQUEST_STATUS)),
                        cursor.getString(cursor.getColumnIndexOrThrow(COL_CREATED_AT))
                ));
            }
        } catch (SQLiteException e) {
            Log.e(TAG, "Error querying recovery requests", e);
        }
        return list;
    }

    private ContentValues toItemContentValues(CampusItem item, String syncStatus) {
        ContentValues cv = new ContentValues();
        cv.put(COL_ITEM_ID, item.getItemId());
        cv.put(COL_ITEM_TITLE, item.getTitle());
        cv.put(COL_ITEM_DESCRIPTION, item.getDescription());
        cv.put(COL_ITEM_CATEGORY, item.getCategory());
        cv.put(COL_ITEM_TYPE, item.getItemType());
        cv.put(COL_ITEM_LOCATION, item.getLocation());
        cv.put(COL_ITEM_IMAGE_PATH, item.getImagePath() == null ? "" : item.getImagePath());
        cv.put(COL_ITEM_DATE, item.getDate());
        cv.put(COL_ITEM_STATUS, item.getStatus());
        cv.put(COL_USER_ID, item.getUserId());
        cv.put(COL_ITEM_REPORTER_NAME, item.getReporterName());
        cv.put(COL_ITEM_REPORTER_EMAIL, item.getReporterEmail());
        cv.put(COL_ITEM_LAT, item.getLatitude());
        cv.put(COL_ITEM_LNG, item.getLongitude());
        cv.put(COL_SYNC_STATUS, syncStatus);
        cv.put(COL_UPDATED_AT, System.currentTimeMillis());
        return cv;
    }

    private CampusItem itemFromCursor(Cursor cursor) {
        CampusItem item = new CampusItem(
                cursor.getString(cursor.getColumnIndexOrThrow(COL_ITEM_ID)),
                cursor.getString(cursor.getColumnIndexOrThrow(COL_ITEM_TITLE)),
                cursor.getString(cursor.getColumnIndexOrThrow(COL_ITEM_DESCRIPTION)),
                cursor.getString(cursor.getColumnIndexOrThrow(COL_ITEM_CATEGORY)),
                cursor.getString(cursor.getColumnIndexOrThrow(COL_ITEM_TYPE)),
                cursor.getString(cursor.getColumnIndexOrThrow(COL_ITEM_LOCATION)),
                cursor.getString(cursor.getColumnIndexOrThrow(COL_ITEM_IMAGE_PATH)),
                cursor.getString(cursor.getColumnIndexOrThrow(COL_ITEM_DATE)),
                cursor.getString(cursor.getColumnIndexOrThrow(COL_ITEM_STATUS)),
                cursor.getString(cursor.getColumnIndexOrThrow(COL_USER_ID)),
                cursor.getString(cursor.getColumnIndexOrThrow(COL_ITEM_REPORTER_NAME)),
                cursor.getString(cursor.getColumnIndexOrThrow(COL_ITEM_REPORTER_EMAIL))
        );
        item.setLatitude(cursor.getDouble(cursor.getColumnIndexOrThrow(COL_ITEM_LAT)));
        item.setLongitude(cursor.getDouble(cursor.getColumnIndexOrThrow(COL_ITEM_LNG)));
        String syncStatus = cursor.getString(cursor.getColumnIndexOrThrow(COL_SYNC_STATUS));
        item.setSynced(SYNC_SYNCED.equals(syncStatus));
        return item;
    }
}
