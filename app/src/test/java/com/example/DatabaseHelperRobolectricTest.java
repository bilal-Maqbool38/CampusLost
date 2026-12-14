package com.example;

import android.content.Context;

import androidx.test.core.app.ApplicationProvider;

import com.example.database.DatabaseHelper;
import com.example.models.CampusItem;
import com.example.models.RecoveryRequest;
import com.example.models.User;
import com.example.utils.PasswordUtils;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35)
public class DatabaseHelperRobolectricTest {

    private DatabaseHelper dbHelper;

    @Before
    public void setUp() {
        Context context = ApplicationProvider.getApplicationContext();
        dbHelper = new DatabaseHelper(context);
    }

    @Test
    public void seededCategoriesUsersAndItemsExist() {
        assertTrue(dbHelper.getAllCategories().size() >= 6);

        User demo = dbHelper.getUserByEmail("student@campus.edu");
        assertNotNull(demo);
        assertTrue(PasswordUtils.verifyPassword("Campus@123", demo.getPasswordHash()));

        List<CampusItem> items = dbHelper.queryItems(null, null, null, null);
        assertTrue(items.size() >= 6);
    }

    @Test
    public void itemCrudSearchAndRecoveryRequestsPersistInSqlite() {
        CampusItem item = new CampusItem(
                "itm_sqlite_test",
                "Sony Noise Canceling Headphones",
                "Black WH-1000XM5 headphones in gray case",
                "Electronics",
                CampusItem.TYPE_LOST,
                "Engineering Building Room 101",
                "",
                "2026-12-14",
                CampusItem.STATUS_OPEN,
                "usr_demo_001",
                "Alex Morgan",
                "student@campus.edu"
        );
        assertTrue(dbHelper.insertOrUpdateItem(item, DatabaseHelper.SYNC_PENDING_CREATE));

        List<CampusItem> searchMatches = dbHelper.queryItems(CampusItem.TYPE_LOST, null, "Sony", "Electronics");
        assertEquals(1, searchMatches.size());
        assertEquals("Sony Noise Canceling Headphones", searchMatches.get(0).getTitle());

        RecoveryRequest req = dbHelper.insertRecoveryRequest(
                "itm_sqlite_test", "usr_002", "Sam Lee", "Found at desk 4!");
        assertNotNull(req);
        assertEquals(1, dbHelper.getRecoveryRequestsForItem("itm_sqlite_test").size());

        assertTrue(dbHelper.markItemRecovered("itm_sqlite_test", DatabaseHelper.SYNC_PENDING_UPDATE));
        assertTrue(dbHelper.getItemById("itm_sqlite_test").isRecovered());

        assertTrue(dbHelper.deleteItemPermanently("itm_sqlite_test"));
        assertNull(dbHelper.getItemById("itm_sqlite_test"));
        // Cascade delete removes recovery requests for deleted item
        assertEquals(0, dbHelper.getRecoveryRequestsForItem("itm_sqlite_test").size());
    }

    @Test
    public void parameterizedSearchSafelyHandlesSpecialCharacters() {
        List<CampusItem> safeResults = dbHelper.queryItems(null, null, "' OR '1'='1", null);
        assertFalse(safeResults.size() > 0);
    }
}
