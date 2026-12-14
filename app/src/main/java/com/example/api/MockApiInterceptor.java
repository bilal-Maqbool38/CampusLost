package com.example.api;

import com.example.models.CampusItem;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.io.IOException;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import okhttp3.Interceptor;
import okhttp3.MediaType;
import okhttp3.Protocol;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;
import okio.Buffer;

/**
 * Built-in demonstration HTTP mock interceptor allowing Retrofit calls (GET/POST/PUT/PATCH/DELETE)
 * to execute real HTTP serialization/deserialization without requiring an external server online.
 * Disabled automatically when pointing to a live Node.js or production server.
 */
public class MockApiInterceptor implements Interceptor {

    private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");
    private final Gson gson = new Gson();
    private final Map<String, CampusItem> remoteStore = new HashMap<>();

    public MockApiInterceptor() {
        CampusItem remoteSample = new CampusItem(
                "itm_remote_201",
                "Wireless Logitech Mouse",
                "Dark gray MX Anywhere mouse found near Library Printer Station 2.",
                "Electronics",
                CampusItem.TYPE_FOUND,
                "Main Library - 1st Floor Print Zone",
                "",
                "2026-12-14",
                CampusItem.STATUS_OPEN,
                "usr_remote_01",
                "Campus Security Desk",
                "security@campus.edu"
        );
        remoteStore.put(remoteSample.getItemId(), remoteSample);
    }

    @Override
    public Response intercept(Chain chain) throws IOException {
        Request request = chain.request();
        String method = request.method();
        String path = request.url().encodedPath();

        String jsonResponse;
        int statusCode = 200;

        if (path.endsWith("/auth/login") || path.endsWith("/auth/register")) {
            Map<String, Object> payload = new HashMap<>();
            payload.put("token", "demo_jwt_token_campus_2026");
            payload.put("email", "student@campus.edu");
            jsonResponse = gson.toJson(new ApiResponse<>(true, "Authenticated", payload, null));
        } else if (path.endsWith("/items") && "GET".equalsIgnoreCase(method)) {
            List<CampusItem> list = new ArrayList<>(remoteStore.values());
            jsonResponse = gson.toJson(new ApiResponse<>(true, "Fetched items", list, null));
        } else if (path.endsWith("/items") && "POST".equalsIgnoreCase(method)) {
            CampusItem created = readItemBody(request);
            if (created != null) {
                remoteStore.put(created.getItemId(), created);
            }
            statusCode = 201;
            jsonResponse = gson.toJson(new ApiResponse<>(true, "Item created", created, null));
        } else if (path.contains("/items/") && path.endsWith("/recover") && "PATCH".equalsIgnoreCase(method)) {
            String id = extractIdBefore(path, "/recover");
            CampusItem existing = remoteStore.get(id);
            if (existing != null) {
                existing.setStatus(CampusItem.STATUS_RECOVERED);
            }
            jsonResponse = gson.toJson(new ApiResponse<>(true, "Marked recovered", existing, null));
        } else if (path.contains("/items/") && "PUT".equalsIgnoreCase(method)) {
            CampusItem updated = readItemBody(request);
            if (updated != null) {
                remoteStore.put(updated.getItemId(), updated);
            }
            jsonResponse = gson.toJson(new ApiResponse<>(true, "Item updated", updated, null));
        } else if (path.contains("/items/") && "DELETE".equalsIgnoreCase(method)) {
            String id = path.substring(path.lastIndexOf('/') + 1);
            remoteStore.remove(id);
            jsonResponse = gson.toJson(new ApiResponse<>(true, "Item deleted", null, null));
        } else {
            Type mapType = new TypeToken<ApiResponse<Object>>() {}.getType();
            jsonResponse = gson.toJson(new ApiResponse<>(true, "OK", null, null), mapType);
        }

        return new Response.Builder()
                .request(request)
                .protocol(Protocol.HTTP_1_1)
                .code(statusCode)
                .message("OK")
                .body(ResponseBody.create(jsonResponse, JSON))
                .build();
    }

    private CampusItem readItemBody(Request request) throws IOException {
        if (request.body() == null) return null;
        Buffer buffer = new Buffer();
        request.body().writeTo(buffer);
        return gson.fromJson(buffer.readUtf8(), CampusItem.class);
    }

    private String extractIdBefore(String path, String suffix) {
        String trimmed = path.substring(0, path.length() - suffix.length());
        return trimmed.substring(trimmed.lastIndexOf('/') + 1);
    }
}
