package com.example;

import android.content.Context;

import androidx.test.core.app.ApplicationProvider;

import com.example.models.User;
import com.example.preferences.SessionManager;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35)
public class SessionManagerRobolectricTest {

    private SessionManager sessionManager;

    @Before
    public void setUp() {
        Context context = ApplicationProvider.getApplicationContext();
        sessionManager = new SessionManager(context);
    }

    @Test
    public void sessionPersistsUserMetadataAndClearsOnLogout() {
        User user = new User(
                "usr_009",
                "Taylor Chen",
                "t.chen@campus.edu",
                "hashed_value_unused",
                "EE-2026-88",
                "Dec 2026"
        );
        sessionManager.saveUserSession(user);

        assertTrue(sessionManager.isLoggedIn());
        assertEquals("usr_009", sessionManager.getUserId());
        assertEquals("Taylor Chen", sessionManager.getUserName());
        assertEquals("t.chen@campus.edu", sessionManager.getUserEmail());
        assertNotNull(sessionManager.getCurrentUser());

        // Theme & notification preferences persist across logout
        sessionManager.setThemeMode(SessionManager.THEME_DARK);
        sessionManager.setNotificationsEnabled(false);

        sessionManager.logout();

        assertFalse(sessionManager.isLoggedIn());
        assertNull(sessionManager.getCurrentUser());
        assertEquals("", sessionManager.getUserId());
        assertEquals(SessionManager.THEME_DARK, sessionManager.getThemeMode());
        assertFalse(sessionManager.isNotificationsEnabled());
    }
}
