package com.example;

import android.app.NotificationManager;
import android.content.Context;
import android.view.View;

import androidx.recyclerview.widget.RecyclerView;
import androidx.test.core.app.ApplicationProvider;

import com.example.activities.NotificationsActivity;
import com.example.models.CampusItem;
import com.example.preferences.SessionManager;
import com.example.repositories.CampusDataSource;
import com.example.utils.NotificationHelper;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35)
public class NotificationsRobolectricTest {

    private Context context;

    @Before
    public void setUp() {
        context = ApplicationProvider.getApplicationContext();
        CampusDataSource.init(context);
        NotificationHelper.clearAll(context);
        new SessionManager(context).setNotificationsEnabled(true);
        new SessionManager(context).setNewItemAlertsEnabled(true);
        new SessionManager(context).setRecoveryAlertsEnabled(true);
    }

    @Test
    public void notificationChannelsAreCreated() {
        NotificationHelper.createNotificationChannels(context);
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        assertNotNull(manager);
        assertNotNull(manager.getNotificationChannel(NotificationHelper.CHANNEL_ITEMS));
        assertNotNull(manager.getNotificationChannel(NotificationHelper.CHANNEL_RECOVERY));
        assertNotNull(manager.getNotificationChannel(NotificationHelper.CHANNEL_SYNC));
    }

    @Test
    public void newItemAndRecoveryAlertsRespectSettingsAndUpdateUnreadCount() {
        CampusItem item = new CampusItem(
                "itm_ntf_1",
                "Blue Backpack",
                "Left in Engineering Hall",
                "Keys & Bags",
                CampusItem.TYPE_LOST,
                "Engineering Hall",
                "",
                "2026-12-14",
                CampusItem.STATUS_OPEN,
                "usr_demo_001",
                "Alex Morgan",
                "student@campus.edu"
        );

        NotificationHelper.notifyNewItemReported(context, item);
        NotificationHelper.notifyRecoveryRequest(context, item, "Maya Patel");
        assertEquals(2, NotificationHelper.getUnreadCount(context));

        NotificationHelper.markAllAsRead(context);
        assertEquals(0, NotificationHelper.getUnreadCount(context));

        // Disabled notifications toggle should suppress adding alerts
        new SessionManager(context).setNotificationsEnabled(false);
        NotificationHelper.notifyItemRecovered(context, item);
        assertEquals(2, NotificationHelper.getNotificationHistory(context).size());
    }

    @Test
    public void notificationsActivityTestAlertAndClearFlow() {
        NotificationsActivity activity = Robolectric.buildActivity(NotificationsActivity.class)
                .setup()
                .get();

        RecyclerView rv = activity.findViewById(R.id.rvNotifications);
        View emptyView = activity.findViewById(R.id.layoutNotifEmpty);

        activity.findViewById(R.id.btnSendTestAlert).performClick();
        assertTrue(rv.getAdapter().getItemCount() >= 1);
        assertEquals(View.VISIBLE, rv.getVisibility());
        assertEquals(View.GONE, emptyView.getVisibility());

        activity.findViewById(R.id.btnClearNotifications).performClick();
        assertEquals(0, rv.getAdapter().getItemCount());
        assertEquals(View.GONE, rv.getVisibility());
        assertEquals(View.VISIBLE, emptyView.getVisibility());
    }
}
