package com.example.activities;

import android.os.Bundle;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.example.R;
import com.example.api.ApiClient;
import com.example.preferences.SessionManager;
import com.example.utils.EdgeToEdgeHelper;
import com.example.utils.ItemMenuHelper;
import com.example.utils.LocalAuthStore;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

/**
 * Application Settings screen backed by SharedPreferences (SessionManager):
 * Theme mode, notification channel preferences, REST API Base URL / Demo Mock toggle,
 * Web Portal home URL, Privacy Policy, About, and Sign Out.
 */
public class SettingsActivity extends AppCompatActivity {

    private SessionManager sessionManager;
    private LocalAuthStore authStore;

    private MaterialSwitch switchMaster;
    private MaterialSwitch switchNewItem;
    private MaterialSwitch switchRecovery;
    private MaterialSwitch switchUseMockApi;

    private TextInputLayout tilApiUrl;
    private TextInputLayout tilPortalUrl;
    private TextInputEditText etApiUrl;
    private TextInputEditText etPortalUrl;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);
        EdgeToEdgeHelper.setup(this, findViewById(R.id.settingsRoot));

        authStore = new LocalAuthStore(this);
        sessionManager = authStore.getSessionManager();

        MaterialToolbar toolbar = findViewById(R.id.toolbarSettings);
        toolbar.setNavigationOnClickListener(v -> finish());

        setupThemeToggle();
        setupNotificationSwitches();
        setupNetworkConfiguration();
        setupPrivacyAndAccountActions();
    }

    private void setupThemeToggle() {
        MaterialButtonToggleGroup toggle = findViewById(R.id.toggleSettingsTheme);
        int savedMode = sessionManager.getThemeMode();
        if (savedMode == SessionManager.THEME_LIGHT) {
            toggle.check(R.id.btnThemeLight);
        } else if (savedMode == SessionManager.THEME_DARK) {
            toggle.check(R.id.btnThemeDark);
        } else {
            toggle.check(R.id.btnThemeSystem);
        }

        toggle.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked) return;
            int selectedMode = SessionManager.THEME_SYSTEM;
            if (checkedId == R.id.btnThemeLight) {
                selectedMode = SessionManager.THEME_LIGHT;
            } else if (checkedId == R.id.btnThemeDark) {
                selectedMode = SessionManager.THEME_DARK;
            }
            if (selectedMode != sessionManager.getThemeMode()) {
                sessionManager.setThemeMode(selectedMode);
                Toast.makeText(this, R.string.theme_saved_notice, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void setupNotificationSwitches() {
        switchMaster = findViewById(R.id.switchMasterNotifications);
        switchNewItem = findViewById(R.id.switchNewItemAlerts);
        switchRecovery = findViewById(R.id.switchRecoveryAlerts);

        boolean master = sessionManager.isNotificationsEnabled();
        switchMaster.setChecked(master);
        switchNewItem.setChecked(sessionManager.isNewItemAlertsEnabled());
        switchRecovery.setChecked(sessionManager.isRecoveryAlertsEnabled());
        updateSubSwitchState(master);

        switchMaster.setOnCheckedChangeListener((buttonView, isChecked) -> {
            sessionManager.setNotificationsEnabled(isChecked);
            updateSubSwitchState(isChecked);
        });

        switchNewItem.setOnCheckedChangeListener((buttonView, isChecked) ->
                sessionManager.setNewItemAlertsEnabled(isChecked));

        switchRecovery.setOnCheckedChangeListener((buttonView, isChecked) ->
                sessionManager.setRecoveryAlertsEnabled(isChecked));
    }

    private void updateSubSwitchState(boolean masterEnabled) {
        switchNewItem.setEnabled(masterEnabled);
        switchRecovery.setEnabled(masterEnabled);
    }

    private void setupNetworkConfiguration() {
        switchUseMockApi = findViewById(R.id.switchUseMockApi);
        tilApiUrl = findViewById(R.id.tilSettingsApiUrl);
        tilPortalUrl = findViewById(R.id.tilSettingsPortalUrl);
        etApiUrl = findViewById(R.id.etSettingsApiUrl);
        etPortalUrl = findViewById(R.id.etSettingsPortalUrl);

        switchUseMockApi.setChecked(sessionManager.isUseMockApi());
        etApiUrl.setText(sessionManager.getApiBaseUrl());
        etPortalUrl.setText(sessionManager.getCustomWebsiteUrl());

        switchUseMockApi.setOnCheckedChangeListener((buttonView, isChecked) -> {
            sessionManager.setUseMockApi(isChecked);
            ApiClient.reset();
        });

        findViewById(R.id.btnSaveNetworkSettings).setOnClickListener(v -> saveNetworkSettings());
    }

    private void saveNetworkSettings() {
        tilApiUrl.setError(null);
        tilPortalUrl.setError(null);

        String apiRaw = etApiUrl.getText() != null ? etApiUrl.getText().toString().trim() : "";
        String normalizedApi = WebBrowserActivity.normalizeUrl(apiRaw);
        if (normalizedApi == null) {
            tilApiUrl.setError(getString(R.string.settings_invalid_api_url));
            return;
        }
        if (!normalizedApi.endsWith("/")) {
            normalizedApi = normalizedApi + "/";
        }

        String portalRaw = etPortalUrl.getText() != null ? etPortalUrl.getText().toString().trim() : "";
        String normalizedPortal = WebBrowserActivity.normalizeUrl(portalRaw);
        if (normalizedPortal == null) {
            tilPortalUrl.setError(getString(R.string.web_invalid_url));
            return;
        }

        sessionManager.setUseMockApi(switchUseMockApi.isChecked());
        sessionManager.setApiBaseUrl(normalizedApi);
        sessionManager.setCustomWebsiteUrl(normalizedPortal);
        ApiClient.reset();

        etApiUrl.setText(normalizedApi);
        etPortalUrl.setText(normalizedPortal);
        Toast.makeText(this, R.string.settings_network_saved, Toast.LENGTH_SHORT).show();
    }

    private void setupPrivacyAndAccountActions() {
        findViewById(R.id.btnSettingsPrivacy).setOnClickListener(v ->
                new MaterialAlertDialogBuilder(this)
                        .setTitle(R.string.settings_privacy_policy)
                        .setMessage(R.string.settings_privacy_message)
                        .setPositiveButton(R.string.ok, null)
                        .show());

        findViewById(R.id.btnSettingsAbout).setOnClickListener(v ->
                ItemMenuHelper.showAboutDialog(this));

        findViewById(R.id.btnSettingsLogout).setOnClickListener(v ->
                ItemMenuHelper.confirmLogout(this, authStore));
    }
}
