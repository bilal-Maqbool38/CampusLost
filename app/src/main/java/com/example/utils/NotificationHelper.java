package com.example.utils;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.text.TextUtils;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.app.TaskStackBuilder;
import androidx.core.content.ContextCompat;

import com.example.R;
import com.example.activities.DashboardActivity;
import com.example.activities.ItemDetailActivity;
import com.example.models.CampusItem;
import com.example.models.CampusNotification;
import com.example.preferences.SessionManager;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * Central notification manager handling NotificationChannels, Android 13+ POST_NOTIFICATIONS
 * runtime permission checks, PendingIntent deep navigation, and in-app alert history.
 */
public final class NotificationHelper {

    public static final String CHANNEL_ITEMS = "campus_item_alerts";
    public static final String CHANNEL_RECOVERY = "campus_recovery_alerts";
    public static final String CHANNEL_SYNC = "campus_sync_updates";

    private static final String PREF_NOTIFS = "campus_notifications_prefs";
    private static final String KEY_HISTORY_JSON = "notif_history_json";
    private static final String KEY_SEEDED = "notif_history_seeded";
    private static final String KEY_PERMISSION_PROMPTED = "notif_permission_prompted";
    private static final int MAX_HISTORY_SIZE = 30;

    private static final Gson GSON = new Gson();
    private static final Type LIST_TYPE = new TypeToken<List<CampusNotification>>() {}.getType();

    private NotificationHelper() {
    }

    public static void createNotificationChannels(@NonNull Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager manager = context.getSystemService(NotificationManager.class);
            if (manager == null) return;

            NotificationChannel itemsChannel = new NotificationChannel(
                    CHANNEL_ITEMS,
                    context.getString(R.string.notif_channel_items_name),
                    NotificationManager.IMPORTANCE_DEFAULT
            );
            itemsChannel.setDescription(context.getString(R.string.notif_channel_items_desc));

            NotificationChannel recoveryChannel = new NotificationChannel(
                    CHANNEL_RECOVERY,
                    context.getString(R.string.notif_channel_recovery_name),
                    NotificationManager.IMPORTANCE_HIGH
            );
            recoveryChannel.setDescription(context.getString(R.string.notif_channel_recovery_desc));

            NotificationChannel syncChannel = new NotificationChannel(
                    CHANNEL_SYNC,
                    context.getString(R.string.notif_channel_sync_name),
                    NotificationManager.IMPORTANCE_LOW
            );
            syncChannel.setDescription(context.getString(R.string.notif_channel_sync_desc));

            manager.createNotificationChannel(itemsChannel);
            manager.createNotificationChannel(recoveryChannel);
            manager.createNotificationChannel(syncChannel);
        }
    }

    public static boolean hasPostNotificationsPermission(@NonNull Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                    == PackageManager.PERMISSION_GRANTED;
        }
        return true;
    }

    public static boolean hasPromptedPermission(@NonNull Context context) {
        return getPrefs(context).getBoolean(KEY_PERMISSION_PROMPTED, false);
    }

    public static void markPermissionPrompted(@NonNull Context context) {
        getPrefs(context).edit().putBoolean(KEY_PERMISSION_PROMPTED, true).apply();
    }

    public static void notifyNewItemReported(@NonNull Context context, @NonNull CampusItem item) {
        SessionManager session = new SessionManager(context);
        if (!session.isNotificationsEnabled() || !session.isNewItemAlertsEnabled()) {
            return;
        }
        String title = context.getString(R.string.notif_new_item_title, item.getItemType(), item.getTitle());
        String body = context.getString(R.string.notif_new_item_body, item.getLocation(), item.getCategory());
        dispatchNotification(context, CHANNEL_ITEMS, CampusNotification.TYPE_ITEM, title, body, item.getItemId());
    }

    public static void notifyRecoveryRequest(
            @NonNull Context context,
            @NonNull CampusItem item,
            @NonNull String requesterName
    ) {
        SessionManager session = new SessionManager(context);
        if (!session.isNotificationsEnabled() || !session.isRecoveryAlertsEnabled()) {
            return;
        }
        String title = context.getString(R.string.notif_recovery_title, item.getTitle());
        String body = context.getString(R.string.notif_recovery_body, requesterName);
        dispatchNotification(context, CHANNEL_RECOVERY, CampusNotification.TYPE_RECOVERY, title, body, item.getItemId());
    }

    public static void notifyItemRecovered(@NonNull Context context, @NonNull CampusItem item) {
        SessionManager session = new SessionManager(context);
        if (!session.isNotificationsEnabled() || !session.isRecoveryAlertsEnabled()) {
            return;
        }
        String title = context.getString(R.string.notif_recovered_title);
        String body = context.getString(R.string.notif_recovered_body, item.getTitle());
        dispatchNotification(context, CHANNEL_RECOVERY, CampusNotification.TYPE_RECOVERY, title, body, item.getItemId());
    }

    public static void notifySyncCompleted(@NonNull Context context, int syncedCount) {
        if (syncedCount <= 0) return;
        SessionManager session = new SessionManager(context);
        if (!session.isNotificationsEnabled()) {
            return;
        }
        String title = context.getString(R.string.notif_sync_title);
        String body = context.getString(R.string.notif_sync_body, syncedCount);
        dispatchNotification(context, CHANNEL_SYNC, CampusNotification.TYPE_SYNC, title, body, null);
    }

    public static void notifyTestAlert(@NonNull Context context) {
        String title = context.getString(R.string.notif_test_title);
        String body = context.getString(R.string.notif_test_body);
        dispatchNotification(context, CHANNEL_ITEMS, CampusNotification.TYPE_ITEM, title, body, "itm_101");
    }

    private static void dispatchNotification(
            @NonNull Context context,
            @NonNull String channelId,
            @NonNull String type,
            @NonNull String title,
            @NonNull String body,
            @Nullable String targetItemId
    ) {
        createNotificationChannels(context);

        CampusNotification record = new CampusNotification(
                "ntf_" + UUID.randomUUID().toString().substring(0, 8),
                title,
                body,
                type,
                targetItemId,
                nowTimestamp(),
                false
        );
        appendToHistory(context, record);

        if (!hasPostNotificationsPermission(context)) {
            return;
        }

        PendingIntent contentIntent = buildContentPendingIntent(context, targetItemId, record.getId().hashCode());
        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.drawable.ic_notifications)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(body))
                .setAutoCancel(true)
                .setContentIntent(contentIntent)
                .setPriority(CHANNEL_RECOVERY.equals(channelId)
                        ? NotificationCompat.PRIORITY_HIGH
                        : NotificationCompat.PRIORITY_DEFAULT);

        try {
            NotificationManagerCompat.from(context).notify(record.getId().hashCode(), builder.build());
        } catch (SecurityException ignored) {
            // Permission may be revoked concurrently on Android 13+
        }
    }

    private static PendingIntent buildContentPendingIntent(
            @NonNull Context context,
            @Nullable String targetItemId,
            int requestCode
    ) {
        TaskStackBuilder stackBuilder = TaskStackBuilder.create(context);
        Intent dashboardIntent = new Intent(context, DashboardActivity.class);
        stackBuilder.addNextIntent(dashboardIntent);

        if (!TextUtils.isEmpty(targetItemId)) {
            Intent detailIntent = new Intent(context, ItemDetailActivity.class);
            detailIntent.putExtra(ItemDetailActivity.EXTRA_ITEM_ID, targetItemId);
            stackBuilder.addNextIntent(detailIntent);
        }

        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            flags |= PendingIntent.FLAG_IMMUTABLE;
        }
        return stackBuilder.getPendingIntent(requestCode, flags);
    }

    @NonNull
    public static synchronized List<CampusNotification> getNotificationHistory(@NonNull Context context) {
        SharedPreferences prefs = getPrefs(context);
        if (!prefs.getBoolean(KEY_SEEDED, false)) {
            List<CampusNotification> initial = new ArrayList<>();
            initial.add(new CampusNotification(
                    "ntf_seed_1",
                    "New FOUND Report: University Student ID Card",
                    "Reported near Science Block - Room 204 (ID & Cards)",
                    CampusNotification.TYPE_ITEM,
                    "itm_102",
                    "Today • 10:15 AM",
                    false
            ));
            initial.add(new CampusNotification(
                    "ntf_seed_2",
                    "Item Marked Recovered",
                    "\"Silver Dorm Keyring & Lanyard\" has been marked as recovered!",
                    CampusNotification.TYPE_RECOVERY,
                    "itm_106",
                    "Yesterday • 4:40 PM",
                    true
            ));
            saveHistory(prefs, initial);
            prefs.edit().putBoolean(KEY_SEEDED, true).apply();
            return initial;
        }

        String json = prefs.getString(KEY_HISTORY_JSON, "[]");
        try {
            List<CampusNotification> parsed = GSON.fromJson(json, LIST_TYPE);
            return parsed != null ? parsed : new ArrayList<>();
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    public static synchronized void markAsRead(@NonNull Context context, @NonNull String notificationId) {
        List<CampusNotification> list = getNotificationHistory(context);
        boolean changed = false;
        for (CampusNotification n : list) {
            if (notificationId.equals(n.getId()) && !n.isRead()) {
                n.setRead(true);
                changed = true;
            }
        }
        if (changed) {
            saveHistory(getPrefs(context), list);
        }
    }

    public static synchronized void markAllAsRead(@NonNull Context context) {
        List<CampusNotification> list = getNotificationHistory(context);
        for (CampusNotification n : list) {
            n.setRead(true);
        }
        saveHistory(getPrefs(context), list);
    }

    public static synchronized void clearAll(@NonNull Context context) {
        SharedPreferences prefs = getPrefs(context);
        prefs.edit().putBoolean(KEY_SEEDED, true).apply();
        saveHistory(prefs, new ArrayList<>());
    }

    public static synchronized int getUnreadCount(@NonNull Context context) {
        int count = 0;
        for (CampusNotification n : getNotificationHistory(context)) {
            if (!n.isRead()) count++;
        }
        return count;
    }

    private static synchronized void appendToHistory(
            @NonNull Context context,
            @NonNull CampusNotification record
    ) {
        List<CampusNotification> list = new ArrayList<>(getNotificationHistory(context));
        list.add(0, record);
        if (list.size() > MAX_HISTORY_SIZE) {
            list = new ArrayList<>(list.subList(0, MAX_HISTORY_SIZE));
        }
        saveHistory(getPrefs(context), list);
    }

    private static void saveHistory(
            @NonNull SharedPreferences prefs,
            @NonNull List<CampusNotification> list
    ) {
        prefs.edit()
                .putBoolean(KEY_SEEDED, true)
                .putString(KEY_HISTORY_JSON, GSON.toJson(list))
                .apply();
    }

    private static SharedPreferences getPrefs(@NonNull Context context) {
        return context.getApplicationContext().getSharedPreferences(PREF_NOTIFS, Context.MODE_PRIVATE);
    }

    private static String nowTimestamp() {
        return new SimpleDateFormat("MMM d • h:mm a", Locale.US).format(new Date());
    }
}
