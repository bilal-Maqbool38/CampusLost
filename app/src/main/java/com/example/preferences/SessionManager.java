package com.example.preferences;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.appcompat.app.AppCompatDelegate;

import com.example.models.User;

/**
 * Reusable SharedPreferences manager for CampusLostFound.
 * Handles persistent login session state, non-sensitive user profile metadata,
 * Light/Dark/System theme preferences, notification settings, and sync metadata.
 * Plaintext passwords are never stored in SharedPreferences.
 */
public class SessionManager {

    private static final String PREF_NAME = "campus_lost_found_session_prefs";

    private static final String KEY_IS_LOGGED_IN = "is_logged_in";
    private static final String KEY_REMEMBER_SESSION = "remember_session";
    private static final String KEY_USER_ID = "user_id";
    private static final String KEY_USER_NAME = "user_name";
    private static final String KEY_USER_EMAIL = "user_email";
    private static final String KEY_STUDENT_ID = "student_id";
    private static final String KEY_CREATED_AT = "created_at";

    private static final String KEY_THEME_MODE = "theme_mode";
    private static final String KEY_NOTIFICATIONS_ENABLED = "notifications_enabled";
    private static final String KEY_NEW_ITEM_ALERTS = "new_item_alerts";
    private static final String KEY_RECOVERY_ALERTS = "recovery_alerts";
    private static final String KEY_LAST_SYNC_TIME = "last_sync_time";
    private static final String KEY_WEBSITE_URL = "custom_website_url";
    private static final String KEY_API_BASE_URL = "api_base_url";
    private static final String KEY_USE_MOCK_API = "use_mock_api";

    public static final int THEME_SYSTEM = 0;
    public static final int THEME_LIGHT = 1;
    public static final int THEME_DARK = 2;

    private final SharedPreferences prefs;

    public SessionManager(Context context) {
        this.prefs = context.getApplicationContext()
                .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public void saveUserSession(User user) {
        if (user == null) return;
        prefs.edit()
                .putBoolean(KEY_IS_LOGGED_IN, true)
                .putString(KEY_USER_ID, user.getUserId())
                .putString(KEY_USER_NAME, user.getName())
                .putString(KEY_USER_EMAIL, user.getEmail())
                .putString(KEY_STUDENT_ID, user.getStudentId())
                .putString(KEY_CREATED_AT, user.getCreatedAt())
                .apply();
    }

    public boolean isLoggedIn() {
        return prefs.getBoolean(KEY_IS_LOGGED_IN, false)
                && !getUserId().isEmpty()
                && !getUserEmail().isEmpty();
    }

    public void setRememberSession(boolean remember) {
        prefs.edit().putBoolean(KEY_REMEMBER_SESSION, remember).apply();
    }

    public boolean isRememberSession() {
        return prefs.getBoolean(KEY_REMEMBER_SESSION, true);
    }

    public String getUserId() {
        return prefs.getString(KEY_USER_ID, "");
    }

    public String getUserName() {
        return prefs.getString(KEY_USER_NAME, "");
    }

    public String getUserEmail() {
        return prefs.getString(KEY_USER_EMAIL, "");
    }

    public String getStudentId() {
        return prefs.getString(KEY_STUDENT_ID, "CAMPUS-2026");
    }

    public String getCreatedAt() {
        return prefs.getString(KEY_CREATED_AT, "2026");
    }

    public User getCurrentUser() {
        if (!isLoggedIn()) {
            return null;
        }
        return new User(
                getUserId(),
                getUserName(),
                getUserEmail(),
                "",
                getStudentId(),
                getCreatedAt()
        );
    }

    /**
     * Clears authentication session fields on logout while preserving app preferences
     * such as theme selection and notification settings.
     */
    public void logout() {
        prefs.edit()
                .putBoolean(KEY_IS_LOGGED_IN, false)
                .remove(KEY_USER_ID)
                .remove(KEY_USER_NAME)
                .remove(KEY_USER_EMAIL)
                .remove(KEY_STUDENT_ID)
                .remove(KEY_CREATED_AT)
                .apply();
    }

    public void setThemeMode(int themeMode) {
        prefs.edit().putInt(KEY_THEME_MODE, themeMode).apply();
        applySavedTheme();
    }

    public int getThemeMode() {
        return prefs.getInt(KEY_THEME_MODE, THEME_SYSTEM);
    }

    public void applySavedTheme() {
        int mode = getThemeMode();
        if (mode == THEME_LIGHT) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        } else if (mode == THEME_DARK) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
        } else {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
        }
    }

    public void setNotificationsEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_NOTIFICATIONS_ENABLED, enabled).apply();
    }

    public boolean isNotificationsEnabled() {
        return prefs.getBoolean(KEY_NOTIFICATIONS_ENABLED, true);
    }

    public void setNewItemAlertsEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_NEW_ITEM_ALERTS, enabled).apply();
    }

    public boolean isNewItemAlertsEnabled() {
        return prefs.getBoolean(KEY_NEW_ITEM_ALERTS, true);
    }

    public void setRecoveryAlertsEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_RECOVERY_ALERTS, enabled).apply();
    }

    public boolean isRecoveryAlertsEnabled() {
        return prefs.getBoolean(KEY_RECOVERY_ALERTS, true);
    }

    public void setLastSyncTime(String isoOrFormattedTime) {
        prefs.edit().putString(KEY_LAST_SYNC_TIME, isoOrFormattedTime).apply();
    }

    public String getLastSyncTime() {
        return prefs.getString(KEY_LAST_SYNC_TIME, "Not synced yet");
    }

    public void setCustomWebsiteUrl(String url) {
        prefs.edit().putString(KEY_WEBSITE_URL, url).apply();
    }

    public String getCustomWebsiteUrl() {
        return prefs.getString(KEY_WEBSITE_URL, "https://www.wikipedia.org");
    }

    public void setApiBaseUrl(String baseUrl) {
        prefs.edit().putString(KEY_API_BASE_URL, baseUrl).apply();
    }

    public String getApiBaseUrl() {
        return prefs.getString(KEY_API_BASE_URL, "http://10.0.2.2:3000/api/");
    }

    public void setUseMockApi(boolean useMock) {
        prefs.edit().putBoolean(KEY_USE_MOCK_API, useMock).apply();
    }

    public boolean isUseMockApi() {
        return prefs.getBoolean(KEY_USE_MOCK_API, true);
    }
}
