package com.example.repositories;

import android.content.Context;
import android.util.Log;

import com.example.api.ApiClient;
import com.example.api.ApiResponse;
import com.example.api.ApiService;
import com.example.models.CampusItem;

import java.io.IOException;
import java.util.Collections;
import java.util.List;

import retrofit2.Response;

/**
 * Connects Retrofit REST web services with SyncRepository so offline SQLite changes
 * synchronize cleanly with the remote API (with graceful local fallback on network/server failure).
 */
public class ItemRepository implements SyncRepository.RemoteSyncDelegate {

    private static final String TAG = "ItemRepository";
    private final Context appContext;

    public ItemRepository(Context context) {
        this.appContext = context.getApplicationContext();
    }

    @Override
    public boolean pushCreateOrUpdate(CampusItem item) {
        ApiService api = ApiClient.getService(appContext);
        try {
            Response<ApiResponse<CampusItem>> response = api.createItem(item).execute();
            return response.isSuccessful() && response.body() != null && response.body().isSuccess();
        } catch (IOException e) {
            Log.w(TAG, "Remote push failed, keeping local SQLite pending sync: " + e.getMessage());
            return false;
        }
    }

    @Override
    public boolean pushDelete(String itemId) {
        ApiService api = ApiClient.getService(appContext);
        try {
            Response<ApiResponse<Void>> response = api.deleteItem(itemId).execute();
            return response.isSuccessful();
        } catch (IOException e) {
            Log.w(TAG, "Remote delete failed, keeping local SQLite pending delete: " + e.getMessage());
            return false;
        }
    }

    @Override
    public List<CampusItem> pullRemoteItems() {
        ApiService api = ApiClient.getService(appContext);
        try {
            Response<ApiResponse<List<CampusItem>>> response = api.getItems(null, null, null).execute();
            if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                return response.body().getData();
            }
        } catch (IOException e) {
            Log.w(TAG, "Remote fetch failed, using cached SQLite records: " + e.getMessage());
        }
        return Collections.emptyList();
    }
}
