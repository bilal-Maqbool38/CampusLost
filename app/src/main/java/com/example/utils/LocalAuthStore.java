package com.example.utils;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.database.DatabaseHelper;
import com.example.models.User;
import com.example.preferences.SessionManager;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.Random;
import java.util.UUID;

/**
 * Authenticates users against the SQLite Users table (using SHA-256 hashes)
 * and delegates persistent session state to SessionManager.
 */
public class LocalAuthStore {

    private static final String PREF_RESET = "campus_lost_found_reset";
    private static final String KEY_RESET_EMAIL = "pending_reset_email";
    private static final String KEY_RESET_CODE = "pending_reset_code";

    private final DatabaseHelper dbHelper;
    private final SharedPreferences resetPrefs;
    private final SessionManager sessionManager;

    public LocalAuthStore(Context context) {
        Context appContext = context.getApplicationContext();
        this.dbHelper = DatabaseHelper.getInstance(appContext);
        this.resetPrefs = appContext.getSharedPreferences(PREF_RESET, Context.MODE_PRIVATE);
        this.sessionManager = new SessionManager(appContext);
    }

    public SessionManager getSessionManager() {
        return sessionManager;
    }

    public boolean isLoggedIn() {
        return sessionManager.isLoggedIn();
    }

    public User getCurrentUser() {
        return sessionManager.getCurrentUser();
    }

    public User login(String email, String rawPassword) {
        if (email == null || rawPassword == null) {
            return null;
        }
        User user = dbHelper.getUserByEmail(email);
        if (user != null && PasswordUtils.verifyPassword(rawPassword, user.getPasswordHash())) {
            startSession(user);
            return user;
        }
        return null;
    }

    public boolean isEmailRegistered(String email) {
        return dbHelper.getUserByEmail(email) != null;
    }

    public User register(String fullName, String email, String rawPassword, String studentId) {
        if (isEmailRegistered(email)) {
            return null;
        }
        String cleanStudentId = (studentId == null || studentId.trim().isEmpty())
                ? "CAMPUS-" + (1000 + new Random().nextInt(9000))
                : studentId.trim();
        String createdAt = new SimpleDateFormat("MMM yyyy", Locale.US).format(new Date());
        User user = new User(
                "usr_" + UUID.randomUUID().toString().substring(0, 8),
                fullName.trim(),
                email.trim().toLowerCase(Locale.US),
                PasswordUtils.hashPassword(rawPassword),
                cleanStudentId,
                createdAt
        );
        if (dbHelper.insertUser(user)) {
            startSession(user);
            return user;
        }
        return null;
    }

    public String createRecoveryCode(String email) {
        if (!isEmailRegistered(email)) {
            return null;
        }
        String code = String.format(Locale.US, "%06d", 100000 + new Random().nextInt(900000));
        resetPrefs.edit()
                .putString(KEY_RESET_EMAIL, email.trim().toLowerCase(Locale.US))
                .putString(KEY_RESET_CODE, code)
                .apply();
        return code;
    }

    public boolean verifyRecoveryCode(String email, String code) {
        String expectedEmail = resetPrefs.getString(KEY_RESET_EMAIL, "");
        String expectedCode = resetPrefs.getString(KEY_RESET_CODE, "");
        return email != null
                && code != null
                && expectedEmail.equalsIgnoreCase(email.trim())
                && expectedCode.equals(code.trim());
    }

    public boolean updatePassword(String email, String newRawPassword) {
        if (email == null || newRawPassword == null) {
            return false;
        }
        boolean updated = dbHelper.updateUserPassword(email, PasswordUtils.hashPassword(newRawPassword));
        if (updated) {
            resetPrefs.edit()
                    .remove(KEY_RESET_EMAIL)
                    .remove(KEY_RESET_CODE)
                    .apply();
        }
        return updated;
    }

    public void startSession(User user) {
        sessionManager.saveUserSession(user);
    }

    public void logout() {
        sessionManager.logout();
    }
}
