package com.example.activities;

import android.Manifest;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.R;
import com.example.adapters.NotificationsAdapter;
import com.example.models.CampusNotification;
import com.example.repositories.CampusDataSource;
import com.example.utils.EdgeToEdgeHelper;
import com.example.utils.NotificationHelper;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.card.MaterialCardView;

import java.util.List;

/**
 * Displays campus notifications, manages Android 13+ POST_NOTIFICATIONS runtime permission,
 * supports sending a test notification, marking alerts as read, and opening deep-linked items.
 */
public class NotificationsActivity extends AppCompatActivity {

    private NotificationsAdapter adapter;
    private MaterialCardView cardPermission;
    private RecyclerView rvNotifications;
    private LinearLayout layoutEmpty;

    private final ActivityResultLauncher<String> notificationPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                NotificationHelper.markPermissionPrompted(this);
                refreshPermissionBanner();
                if (!granted) {
                    Toast.makeText(this, R.string.notif_permission_denied, Toast.LENGTH_LONG).show();
                } else {
                    Toast.makeText(this, R.string.notif_permission_granted, Toast.LENGTH_SHORT).show();
                }
            });

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_notifications);
        EdgeToEdgeHelper.setup(this, findViewById(R.id.notificationsRoot));

        MaterialToolbar toolbar = findViewById(R.id.toolbarNotifications);
        toolbar.setNavigationOnClickListener(v -> finish());

        cardPermission = findViewById(R.id.cardNotifPermission);
        rvNotifications = findViewById(R.id.rvNotifications);
        layoutEmpty = findViewById(R.id.layoutNotifEmpty);

        adapter = new NotificationsAdapter(this::handleNotificationClick);
        rvNotifications.setLayoutManager(new LinearLayoutManager(this));
        rvNotifications.setAdapter(adapter);

        findViewById(R.id.btnGrantNotifPermission).setOnClickListener(v -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
            }
        });

        findViewById(R.id.btnSendTestAlert).setOnClickListener(v -> {
            NotificationHelper.notifyTestAlert(this);
            Toast.makeText(this, R.string.notif_test_sent, Toast.LENGTH_SHORT).show();
            refreshNotificationsList();
        });

        findViewById(R.id.btnMarkAllRead).setOnClickListener(v -> {
            NotificationHelper.markAllAsRead(this);
            refreshNotificationsList();
        });

        findViewById(R.id.btnClearNotifications).setOnClickListener(v -> {
            NotificationHelper.clearAll(this);
            refreshNotificationsList();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshPermissionBanner();
        refreshNotificationsList();
    }

    private void refreshPermissionBanner() {
        boolean needsPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && !NotificationHelper.hasPostNotificationsPermission(this);
        cardPermission.setVisibility(needsPermission ? View.VISIBLE : View.GONE);
    }

    private void refreshNotificationsList() {
        List<CampusNotification> history = NotificationHelper.getNotificationHistory(this);
        adapter.submitList(history);
        boolean empty = history.isEmpty();
        layoutEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
        rvNotifications.setVisibility(empty ? View.GONE : View.VISIBLE);
    }

    private void handleNotificationClick(CampusNotification notification) {
        NotificationHelper.markAsRead(this, notification.getId());
        if (!TextUtils.isEmpty(notification.getTargetItemId())
                && CampusDataSource.getInstance().findById(notification.getTargetItemId()) != null) {
            Intent intent = new Intent(this, ItemDetailActivity.class);
            intent.putExtra(ItemDetailActivity.EXTRA_ITEM_ID, notification.getTargetItemId());
            startActivity(intent);
        } else {
            refreshNotificationsList();
        }
    }
}
