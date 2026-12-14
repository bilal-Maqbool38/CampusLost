package com.example;

import com.example.adapters.CategoriesAdapter;
import com.example.adapters.FoundItemsAdapter;
import com.example.adapters.LostItemsAdapter;
import com.example.adapters.MyReportsAdapter;
import com.example.models.CampusItem;
import com.example.repositories.CampusDataSource;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35)
public class ItemsAdaptersRobolectricTest {

    @Test
    public void adaptersReflectFilteredLostFoundAndMyReportsData() {
        CampusDataSource ds = CampusDataSource.getInstance();

        List<CampusItem> lost = ds.getLostItems();
        List<CampusItem> found = ds.getFoundItems();
        List<CampusItem> mine = ds.getMyReports("usr_demo_001");

        LostItemsAdapter lostAdapter = new LostItemsAdapter(lost, null);
        FoundItemsAdapter foundAdapter = new FoundItemsAdapter(found, null);
        MyReportsAdapter myAdapter = new MyReportsAdapter(mine, null);
        CategoriesAdapter categoriesAdapter = new CategoriesAdapter(ds.getCategories(), null);

        assertTrue(lostAdapter.getItemCount() >= 2);
        assertTrue(foundAdapter.getItemCount() >= 2);
        assertTrue(myAdapter.getItemCount() >= 1);
        assertTrue(categoriesAdapter.getItemCount() >= 5);

        List<CampusItem> filteredElectronics = ds.filterItems(ds.getAllItems(), "Charger", "Electronics");
        assertEquals(1, filteredElectronics.size());
        assertEquals("MacBook Air USB-C Charger", filteredElectronics.get(0).getTitle());

        List<CampusItem> emptySearch = ds.filterItems(ds.getAllItems(), "NonExistentXYZ", "All");
        assertTrue(emptySearch.isEmpty());
    }

    @Test
    public void addRecoverAndDeleteItemUpdatesDataSource() {
        CampusDataSource ds = CampusDataSource.getInstance();
        CampusItem added = ds.addItem(new CampusItem(
                "",
                "Blue Umbrella",
                "Foldable umbrella near Library Gate",
                "Accessories",
                CampusItem.TYPE_FOUND,
                "Library Gate",
                "",
                "2026-12-14",
                CampusItem.STATUS_OPEN,
                "usr_demo_001",
                "Alex Morgan",
                "student@campus.edu"
        ));

        assertNotNull(added.getItemId());
        assertFalse(added.isRecovered());
        assertTrue(ds.markAsRecovered(added.getItemId()));
        assertTrue(ds.findById(added.getItemId()).isRecovered());
        assertTrue(ds.deleteItem(added.getItemId()));
    }
}
