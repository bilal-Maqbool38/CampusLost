package com.example.activities;

import android.Manifest;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;

import com.example.R;
import com.example.models.CampusItem;
import com.example.models.User;
import com.example.preferences.SessionManager;
import com.example.repositories.CampusDataSource;
import com.example.repositories.SyncRepository;
import com.example.utils.EdgeToEdgeHelper;
import com.example.utils.ItemMenuHelper;
import com.example.utils.LocalAuthStore;
import com.example.utils.NetworkUtils;
import com.example.utils.NotificationHelper;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.navigation.NavigationView;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Primary student home hub featuring Navigation Drawer, Options Menu, BottomNavigationView,
 * offline/sync status monitor, live campus statistics, quick action cards, and recent activity.
 */
public class DashboardActivity extends AppCompatActivity implements NavigationView.OnNavigationItemSelectedListener {

    private LocalAuthStore authStore;
    private SessionManager sessionManager;
    private CampusDataSource dataSource;
    private SyncRepository syncRepository;
    private User currentUser;

    private DrawerLayout drawerLayout;
    private NavigationView navigationView;
    private BottomNavigationView bottomNav;

    private TextView tvStatLost;
    private TextView tvStatFound;
    private TextView tvStatMyReports;
    private TextView tvStatRecovered;
    private TextView tvSyncStatus;
    private TextView tvLastSyncTime;
    private MaterialButton btnSyncNow;

    private final ExecutorService syncExecutor = Executors.newSingleThreadExecutor();

    private final ActivityResultLauncher<String> notificationPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted ->
                    NotificationHelper.markPermissionPrompted(this));

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dashboard);
        EdgeToEdgeHelper.setup(this, findViewById(R.id.dashboardRoot));

        authStore = new LocalAuthStore(this);
        sessionManager = authStore.getSessionManager();
        dataSource = CampusDataSource.getInstance();
        syncRepository = new SyncRepository(this);
        currentUser = authStore.getCurrentUser();
        if (currentUser == null) {
            redirectToLogin();
            return;
        }

        drawerLayout = findViewById(R.id.drawerLayout);
        navigationView = findViewById(R.id.navigationView);
        MaterialToolbar toolbar = findViewById(R.id.toolbarDashboard);
        setSupportActionBar(toolbar);

        ActionBarDrawerToggle toggle = new ActionBarDrawerToggle(
                this,
                drawerLayout,
                toolbar,
                R.string.nav_open_drawer,
                R.string.nav_close_drawer
        );
        drawerLayout.addDrawerListener(toggle);
        toggle.syncState();

        navigationView.setNavigationItemSelectedListener(this);
        navigationView.setCheckedItem(R.id.nav_dashboard);
        bindDrawerHeader();

        TextView tvWelcomeUser = findViewById(R.id.tvWelcomeUser);
        tvWelcomeUser.setText(getString(R.string.welcome_greeting, currentUser.getName()));

        tvStatLost = findViewById(R.id.tvStatLostCount);
        tvStatFound = findViewById(R.id.tvStatFoundCount);
        tvStatMyReports = findViewById(R.id.tvStatMyReportsCount);
        tvStatRecovered = findViewById(R.id.tvStatRecoveredCount);
        tvSyncStatus = findViewById(R.id.tvSyncStatus);
        tvLastSyncTime = findViewById(R.id.tvLastSyncTime);
        btnSyncNow = findViewById(R.id.btnSyncNow);
        btnSyncNow.setOnClickListener(v -> triggerManualSync());

        setupQuickActions();
        setupBottomNavigation();

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (drawerLayout.isDrawerOpen(GravityCompat.START)) {
                    drawerLayout.closeDrawer(GravityCompat.START);
                } else {
                    setEnabled(false);
                    getOnBackPressedDispatcher().onBackPressed();
                }
            }
        });

        requestNotificationPermissionIfNeeded();
    }

    private void requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && sessionManager.isNotificationsEnabled()
                && !NotificationHelper.hasPostNotificationsPermission(this)
                && !NotificationHelper.hasPromptedPermission(this)) {
            NotificationHelper.markPermissionPrompted(this);
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (bottomNav != null) {
            bottomNav.getMenu().findItem(R.id.bottom_home).setChecked(true);
        }
        if (navigationView != null) {
            navigationView.setCheckedItem(R.id.nav_dashboard);
        }
        refreshDashboardData();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        syncExecutor.shutdownNow();
    }

    private void triggerManualSync() {
        if (!NetworkUtils.isOnline(this)) {
            Toast.makeText(this, R.string.sync_offline_queued, Toast.LENGTH_LONG).show();
            refreshSyncBanner();
            return;
        }
        btnSyncNow.setEnabled(false);
        syncExecutor.execute(() -> {
            SyncRepository.SyncResult result = syncRepository.synchronizeNow();
            runOnUiThread(() -> {
                btnSyncNow.setEnabled(true);
                if (result.success) {
                    Toast.makeText(this,
                            getString(R.string.sync_success_toast, result.syncedCount),
                            Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(this, R.string.sync_offline_queued, Toast.LENGTH_SHORT).show();
                }
                refreshDashboardData();
            });
        });
    }

    private void refreshSyncBanner() {
        boolean online = NetworkUtils.isOnline(this);
        int pendingCount = syncRepository.getPendingSyncCount();
        if (!online) {
            tvSyncStatus.setText(R.string.sync_status_offline);
            tvSyncStatus.setTextColor(ContextCompat.getColor(this, R.color.brand_amber));
        } else if (pendingCount > 0) {
            tvSyncStatus.setText(getString(R.string.sync_status_pending, pendingCount));
            tvSyncStatus.setTextColor(ContextCompat.getColor(this, R.color.brand_navy));
        } else {
            tvSyncStatus.setText(R.string.sync_status_online);
            tvSyncStatus.setTextColor(ContextCompat.getColor(this, R.color.status_found));
        }
        tvLastSyncTime.setText(getString(R.string.sync_last_time, sessionManager.getLastSyncTime()));
    }

    private void bindDrawerHeader() {
        View header = navigationView.getHeaderView(0);
        if (header != null && currentUser != null) {
            TextView tvName = header.findViewById(R.id.tvNavHeaderName);
            TextView tvEmail = header.findViewById(R.id.tvNavHeaderEmail);
            tvName.setText(currentUser.getName());
            tvEmail.setText(currentUser.getEmail());
        }
    }

    private void setupQuickActions() {
        findViewById(R.id.cardLostItems).setOnClickListener(v -> openBrowseTabs(BrowseTabsActivity.TAB_LOST));
        findViewById(R.id.cardFoundItems).setOnClickListener(v -> openBrowseTabs(BrowseTabsActivity.TAB_FOUND));
        findViewById(R.id.cardReportLost).setOnClickListener(v -> openReport(CampusItem.TYPE_LOST));
        findViewById(R.id.cardReportFound).setOnClickListener(v -> openReport(CampusItem.TYPE_FOUND));
        findViewById(R.id.cardMyReports).setOnClickListener(v -> openBrowseTabs(BrowseTabsActivity.TAB_MY_REPORTS));
        findViewById(R.id.cardProfile).setOnClickListener(v ->
                startActivity(new Intent(DashboardActivity.this, ProfileActivity.class)));
    }

    private void setupBottomNavigation() {
        bottomNav = findViewById(R.id.bottomNavDashboard);
        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.bottom_home) {
                return true;
            } else if (id == R.id.bottom_browse) {
                openBrowseTabs(BrowseTabsActivity.TAB_ALL);
                return true;
            } else if (id == R.id.bottom_report) {
                openReport(CampusItem.TYPE_LOST);
                return true;
            } else if (id == R.id.bottom_profile) {
                startActivity(new Intent(DashboardActivity.this, ProfileActivity.class));
                return true;
            }
            return false;
        });
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_options_main, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (ItemMenuHelper.handleOptionsMenuSelection(this, item, authStore, this::refreshDashboardData)) {
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    public boolean onNavigationItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        drawerLayout.closeDrawer(GravityCompat.START);

        if (id == R.id.nav_dashboard) {
            return true;
        } else if (id == R.id.nav_lost_items) {
            openList(ItemsListActivity.MODE_LOST);
        } else if (id == R.id.nav_found_items) {
            openList(ItemsListActivity.MODE_FOUND);
        } else if (id == R.id.nav_report_lost) {
            openReport(CampusItem.TYPE_LOST);
        } else if (id == R.id.nav_report_found) {
            openReport(CampusItem.TYPE_FOUND);
        } else if (id == R.id.nav_my_reports) {
            openList(ItemsListActivity.MODE_MY_REPORTS);
        } else if (id == R.id.nav_notifications) {
            startActivity(new Intent(DashboardActivity.this, NotificationsActivity.class));
        } else if (id == R.id.nav_maps) {
            startActivity(new Intent(DashboardActivity.this, MapsActivity.class));
        } else if (id == R.id.nav_web_browser) {
            startActivity(new Intent(DashboardActivity.this, WebBrowserActivity.class));
        } else if (id == R.id.nav_profile) {
            startActivity(new Intent(DashboardActivity.this, ProfileActivity.class));
        } else if (id == R.id.nav_settings) {
            startActivity(new Intent(DashboardActivity.this, SettingsActivity.class));
        } else if (id == R.id.nav_about) {
            ItemMenuHelper.showAboutDialog(this);
        } else if (id == R.id.nav_logout) {
            ItemMenuHelper.confirmLogout(this, authStore);
        }
        return true;
    }

    private void openBrowseTabs(int initialTab) {
        Intent intent = new Intent(DashboardActivity.this, BrowseTabsActivity.class);
        intent.putExtra(BrowseTabsActivity.EXTRA_INITIAL_TAB, initialTab);
        startActivity(intent);
    }

    private void openList(String mode) {
        Intent intent = new Intent(DashboardActivity.this, ItemsListActivity.class);
        intent.putExtra(ItemsListActivity.EXTRA_MODE, mode);
        startActivity(intent);
    }

    private void openReport(String type) {
        Intent intent = new Intent(DashboardActivity.this, ReportItemActivity.class);
        intent.putExtra(ReportItemActivity.EXTRA_REPORT_TYPE, type);
        startActivity(intent);
    }

    private void refreshDashboardData() {
        List<CampusItem> lost = dataSource.getLostItems();
        List<CampusItem> found = dataSource.getFoundItems();
        List<CampusItem> mine = dataSource.getMyReports(currentUser.getUserId());

        tvStatLost.setText(String.valueOf(lost.size()));
        tvStatFound.setText(String.valueOf(found.size()));
        tvStatMyReports.setText(String.valueOf(mine.size()));
        tvStatRecovered.setText(String.valueOf(dataSource.getRecoveredCount()));

        refreshSyncBanner();
        populateRecentPreview(dataSource.getAllItems());
    }

    private void populateRecentPreview(List<CampusItem> allItems) {
        LinearLayout container = findViewById(R.id.recentItemsContainer);
        container.removeAllViews();

        LayoutInflater inflater = LayoutInflater.from(this);
        int limit = Math.min(4, allItems.size());
        for (int i = 0; i < limit; i++) {
            CampusItem item = allItems.get(i);
            View row = inflater.inflate(R.layout.item_recent_preview, container, false);
            TextView tvTitle = row.findViewById(R.id.tvPreviewTitle);
            TextView tvMeta = row.findViewById(R.id.tvPreviewMeta);
            TextView tvBadge = row.findViewById(R.id.tvPreviewBadge);

            tvTitle.setText(item.getTitle());
            tvMeta.setText(item.getLocation() + " • " + item.getDate());

            if (item.isRecovered()) {
                tvBadge.setText(R.string.status_recovered);
                tvBadge.setBackgroundResource(R.drawable.bg_badge_recovered);
                tvBadge.setTextColor(ContextCompat.getColor(this, R.color.status_recovered));
            } else if (item.isLost()) {
                tvBadge.setText(R.string.status_lost);
                tvBadge.setBackgroundResource(R.drawable.bg_badge_lost);
                tvBadge.setTextColor(ContextCompat.getColor(this, R.color.status_lost));
            } else {
                tvBadge.setText(R.string.status_found);
                tvBadge.setBackgroundResource(R.drawable.bg_badge_found);
                tvBadge.setTextColor(ContextCompat.getColor(this, R.color.status_found));
            }

            row.setOnClickListener(v -> ItemMenuHelper.openItemDetail(this, item));
            container.addView(row);
        }
    }

    private void redirectToLogin() {
        Intent intent = new Intent(DashboardActivity.this, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
