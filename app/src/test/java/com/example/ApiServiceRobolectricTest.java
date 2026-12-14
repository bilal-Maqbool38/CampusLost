package com.example;

import android.content.Context;

import androidx.test.core.app.ApplicationProvider;

import com.example.api.ApiClient;
import com.example.api.ApiResponse;
import com.example.api.ApiService;
import com.example.api.AuthRequest;
import com.example.models.CampusItem;
import com.example.preferences.SessionManager;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.List;
import java.util.Map;

import retrofit2.Response;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35)
public class ApiServiceRobolectricTest {

    private ApiService apiService;

    @Before
    public void setUp() {
        Context context = ApplicationProvider.getApplicationContext();
        new SessionManager(context).setUseMockApi(true);
        ApiClient.reset();
        apiService = ApiClient.getService(context);
    }

    @Test
    public void retrofitEndpointsExecuteGetPostPutPatchDeleteAndAuth() throws Exception {
        Response<ApiResponse<Map<String, Object>>> loginRes =
                apiService.login(new AuthRequest("student@campus.edu", "Campus@123")).execute();
        assertTrue(loginRes.isSuccessful());
        assertNotNull(loginRes.body());
        assertTrue(loginRes.body().isSuccess());

        CampusItem item = new CampusItem(
                "itm_api_01",
                "Retrofit Test Umbrella",
                "Black compact umbrella",
                "Accessories",
                CampusItem.TYPE_FOUND,
                "Library Stairs",
                "",
                "2026-12-14",
                CampusItem.STATUS_OPEN,
                "usr_demo_001",
                "Alex Morgan",
                "student@campus.edu"
        );

        Response<ApiResponse<CampusItem>> postRes = apiService.createItem(item).execute();
        assertTrue(postRes.isSuccessful());
        assertEquals("Retrofit Test Umbrella", postRes.body().getData().getTitle());

        Response<ApiResponse<List<CampusItem>>> getRes = apiService.getItems(null, null, null).execute();
        assertTrue(getRes.isSuccessful());
        assertTrue(getRes.body().getData().size() >= 2);

        item.setLocation("Main Library Front Desk");
        Response<ApiResponse<CampusItem>> putRes = apiService.updateItem("itm_api_01", item).execute();
        assertTrue(putRes.isSuccessful());
        assertEquals("Main Library Front Desk", putRes.body().getData().getLocation());

        Response<ApiResponse<CampusItem>> patchRes = apiService.markAsRecovered("itm_api_01").execute();
        assertTrue(patchRes.isSuccessful());
        assertEquals(CampusItem.STATUS_RECOVERED, patchRes.body().getData().getStatus());

        Response<ApiResponse<Void>> delRes = apiService.deleteItem("itm_api_01").execute();
        assertTrue(delRes.isSuccessful());
    }
}
