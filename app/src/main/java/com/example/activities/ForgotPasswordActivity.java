package com.example.activities;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.R;
import com.example.utils.EdgeToEdgeHelper;
import com.example.utils.LocalAuthStore;
import com.example.utils.PasswordUtils;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

/**
 * Initiates password recovery by verifying a registered email and issuing a temporary verification code.
 */
public class ForgotPasswordActivity extends AppCompatActivity {

    public static final String EXTRA_EMAIL = "extra_email";

    private TextInputLayout tilEmail;
    private TextInputEditText etEmail;
    private TextView tvError;
    private LocalAuthStore authStore;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_forgot_password);
        EdgeToEdgeHelper.setup(this, findViewById(R.id.forgotRoot));

        authStore = new LocalAuthStore(this);

        MaterialToolbar toolbar = findViewById(R.id.toolbarForgot);
        toolbar.setNavigationOnClickListener(v -> finish());

        tilEmail = findViewById(R.id.tilForgotEmail);
        etEmail = findViewById(R.id.etForgotEmail);
        tvError = findViewById(R.id.tvForgotError);

        String prefilledEmail = getIntent().getStringExtra(EXTRA_EMAIL);
        if (!TextUtils.isEmpty(prefilledEmail)) {
            etEmail.setText(prefilledEmail);
        }

        MaterialButton btnSendRecovery = findViewById(R.id.btnSendRecovery);
        btnSendRecovery.setOnClickListener(v -> initiateRecovery());
    }

    private void initiateRecovery() {
        tilEmail.setError(null);
        tvError.setVisibility(View.GONE);

        String email = etEmail.getText() != null ? etEmail.getText().toString().trim() : "";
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

        String recoveryCode = authStore.createRecoveryCode(email);
        if (recoveryCode == null) {
            tvError.setText(R.string.error_email_not_found);
            tvError.setVisibility(View.VISIBLE);
            return;
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.recovery_dialog_title)
                .setMessage(getString(R.string.recovery_dialog_message, email, recoveryCode))
                .setCancelable(false)
                .setPositiveButton(R.string.continue_reset_button, (dialog, which) -> {
                    Intent intent = new Intent(ForgotPasswordActivity.this, ResetPasswordActivity.class);
                    intent.putExtra(ResetPasswordActivity.EXTRA_EMAIL, email);
                    intent.putExtra(ResetPasswordActivity.EXTRA_REQUIRE_CODE, true);
                    startActivity(intent);
                    finish();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }
}
