package com.example.api;

import com.example.models.CampusItem;
import com.example.models.RecoveryRequest;

import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.PATCH;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Path;
import retrofit2.http.Query;

/**
 * Retrofit REST service interface defining all CampusLostFound API endpoints.
 */
public interface ApiService {

    @POST("auth/login")
    Call<ApiResponse<Map<String, Object>>> login(@Body AuthRequest request);

    @POST("auth/register")
    Call<ApiResponse<Map<String, Object>>> register(@Body AuthRequest request);

    @GET("items")
    Call<ApiResponse<List<CampusItem>>> getItems(
            @Query("type") String type,
            @Query("category") String category,
            @Query("q") String query
    );

    @GET("items/{id}")
    Call<ApiResponse<CampusItem>> getItemById(@Path("id") String itemId);

    @POST("items")
    Call<ApiResponse<CampusItem>> createItem(@Body CampusItem item);

    @PUT("items/{id}")
    Call<ApiResponse<CampusItem>> updateItem(@Path("id") String itemId, @Body CampusItem item);

    @PATCH("items/{id}/recover")
    Call<ApiResponse<CampusItem>> markAsRecovered(@Path("id") String itemId);

    @DELETE("items/{id}")
    Call<ApiResponse<Void>> deleteItem(@Path("id") String itemId);

    @POST("items/{id}/recovery-requests")
    Call<ApiResponse<RecoveryRequest>> submitRecoveryRequest(
            @Path("id") String itemId,
            @Body Map<String, String> payload
    );
}
