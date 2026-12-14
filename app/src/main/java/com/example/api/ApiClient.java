package com.example.api;

import android.content.Context;

import com.example.preferences.SessionManager;

import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

/**
 * Retrofit singleton factory configured with timeouts, logging, and dynamic base URL.
 */
public final class ApiClient {

    private static final int TIMEOUT_SECONDS = 15;
    private static Retrofit retrofit;
    private static String activeBaseUrl = "";
    private static boolean activeMockMode = true;

    private ApiClient() {
    }

    public static synchronized ApiService getService(Context context) {
        SessionManager sessionManager = new SessionManager(context);
        String baseUrl = sessionManager.getApiBaseUrl();
        if (!baseUrl.endsWith("/")) {
            baseUrl = baseUrl + "/";
        }
        boolean useMock = sessionManager.isUseMockApi();

        if (retrofit == null || !baseUrl.equals(activeBaseUrl) || useMock != activeMockMode) {
            activeBaseUrl = baseUrl;
            activeMockMode = useMock;
            retrofit = buildRetrofit(baseUrl, useMock);
        }
        return retrofit.create(ApiService.class);
    }

    public static synchronized void reset() {
        retrofit = null;
    }

    private static Retrofit buildRetrofit(String baseUrl, boolean useMock) {
        HttpLoggingInterceptor logging = new HttpLoggingInterceptor();
        logging.setLevel(HttpLoggingInterceptor.Level.BASIC);

        OkHttpClient.Builder clientBuilder = new OkHttpClient.Builder()
                .connectTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .readTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .writeTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .addInterceptor(logging);

        if (useMock) {
            clientBuilder.addInterceptor(new MockApiInterceptor());
        }

        return new Retrofit.Builder()
                .baseUrl(baseUrl)
                .client(clientBuilder.build())
                .addConverterFactory(GsonConverterFactory.create())
                .build();
    }
}
