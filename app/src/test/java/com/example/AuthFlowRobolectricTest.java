package com.example;

import android.content.Context;

import androidx.test.core.app.ApplicationProvider;

import com.example.models.User;
import com.example.utils.LocalAuthStore;
import com.example.utils.PasswordUtils;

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
public class AuthFlowRobolectricTest {

    private Context context;
    private LocalAuthStore authStore;

    @Before
    public void setUp() {
        context = ApplicationProvider.getApplicationContext();
        authStore = new LocalAuthStore(context);
    }

    @Test
    public void appNameMatchesCampusLostFound() {
        assertEquals("CampusLostFound", context.getString(R.string.app_name));
    }

    @Test
    public void passwordHashingIsDeterministicAndNonPlaintext() {
        String hash = PasswordUtils.hashPassword("Campus@123");
        assertFalse(hash.contains("Campus@123"));
        assertTrue(PasswordUtils.verifyPassword("Campus@123", hash));
        assertFalse(PasswordUtils.verifyPassword("WrongPass", hash));
    }

    @Test
    public void registerLoginRecoverResetAndLogoutFlowWorks() {
        // Seeded demo login works
        User demoUser = authStore.login("student@campus.edu", "Campus@123");
        assertNotNull(demoUser);
        assertTrue(authStore.isLoggedIn());

        // Logout clears session
        authStore.logout();
        assertFalse(authStore.isLoggedIn());

        // Register new user
        User newUser = authStore.register("Jamie Lee", "jamie@campus.edu", "Secret99", "ENG-2026");
        assertNotNull(newUser);
        assertTrue(authStore.isLoggedIn());

        // Invalid login rejected
        authStore.logout();
        assertNull(authStore.login("jamie@campus.edu", "WrongPassword"));

        // Forgot & Reset password flow
        String code = authStore.createRecoveryCode("jamie@campus.edu");
        assertNotNull(code);
        assertTrue(authStore.verifyRecoveryCode("jamie@campus.edu", code));
        assertTrue(authStore.updatePassword("jamie@campus.edu", "NewSecret88"));

        // Old password fails, new password succeeds
        assertNull(authStore.login("jamie@campus.edu", "Secret99"));
        assertNotNull(authStore.login("jamie@campus.edu", "NewSecret88"));
    }
}
