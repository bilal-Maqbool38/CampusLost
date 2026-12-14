package com.example.activities;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import androidx.appcompat.app.AppCompatActivity;

import com.example.R;
import com.example.utils.EdgeToEdgeHelper;
import com.example.utils.LocalAuthStore;

/**
 * Branded launcher screen that checks authentication state and routes
 * either to DashboardActivity (if already signed in) or LoginActivity.
 */
public class SplashActivity extends AppCompatActivity {

    private static final long SPLASH_DELAY_MS = 1400L;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private Runnable navigationRunnable;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);
        EdgeToEdgeHelper.setup(this, findViewById(R.id.splashRoot));

        LocalAuthStore authStore = new LocalAuthStore(this);
        navigationRunnable = () -> {
            Intent nextIntent;
            if (authStore.isLoggedIn()) {
                nextIntent = new Intent(SplashActivity.this, DashboardActivity.class);
            } else {
                nextIntent = new Intent(SplashActivity.this, LoginActivity.class);
            }
            startActivity(nextIntent);
            finish();
        };
        handler.postDelayed(navigationRunnable, SPLASH_DELAY_MS);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (navigationRunnable != null) {
            handler.removeCallbacks(navigationRunnable);
        }
    }
}
