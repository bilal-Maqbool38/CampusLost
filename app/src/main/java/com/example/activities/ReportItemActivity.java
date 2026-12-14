package com.example.activities;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;

import com.example.R;
import com.example.models.CampusItem;
import com.example.models.User;
import com.example.repositories.CampusDataSource;
import com.example.utils.CampusLocationHelper;
import com.example.utils.EdgeToEdgeHelper;
import com.example.utils.LocalAuthStore;
import com.example.utils.NotificationHelper;
import com.example.utils.SmartItemAssistant;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Allows students to create a new Lost or Found report or edit an existing one,
 * including attaching a gallery photo using the zero-permission Android Photo Picker.
 */
public class ReportItemActivity extends AppCompatActivity {

    public static final String EXTRA_REPORT_TYPE = "extra_report_type";
    public static final String EXTRA_EDIT_ITEM_ID = "extra_edit_item_id";

    private CampusDataSource dataSource;
    private LocalAuthStore authStore;

    private MaterialButtonToggleGroup toggleReportType;
    private TextInputLayout tilTitle;
    private TextInputLayout tilLocation;
    private TextInputLayout tilDescription;
    private TextInputEditText etTitle;
    private AutoCompleteTextView actvCategory;
    private TextInputEditText etLocation;
    private TextInputEditText etDate;
    private TextInputEditText etDescription;
    private ImageView ivPhotoPreview;
    private TextView tvPickedCoords;
    private MaterialButton btnPickPhoto;
    private MaterialButton btnScanTextOcr;
    private View layoutOcrProgress;
    private MaterialCardView cardOcrResult;
    private TextInputEditText etOcrExtractedText;
    private TextView tvOcrSuggestedCategory;
    private MaterialButton btnSaveReport;

    private String selectedImageUri = "";
    private Uri pendingCameraUri;
    private String lastSuggestedCategory = "";
    private String lastSuggestedTitle = "";
    private double selectedLat = CampusLocationHelper.DEFAULT_CAMPUS_LAT;
    private double selectedLng = CampusLocationHelper.DEFAULT_CAMPUS_LNG;
    private CampusItem editingItem;

    private final ActivityResultLauncher<String> cameraPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) {
                    launchCameraCapture();
                } else {
                    Toast.makeText(this, R.string.camera_permission_denied, Toast.LENGTH_LONG).show();
                }
            });

    private final ActivityResultLauncher<Uri> takePictureLauncher =
            registerForActivityResult(new ActivityResultContracts.TakePicture(), success -> {
                if (success && pendingCameraUri != null) {
                    selectedImageUri = pendingCameraUri.toString();
                    ivPhotoPreview.setImageURI(pendingCameraUri);
                    ivPhotoPreview.setVisibility(View.VISIBLE);
                    btnPickPhoto.setText(R.string.item_photo_attached);
                }
            });

    private final ActivityResultLauncher<Intent> mapPickerLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    Intent data = result.getData();
                    selectedLat = data.getDoubleExtra(MapsActivity.EXTRA_RESULT_LAT, selectedLat);
                    selectedLng = data.getDoubleExtra(MapsActivity.EXTRA_RESULT_LNG, selectedLng);
                    String pickedName = data.getStringExtra(MapsActivity.EXTRA_RESULT_LOCATION_NAME);
                    if (!TextUtils.isEmpty(pickedName)
                            && (etLocation.getText() == null || TextUtils.isEmpty(etLocation.getText().toString().trim()))) {
                        etLocation.setText(pickedName);
                    }
                    updateCoordinateLabel();
                }
            });

    private final ActivityResultLauncher<PickVisualMediaRequest> pickMediaLauncher =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
                if (uri != null) {
                    try {
                        getContentResolver().takePersistableUriPermission(
                                uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    } catch (SecurityException ignored) {
                        // Some photo picker providers do not require persistable grants
                    }
                    selectedImageUri = uri.toString();
                    ivPhotoPreview.setImageURI(uri);
                    ivPhotoPreview.setVisibility(View.VISIBLE);
                    btnPickPhoto.setText(R.string.item_photo_attached);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_report_item);
        EdgeToEdgeHelper.setup(this, findViewById(R.id.reportItemRoot));

        dataSource = CampusDataSource.getInstance();
        authStore = new LocalAuthStore(this);

        MaterialToolbar toolbar = findViewById(R.id.toolbarReportItem);
        toolbar.setNavigationOnClickListener(v -> finish());

        toggleReportType = findViewById(R.id.toggleReportType);
        tilTitle = findViewById(R.id.tilItemTitle);
        tilLocation = findViewById(R.id.tilItemLocation);
        tilDescription = findViewById(R.id.tilItemDescription);
        etTitle = findViewById(R.id.etItemTitle);
        actvCategory = findViewById(R.id.actvItemCategory);
        etLocation = findViewById(R.id.etItemLocation);
        etDate = findViewById(R.id.etItemDate);
        etDescription = findViewById(R.id.etItemDescription);
        ivPhotoPreview = findViewById(R.id.ivPhotoPreview);
        tvPickedCoords = findViewById(R.id.tvPickedCoords);
        btnPickPhoto = findViewById(R.id.btnPickPhoto);
        btnScanTextOcr = findViewById(R.id.btnScanTextOcr);
        layoutOcrProgress = findViewById(R.id.layoutOcrProgress);
        cardOcrResult = findViewById(R.id.cardOcrResult);
        etOcrExtractedText = findViewById(R.id.etOcrExtractedText);
        tvOcrSuggestedCategory = findViewById(R.id.tvOcrSuggestedCategory);
        btnSaveReport = findViewById(R.id.btnSaveReport);

        setupCategoryDropdown();

        String editId = getIntent().getStringExtra(EXTRA_EDIT_ITEM_ID);
        if (!TextUtils.isEmpty(editId)) {
            editingItem = dataSource.findById(editId);
        }

        if (editingItem != null) {
            toolbar.setTitle(R.string.edit_report_title);
            btnSaveReport.setText(R.string.update_report_button);
            populateForEdit(editingItem);
        } else {
            String type = getIntent().getStringExtra(EXTRA_REPORT_TYPE);
            boolean isFound = CampusItem.TYPE_FOUND.equalsIgnoreCase(type);
            toggleReportType.check(isFound ? R.id.btnTypeFound : R.id.btnTypeLost);
            toolbar.setTitle(isFound ? R.string.report_found_title : R.string.report_lost_title);
            etDate.setText(new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date()));
        }
        updateCoordinateLabel();

        findViewById(R.id.btnPickMapLocation).setOnClickListener(v -> {
            Intent intent = new Intent(ReportItemActivity.this, MapsActivity.class);
            intent.putExtra(MapsActivity.EXTRA_PICK_LOCATION, true);
            intent.putExtra(MapsActivity.EXTRA_INITIAL_LAT, selectedLat);
            intent.putExtra(MapsActivity.EXTRA_INITIAL_LNG, selectedLng);
            mapPickerLauncher.launch(intent);
        });

        btnPickPhoto.setOnClickListener(v ->
                pickMediaLauncher.launch(new PickVisualMediaRequest.Builder()
                        .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                        .build()));

        findViewById(R.id.btnTakePhoto).setOnClickListener(v -> requestCameraAndCapture());

        findViewById(R.id.btnAutoSuggestCategory).setOnClickListener(v -> detectCategoryFromTypedText());
        btnScanTextOcr.setOnClickListener(v -> runOcrOnAttachedImage());
        findViewById(R.id.btnApplyOcrText).setOnClickListener(v -> applyOcrResultsToForm());

        btnSaveReport.setOnClickListener(v -> saveReport());
    }

    private void requestCameraAndCapture() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED) {
            launchCameraCapture();
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA);
        }
    }

    private void launchCameraCapture() {
        try {
            File capturedDir = new File(getCacheDir(), "captured_photos");
            if (!capturedDir.exists() && !capturedDir.mkdirs()) {
                Toast.makeText(this, R.string.camera_capture_error, Toast.LENGTH_SHORT).show();
                return;
            }
            File photoFile = new File(capturedDir, "campus_item_" + System.currentTimeMillis() + ".jpg");
            pendingCameraUri = FileProvider.getUriForFile(
                    this, getPackageName() + ".fileprovider", photoFile);
            takePictureLauncher.launch(pendingCameraUri);
        } catch (Exception e) {
            Toast.makeText(this, R.string.camera_capture_error, Toast.LENGTH_SHORT).show();
        }
    }

    private void detectCategoryFromTypedText() {
        String titleText = etTitle.getText() != null ? etTitle.getText().toString() : "";
        String descText = etDescription.getText() != null ? etDescription.getText().toString() : "";
        String ocrText = etOcrExtractedText.getText() != null ? etOcrExtractedText.getText().toString() : "";
        String combined = (titleText + " " + descText + " " + ocrText).trim();
        String suggested = SmartItemAssistant.suggestCategory(combined);
        if (!TextUtils.isEmpty(suggested)) {
            actvCategory.setText(suggested, false);
            Toast.makeText(this, getString(R.string.ocr_category_detected, suggested), Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, R.string.ocr_category_unclear, Toast.LENGTH_SHORT).show();
        }
    }

    private void runOcrOnAttachedImage() {
        if (TextUtils.isEmpty(selectedImageUri)) {
            Toast.makeText(this, R.string.ocr_pick_photo_first, Toast.LENGTH_SHORT).show();
            return;
        }
        layoutOcrProgress.setVisibility(View.VISIBLE);
        btnScanTextOcr.setEnabled(false);

        SmartItemAssistant.extractTextFromImage(this, Uri.parse(selectedImageUri), new SmartItemAssistant.OcrCallback() {
            @Override
            public void onSuccess(String extractedText, String suggestedCategory, String suggestedTitle) {
                layoutOcrProgress.setVisibility(View.GONE);
                btnScanTextOcr.setEnabled(true);
                cardOcrResult.setVisibility(View.VISIBLE);
                etOcrExtractedText.setText(extractedText);
                lastSuggestedTitle = suggestedTitle != null ? suggestedTitle : "";

                if (!TextUtils.isEmpty(suggestedCategory)) {
                    lastSuggestedCategory = suggestedCategory;
                    tvOcrSuggestedCategory.setText(getString(R.string.ocr_suggested_category, suggestedCategory));
                    tvOcrSuggestedCategory.setVisibility(View.VISIBLE);
                } else {
                    lastSuggestedCategory = "";
                    tvOcrSuggestedCategory.setVisibility(View.GONE);
                }
            }

            @Override
            public void onNoTextDetected() {
                layoutOcrProgress.setVisibility(View.GONE);
                btnScanTextOcr.setEnabled(true);
                Toast.makeText(ReportItemActivity.this, R.string.ocr_no_text_found, Toast.LENGTH_LONG).show();
            }

            @Override
            public void onError(String message) {
                layoutOcrProgress.setVisibility(View.GONE);
                btnScanTextOcr.setEnabled(true);
                Toast.makeText(ReportItemActivity.this, R.string.ocr_unavailable_fallback, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void applyOcrResultsToForm() {
        String ocrText = etOcrExtractedText.getText() != null
                ? etOcrExtractedText.getText().toString().trim() : "";
        if (!ocrText.isEmpty()) {
            String currentDesc = etDescription.getText() != null
                    ? etDescription.getText().toString().trim() : "";
            if (currentDesc.isEmpty()) {
                etDescription.setText(ocrText);
            } else if (!currentDesc.contains(ocrText)) {
                etDescription.setText(currentDesc + "\n\nScanned Text:\n" + ocrText);
            }
        }
        if ((etTitle.getText() == null || TextUtils.isEmpty(etTitle.getText().toString().trim()))
                && !TextUtils.isEmpty(lastSuggestedTitle)) {
            etTitle.setText(lastSuggestedTitle);
        }
        if (!TextUtils.isEmpty(lastSuggestedCategory)) {
            actvCategory.setText(lastSuggestedCategory, false);
        } else {
            String fallback = SmartItemAssistant.suggestCategory(ocrText);
            if (!TextUtils.isEmpty(fallback)) {
                actvCategory.setText(fallback, false);
            }
        }
        Toast.makeText(this, R.string.ocr_applied_notice, Toast.LENGTH_SHORT).show();
    }

    private void updateCoordinateLabel() {
        tvPickedCoords.setText(getString(
                R.string.maps_selected_coords,
                CampusLocationHelper.formatCoordinates(selectedLat, selectedLng)
        ));
    }

    private void setupCategoryDropdown() {
        List<String> categoryNames = dataSource.getEditableCategoryNames();
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this, android.R.layout.simple_dropdown_item_1line, categoryNames);
        actvCategory.setAdapter(adapter);
        if (!categoryNames.isEmpty()) {
            actvCategory.setText(categoryNames.get(0), false);
        }
    }

    private void populateForEdit(CampusItem item) {
        toggleReportType.check(item.isLost() ? R.id.btnTypeLost : R.id.btnTypeFound);
        etTitle.setText(item.getTitle());
        actvCategory.setText(item.getCategory(), false);
        etLocation.setText(item.getLocation());
        etDate.setText(item.getDate());
        etDescription.setText(item.getDescription());
        selectedLat = item.getLatitude();
        selectedLng = item.getLongitude();
        updateCoordinateLabel();
        if (!TextUtils.isEmpty(item.getImagePath())) {
            selectedImageUri = item.getImagePath();
            try {
                ivPhotoPreview.setImageURI(Uri.parse(selectedImageUri));
                ivPhotoPreview.setVisibility(View.VISIBLE);
                btnPickPhoto.setText(R.string.item_photo_attached);
            } catch (Exception ignored) {
            }
        }
    }

    private void saveReport() {
        tilTitle.setError(null);
        tilLocation.setError(null);
        tilDescription.setError(null);

        String title = etTitle.getText() != null ? etTitle.getText().toString().trim() : "";
        String category = actvCategory.getText() != null ? actvCategory.getText().toString().trim() : "Other";
        String location = etLocation.getText() != null ? etLocation.getText().toString().trim() : "";
        String date = etDate.getText() != null ? etDate.getText().toString().trim() : "";
        String description = etDescription.getText() != null ? etDescription.getText().toString().trim() : "";
        String type = toggleReportType.getCheckedButtonId() == R.id.btnTypeFound
                ? CampusItem.TYPE_FOUND : CampusItem.TYPE_LOST;

        if (TextUtils.isEmpty(title)) {
            tilTitle.setError(getString(R.string.error_item_title));
            etTitle.requestFocus();
            return;
        }
        if (TextUtils.isEmpty(location)) {
            tilLocation.setError(getString(R.string.error_item_location));
            etLocation.requestFocus();
            return;
        }
        if (TextUtils.isEmpty(description)) {
            tilDescription.setError(getString(R.string.error_item_description));
            etDescription.requestFocus();
            return;
        }
        if (TextUtils.isEmpty(date)) {
            date = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
        }

        User user = authStore.getCurrentUser();
        String userId = user != null ? user.getUserId() : "usr_demo_001";
        String userName = user != null ? user.getName() : "Campus Student";
        String userEmail = user != null ? user.getEmail() : "student@campus.edu";

        if (editingItem != null) {
            editingItem.setTitle(title);
            editingItem.setCategory(category);
            editingItem.setItemType(type);
            editingItem.setLocation(location);
            editingItem.setDate(date);
            editingItem.setDescription(description);
            editingItem.setImagePath(selectedImageUri);
            editingItem.setLatitude(selectedLat);
            editingItem.setLongitude(selectedLng);
            dataSource.updateItem(editingItem);
            Toast.makeText(this, R.string.report_updated_success, Toast.LENGTH_SHORT).show();
        } else {
            CampusItem newItem = new CampusItem(
                    "",
                    title,
                    description,
                    category,
                    type,
                    location,
                    selectedImageUri,
                    date,
                    CampusItem.STATUS_OPEN,
                    userId,
                    userName,
                    userEmail
            );
            newItem.setLatitude(selectedLat);
            newItem.setLongitude(selectedLng);
            dataSource.addItem(newItem);
            NotificationHelper.notifyNewItemReported(this, newItem);
            Toast.makeText(this, R.string.report_saved_success, Toast.LENGTH_SHORT).show();
        }
        finish();
    }
}
