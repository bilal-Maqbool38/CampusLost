package com.example.activities;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.R;
import com.example.models.User;
import com.example.utils.EdgeToEdgeHelper;
import com.example.utils.LocalAuthStore;
import com.example.utils.PasswordUtils;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

/**
 * Handles student login with input validation, show/hide password toggle,
 * explicit navigation to registration/recovery, and demo credentials support.
 */
public class LoginActivity extends AppCompatActivity {

    private TextInputLayout tilEmail;
    private TextInputLayout tilPassword;
    private TextInputEditText etEmail;
    private TextInputEditText etPassword;
    private TextView tvError;
    private LocalAuthStore authStore;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);
        EdgeToEdgeHelper.setup(this, findViewById(R.id.loginRoot));

        authStore = new LocalAuthStore(this);
        if (authStore.isLoggedIn()) {
            navigateToDashboard();
            return;
        }

        tilEmail = findViewById(R.id.tilLoginEmail);
        tilPassword = findViewById(R.id.tilLoginPassword);
        etEmail = findViewById(R.id.etLoginEmail);
        etPassword = findViewById(R.id.etLoginPassword);
        tvError = findViewById(R.id.tvLoginError);

        MaterialButton btnLogin = findViewById(R.id.btnLogin);
        MaterialButton btnDemoLogin = findViewById(R.id.btnDemoLogin);
        TextView tvForgotPassword = findViewById(R.id.tvForgotPassword);
        TextView tvRegisterLink = findViewById(R.id.tvRegisterLink);

        btnLogin.setOnClickListener(v -> attemptLogin());

        btnDemoLogin.setOnClickListener(v -> {
            etEmail.setText("student@campus.edu");
            etPassword.setText("Campus@123");
            attemptLogin();
        });

        tvForgotPassword.setOnClickListener(v -> {
            Intent intent = new Intent(LoginActivity.this, ForgotPasswordActivity.class);
            String currentEmail = etEmail.getText() != null ? etEmail.getText().toString().trim() : "";
            if (!currentEmail.isEmpty()) {
                intent.putExtra(ForgotPasswordActivity.EXTRA_EMAIL, currentEmail);
            }
            startActivity(intent);
        });

        tvRegisterLink.setOnClickListener(v ->
                startActivity(new Intent(LoginActivity.this, RegisterActivity.class)));
    }

    private void attemptLogin() {
        clearErrors();

        String email = etEmail.getText() != null ? etEmail.getText().toString().trim() : "";
        String password = etPassword.getText() != null ? etPassword.getText().toString() : "";

        if (TextUtils.isEmpty(email)) {
            tilEmail.setError(getString(R.string.error_empty_email));
            etEmail.requestFocus();
            return;
        }
        if (!PasswordUtils.isValidEmail(email)) {
            tilEmail.setError(getString(R.string.error_invalid_email));
            etEmail.requestFocus();
            return;
        }
        if (TextUtils.isEmpty(password)) {
            tilPassword.setError(getString(R.string.error_empty_password));
            etPassword.requestFocus();
            return;
        }

        User authenticatedUser = authStore.login(email, password);
        if (authenticatedUser == null) {
            tvError.setText(R.string.error_invalid_credentials);
            tvError.setVisibility(View.VISIBLE);
            return;
        }

        Toast.makeText(this, R.string.login_success, Toast.LENGTH_SHORT).show();
        navigateToDashboard();
    }

    private void clearErrors() {
        tilEmail.setError(null);
        tilPassword.setError(null);
        tvError.setVisibility(View.GONE);
    }

    private void navigateToDashboard() {
        Intent intent = new Intent(LoginActivity.this, DashboardActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
