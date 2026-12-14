package com.example;

import android.content.Context;
import android.content.Intent;
import android.widget.AutoCompleteTextView;
import android.widget.TextView;

import androidx.test.core.app.ApplicationProvider;

import com.example.activities.BrowseTabsActivity;
import com.example.activities.DashboardActivity;
import com.example.activities.ItemDetailActivity;
import com.example.activities.LoginActivity;
import com.example.activities.MapsActivity;
import com.example.activities.NotificationsActivity;
import com.example.activities.ProfileActivity;
import com.example.activities.ReportItemActivity;
import com.example.activities.SettingsActivity;
import com.example.activities.WebBrowserActivity;
import com.example.models.CampusItem;
import com.example.repositories.CampusDataSource;
import com.example.utils.LocalAuthStore;
import com.example.utils.NotificationHelper;
import com.google.android.material.navigation.NavigationView;
import com.google.android.material.textfield.TextInputEditText;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35)
public class EndToEndJourneyRobolectricTest {

    private Context context;

    @Before
    public void setUp() {
        context = ApplicationProvider.getApplicationContext();
        CampusDataSource.init(context);
        NotificationHelper.clearAll(context);
        new LocalAuthStore(context).logout();
    }

    @Test
    public void fullStudentJourneyLoginReportDetailRecoveryAndNavigation() {
        // 1. Login with seeded Demo Student account
        LoginActivity loginActivity = Robolectric.buildActivity(LoginActivity.class).setup().get();
        loginActivity.findViewById(R.id.btnDemoLogin).performClick();
        Intent nextFromLogin = Shadows.shadowOf(loginActivity).getNextStartedActivity();
        assertNotNull(nextFromLogin);
        assertEquals(DashboardActivity.class.getName(), nextFromLogin.getComponent().getClassName());

        // 2. Dashboard loads welcome banner and stats
        DashboardActivity dashboard = Robolectric.buildActivity(DashboardActivity.class).setup().get();
        TextView tvWelcome = dashboard.findViewById(R.id.tvWelcomeUser);
        assertTrue(tvWelcome.getText().toString().contains("Alex Morgan"));

        // Verify Navigation Drawer opens Maps, WebBrowser, Notifications, Settings, Profile
        NavigationView navView = dashboard.findViewById(R.id.navigationView);
        dashboard.onNavigationItemSelected(navView.getMenu().findItem(R.id.nav_maps));
        assertEquals(MapsActivity.class.getName(),
                Shadows.shadowOf(dashboard).getNextStartedActivity().getComponent().getClassName());

        dashboard.onNavigationItemSelected(navView.getMenu().findItem(R.id.nav_web_browser));
        assertEquals(WebBrowserActivity.class.getName(),
                Shadows.shadowOf(dashboard).getNextStartedActivity().getComponent().getClassName());

        dashboard.onNavigationItemSelected(navView.getMenu().findItem(R.id.nav_notifications));
        assertEquals(NotificationsActivity.class.getName(),
                Shadows.shadowOf(dashboard).getNextStartedActivity().getComponent().getClassName());

        dashboard.onNavigationItemSelected(navView.getMenu().findItem(R.id.nav_settings));
        assertEquals(SettingsActivity.class.getName(),
                Shadows.shadowOf(dashboard).getNextStartedActivity().getComponent().getClassName());

        dashboard.onNavigationItemSelected(navView.getMenu().findItem(R.id.nav_profile));
        assertEquals(ProfileActivity.class.getName(),
                Shadows.shadowOf(dashboard).getNextStartedActivity().getComponent().getClassName());

        // 3. Report a new Lost item using Smart Category auto-detection
        ReportItemActivity reportActivity = Robolectric.buildActivity(ReportItemActivity.class).setup().get();
        ((TextInputEditText) reportActivity.findViewById(R.id.etItemTitle)).setText("Silver Dorm Keys");
        reportActivity.findViewById(R.id.btnAutoSuggestCategory).performClick();
        assertEquals("Keys & Bags",
                ((AutoCompleteTextView) reportActivity.findViewById(R.id.actvItemCategory)).getText().toString());
        ((TextInputEditText) reportActivity.findViewById(R.id.etItemLocation)).setText("Main Library");
        ((TextInputEditText) reportActivity.findViewById(R.id.etItemDescription)).setText("Two brass keys on blue lanyard");
        reportActivity.findViewById(R.id.btnSaveReport).performClick();

        // 4. Verify saved in SQLite and notification generated
        List<CampusItem> matches = CampusDataSource.getInstance()
                .filterItems(CampusDataSource.getInstance().getAllItems(), "Silver Dorm Keys", "Keys & Bags");
        assertEquals(1, matches.size());
        CampusItem saved = matches.get(0);
        assertTrue(NotificationHelper.getUnreadCount(context) >= 1);

        // 5. Open ItemDetailActivity and mark as recovered
        Intent detailIntent = new Intent(context, ItemDetailActivity.class);
        detailIntent.putExtra(ItemDetailActivity.EXTRA_ITEM_ID, saved.getItemId());
        ItemDetailActivity detailActivity = Robolectric.buildActivity(ItemDetailActivity.class, detailIntent)
                .setup()
                .get();
        detailActivity.findViewById(R.id.btnMarkRecovered).performClick();

        CampusItem updated = CampusDataSource.getInstance().findById(saved.getItemId());
        assertNotNull(updated);
        assertEquals(CampusItem.STATUS_RECOVERED, updated.getStatus());

        // 6. BrowseTabsActivity initializes all 4 ViewPager tabs cleanly
        BrowseTabsActivity browseTabs = Robolectric.buildActivity(BrowseTabsActivity.class).setup().get();
        assertNotNull(browseTabs.findViewById(R.id.viewPagerItems));
    }
}
