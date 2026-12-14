package com.example;

import android.content.Context;

import androidx.test.core.app.ApplicationProvider;

import com.example.database.DatabaseHelper;
import com.example.models.CampusItem;
import com.example.repositories.CampusDataSource;
import com.example.repositories.SyncRepository;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35)
public class OfflineSyncRobolectricTest {

    private Context context;
    private CampusDataSource dataSource;
    private DatabaseHelper dbHelper;
    private SyncRepository syncRepository;

    @Before
    public void setUp() {
        context = ApplicationProvider.getApplicationContext();
        CampusDataSource.init(context);
        dataSource = CampusDataSource.getInstance();
        dbHelper = DatabaseHelper.getInstance(context);
        syncRepository = new SyncRepository(context);
    }

    @Test
    public void offlineMutationsQueueAndSyncWithoutDuplicates() {
        CampusItem item = dataSource.addItem(new CampusItem(
                "itm_offline_01",
                "Offline Student Backpack",
                "Dark gray backpack queued while offline",
                "Keys & Bags",
                CampusItem.TYPE_LOST,
                "Art Building Atrium",
                "",
                "2026-12-14",
                CampusItem.STATUS_OPEN,
                "usr_demo_001",
                "Alex Morgan",
                "student@campus.edu"
        ));

        assertEquals(DatabaseHelper.SYNC_PENDING_CREATE, dbHelper.getItemSyncStatus(item.getItemId()));
        assertTrue(syncRepository.getPendingSyncCount() >= 1);

        // Attach test delegate and synchronize
        SyncRepository.setRemoteDelegate(new SyncRepository.RemoteSyncDelegate() {
            @Override
            public boolean pushCreateOrUpdate(CampusItem pushed) {
                return true;
            }

            @Override
            public boolean pushDelete(String itemId) {
                return true;
            }

            @Override
            public List<CampusItem> pullRemoteItems() {
                return Collections.singletonList(item);
            }
        });

        SyncRepository.SyncResult result = syncRepository.synchronizeNow();
        assertTrue(result.success);
        assertEquals(0, syncRepository.getPendingSyncCount());
        assertEquals(DatabaseHelper.SYNC_SYNCED, dbHelper.getItemSyncStatus(item.getItemId()));

        // Clean up delegate & test row
        SyncRepository.setRemoteDelegate(null);
        dbHelper.deleteItemPermanently(item.getItemId());
    }
}
