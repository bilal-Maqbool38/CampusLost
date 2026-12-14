package com.example.activities;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.R;
import com.example.utils.EdgeToEdgeHelper;
import com.example.utils.LocalAuthStore;
import com.example.utils.PasswordUtils;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

/**
 * Allows the user to validate their recovery code (when arriving from ForgotPasswordActivity)
 * or update their password from ProfileActivity.
 */
public class ResetPasswordActivity extends AppCompatActivity {

    public static final String EXTRA_EMAIL = "extra_email";
    public static final String EXTRA_REQUIRE_CODE = "extra_require_code";

    private TextInputLayout tilCode;
    private TextInputLayout tilNewPassword;
    private TextInputLayout tilConfirmPassword;
    private TextInputEditText etCode;
    private TextInputEditText etNewPassword;
    private TextInputEditText etConfirmPassword;
    private TextView tvError;
    private LocalAuthStore authStore;
    private String targetEmail;
    private boolean requireCode;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_reset_password);
        EdgeToEdgeHelper.setup(this, findViewById(R.id.resetRoot));

        authStore = new LocalAuthStore(this);
        targetEmail = getIntent().getStringExtra(EXTRA_EMAIL);
        requireCode = getIntent().getBooleanExtra(EXTRA_REQUIRE_CODE, true);

        if (TextUtils.isEmpty(targetEmail) && authStore.getCurrentUser() != null) {
            targetEmail = authStore.getCurrentUser().getEmail();
            requireCode = false;
        }
        if (TextUtils.isEmpty(targetEmail)) {
            finish();
            return;
        }

        MaterialToolbar toolbar = findViewById(R.id.toolbarReset);
        toolbar.setNavigationOnClickListener(v -> finish());

        TextView tvSubtitle = findViewById(R.id.tvResetSubtitle);
        tvSubtitle.setText(getString(R.string.reset_subtitle, targetEmail));

        tilCode = findViewById(R.id.tilVerificationCode);
        tilNewPassword = findViewById(R.id.tilNewPassword);
        tilConfirmPassword = findViewById(R.id.tilConfirmNewPassword);
        etCode = findViewById(R.id.etVerificationCode);
        etNewPassword = findViewById(R.id.etNewPassword);
        etConfirmPassword = findViewById(R.id.etConfirmNewPassword);
        tvError = findViewById(R.id.tvResetError);

        if (!requireCode) {
            tilCode.setVisibility(View.GONE);
        }

        MaterialButton btnUpdatePassword = findViewById(R.id.btnUpdatePassword);
        btnUpdatePassword.setOnClickListener(v -> attemptReset());
    }

    private void attemptReset() {
        tilCode.setError(null);
        tilNewPassword.setError(null);
        tilConfirmPassword.setError(null);
        tvError.setVisibility(View.GONE);

        if (requireCode) {
            String code = etCode.getText() != null ? etCode.getText().toString().trim() : "";
            if (TextUtils.isEmpty(code)) {
                tilCode.setError(getString(R.string.error_empty_code));
                etCode.requestFocus();
                return;
            }
            if (!authStore.verifyRecoveryCode(targetEmail, code)) {
                tilCode.setError(getString(R.string.error_invalid_code));
                etCode.requestFocus();
                return;
            }
        }

        String newPassword = etNewPassword.getText() != null ? etNewPassword.getText().toString() : "";
        String confirmPassword = etConfirmPassword.getText() != null ? etConfirmPassword.getText().toString() : "";

        if (TextUtils.isEmpty(newPassword)) {
            tilNewPassword.setError(getString(R.string.error_empty_password));
            etNewPassword.requestFocus();
            return;
        }
        if (!PasswordUtils.isValidPassword(newPassword)) {
            tilNewPassword.setError(getString(R.string.error_short_password));
            etNewPassword.requestFocus();
            return;
        }
        if (!newPassword.equals(confirmPassword)) {
            tilConfirmPassword.setError(getString(R.string.error_password_mismatch));
            etConfirmPassword.requestFocus();
            return;
        }

        boolean updated = authStore.updatePassword(targetEmail, newPassword);
        if (!updated) {
            tvError.setText(R.string.error_email_not_found);
            tvError.setVisibility(View.VISIBLE);
            return;
        }

        Toast.makeText(this, R.string.reset_success, Toast.LENGTH_LONG).show();
        if (requireCode) {
            Intent intent = new Intent(ResetPasswordActivity.this, LoginActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
        }
        finish();
    }
}
