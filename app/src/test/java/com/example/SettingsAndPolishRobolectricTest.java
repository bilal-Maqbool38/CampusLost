package com.example;

import android.content.Context;
import android.net.Uri;

import androidx.core.content.FileProvider;
import androidx.recyclerview.widget.RecyclerView;
import androidx.test.core.app.ApplicationProvider;

import com.example.activities.ItemsListActivity;
import com.example.activities.SettingsActivity;
import com.example.models.CampusItem;
import com.example.preferences.SessionManager;
import com.example.repositories.CampusDataSource;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.textfield.TextInputEditText;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.io.File;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35)
public class SettingsAndPolishRobolectricTest {

    private Context context;

    @Before
    public void setUp() {
        context = ApplicationProvider.getApplicationContext();
        CampusDataSource.init(context);
    }

    @Test
    public void settingsActivityPersistsThemeNotificationsAndConnectionUrls() {
        SettingsActivity activity = Robolectric.buildActivity(SettingsActivity.class)
                .setup()
                .get();

        activity.findViewById(R.id.btnThemeDark).performClick();
        SessionManager session = new SessionManager(activity);
        assertEquals(SessionManager.THEME_DARK, session.getThemeMode());

        MaterialSwitch masterSwitch = activity.findViewById(R.id.switchMasterNotifications);
        MaterialSwitch newItemSwitch = activity.findViewById(R.id.switchNewItemAlerts);
        masterSwitch.setChecked(false);
        assertFalse(session.isNotificationsEnabled());
        assertFalse(newItemSwitch.isEnabled());

        TextInputEditText etApiUrl = activity.findViewById(R.id.etSettingsApiUrl);
        TextInputEditText etPortalUrl = activity.findViewById(R.id.etSettingsPortalUrl);
        etApiUrl.setText("https://campus-api.example.edu/api");
        etPortalUrl.setText("campus.example.edu");
        activity.findViewById(R.id.btnSaveNetworkSettings).performClick();

        assertEquals("https://campus-api.example.edu/api/", session.getApiBaseUrl());
        assertEquals("https://campus.example.edu", session.getCustomWebsiteUrl());
    }

    @Test
    public void filterAndSortItemsFiltersByStatusAndOrdersChronologically() {
        CampusDataSource dataSource = CampusDataSource.getInstance();
        List<CampusItem> all = dataSource.getAllItems();

        List<CampusItem> recovered = dataSource.filterAndSortItems(
                all, "", CampusDataSource.CATEGORY_ALL, CampusItem.STATUS_RECOVERED, true);
        assertFalse(recovered.isEmpty());
        for (CampusItem item : recovered) {
            assertEquals(CampusItem.STATUS_RECOVERED, item.getStatus());
        }

        List<CampusItem> newest = dataSource.filterAndSortItems(
                all, "", CampusDataSource.CATEGORY_ALL, "ALL", true);
        List<CampusItem> oldest = dataSource.filterAndSortItems(
                all, "", CampusDataSource.CATEGORY_ALL, "ALL", false);
        assertTrue(newest.get(0).getDate().compareTo(oldest.get(0).getDate()) >= 0);
    }

    @Test
    public void itemsListActivitySupportsStatusFilterAndDateSortChips() {
        ItemsListActivity activity = Robolectric.buildActivity(ItemsListActivity.class)
                .setup()
                .get();

        RecyclerView rv = activity.findViewById(R.id.rvItems);
        int allCount = rv.getAdapter().getItemCount();

        activity.findViewById(R.id.chipStatusRecovered).performClick();
        int recoveredCount = rv.getAdapter().getItemCount();
        assertTrue(recoveredCount > 0 && recoveredCount <= allCount);

        activity.findViewById(R.id.chipSortDateList).performClick();
        assertEquals(recoveredCount, rv.getAdapter().getItemCount());
    }

    @Test
    public void fileProviderResolvesCapturedPhotoUri() throws Exception {
        File dir = new File(context.getCacheDir(), "captured_photos");
        dir.mkdirs();
        File photo = new File(dir, "test_capture.jpg");
        photo.createNewFile();

        Uri uri = FileProvider.getUriForFile(context, context.getPackageName() + ".fileprovider", photo);
        assertNotNull(uri);
        assertEquals("content", uri.getScheme());
    }
}
