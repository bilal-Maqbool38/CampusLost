package com.example.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.R;
import com.example.models.User;
import com.example.preferences.SessionManager;
import com.example.utils.EdgeToEdgeHelper;
import com.example.utils.ItemMenuHelper;
import com.example.utils.LocalAuthStore;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/**
 * Displays authenticated user profile details from SessionManager,
 * allows persisting Light/Dark/System theme preferences, password changes, and safe logout.
 */
public class ProfileActivity extends AppCompatActivity {

    private LocalAuthStore authStore;
    private SessionManager sessionManager;
    private TextView tvThemeValue;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);
        EdgeToEdgeHelper.setup(this, findViewById(R.id.profileRoot));

        authStore = new LocalAuthStore(this);
        sessionManager = authStore.getSessionManager();
        User currentUser = sessionManager.getCurrentUser();
        if (currentUser == null) {
            redirectToLogin();
            return;
        }

        MaterialToolbar toolbar = findViewById(R.id.toolbarProfile);
        toolbar.setNavigationOnClickListener(v -> finish());

        TextView tvName = findViewById(R.id.tvProfileName);
        TextView tvEmail = findViewById(R.id.tvProfileEmail);
        TextView tvStudentId = findViewById(R.id.tvProfileStudentId);
        TextView tvMemberSince = findViewById(R.id.tvProfileMemberSince);
        tvThemeValue = findViewById(R.id.tvProfileThemeValue);
        LinearLayout rowTheme = findViewById(R.id.rowProfileTheme);

        tvName.setText(currentUser.getName());
        tvEmail.setText(currentUser.getEmail());
        tvStudentId.setText(currentUser.getStudentId());
        tvMemberSince.setText(currentUser.getCreatedAt());
        updateThemeLabel();

        rowTheme.setOnClickListener(v -> showThemePickerDialog());

        MaterialButton btnChangePassword = findViewById(R.id.btnChangePassword);
        MaterialButton btnLogout = findViewById(R.id.btnLogout);

        btnChangePassword.setOnClickListener(v -> {
            Intent intent = new Intent(ProfileActivity.this, ResetPasswordActivity.class);
            intent.putExtra(ResetPasswordActivity.EXTRA_EMAIL, currentUser.getEmail());
            intent.putExtra(ResetPasswordActivity.EXTRA_REQUIRE_CODE, false);
            startActivity(intent);
        });

        btnLogout.setOnClickListener(v -> ItemMenuHelper.confirmLogout(this, authStore));
    }

    private void updateThemeLabel() {
        int mode = sessionManager.getThemeMode();
        if (mode == SessionManager.THEME_LIGHT) {
            tvThemeValue.setText(R.string.theme_light);
        } else if (mode == SessionManager.THEME_DARK) {
            tvThemeValue.setText(R.string.theme_dark);
        } else {
            tvThemeValue.setText(R.string.theme_system);
        }
    }

    private void showThemePickerDialog() {
        String[] options = {
                getString(R.string.theme_system),
                getString(R.string.theme_light),
                getString(R.string.theme_dark)
        };
        int current = sessionManager.getThemeMode();
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.choose_theme_title)
                .setSingleChoiceItems(options, current, (dialog, which) -> {
                    sessionManager.setThemeMode(which);
                    updateThemeLabel();
                    Toast.makeText(this, R.string.theme_saved_notice, Toast.LENGTH_SHORT).show();
                    dialog.dismiss();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void redirectToLogin() {
        Intent intent = new Intent(ProfileActivity.this, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
