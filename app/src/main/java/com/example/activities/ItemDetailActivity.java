package com.example.activities;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.R;
import com.example.models.CampusItem;
import com.example.models.User;
import com.example.repositories.CampusDataSource;
import com.example.utils.CampusLocationHelper;
import com.example.utils.EdgeToEdgeHelper;
import com.example.utils.LocalAuthStore;
import com.example.utils.NotificationHelper;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;

/**
 * Displays complete item information, supports recovery request submission,
 * sharing, marking as recovered, editing, and deleting.
 */
public class ItemDetailActivity extends AppCompatActivity {

    public static final String EXTRA_ITEM_ID = "extra_item_id";

    private CampusDataSource dataSource;
    private LocalAuthStore authStore;
    private String itemId;
    private CampusItem currentItem;

    private ImageView ivDetailImage;
    private TextView tvBadge;
    private TextView tvCategory;
    private TextView tvTitle;
    private TextView tvReporter;
    private TextView tvLocation;
    private TextView tvDate;
    private TextView tvDescription;
    private MaterialButton btnMarkRecovered;
    private MaterialButton btnEdit;
    private MaterialButton btnDelete;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_item_detail);
        EdgeToEdgeHelper.setup(this, findViewById(R.id.itemDetailRoot));

        dataSource = CampusDataSource.getInstance();
        authStore = new LocalAuthStore(this);
        itemId = getIntent().getStringExtra(EXTRA_ITEM_ID);

        MaterialToolbar toolbar = findViewById(R.id.toolbarItemDetail);
        toolbar.setNavigationOnClickListener(v -> finish());

        ivDetailImage = findViewById(R.id.ivDetailImage);
        tvBadge = findViewById(R.id.tvDetailBadge);
        tvCategory = findViewById(R.id.tvDetailCategory);
        tvTitle = findViewById(R.id.tvDetailTitle);
        tvReporter = findViewById(R.id.tvDetailReporter);
        tvLocation = findViewById(R.id.tvDetailLocation);
        tvDate = findViewById(R.id.tvDetailDate);
        tvDescription = findViewById(R.id.tvDetailDescription);

        MaterialButton btnRecovery = findViewById(R.id.btnRecoveryRequest);
        btnMarkRecovered = findViewById(R.id.btnMarkRecovered);
        MaterialButton btnShare = findViewById(R.id.btnShareItem);
        btnEdit = findViewById(R.id.btnEditItem);
        btnDelete = findViewById(R.id.btnDeleteItem);

        findViewById(R.id.btnViewOnMap).setOnClickListener(v -> {
            if (currentItem != null) {
                Intent mapIntent = new Intent(ItemDetailActivity.this, MapsActivity.class);
                mapIntent.putExtra(MapsActivity.EXTRA_FOCUS_ITEM_ID, currentItem.getItemId());
                startActivity(mapIntent);
            }
        });
        findViewById(R.id.btnMapDirectionsDetail).setOnClickListener(v -> {
            if (currentItem != null) {
                CampusLocationHelper.openExternalGoogleMaps(
                        this,
                        currentItem.getLatitude(),
                        currentItem.getLongitude(),
                        currentItem.getTitle()
                );
            }
        });
        btnRecovery.setOnClickListener(v -> showRecoveryDialog());
        btnMarkRecovered.setOnClickListener(v -> markAsRecovered());
        btnShare.setOnClickListener(v -> shareItem());
        btnEdit.setOnClickListener(v -> openEdit());
        btnDelete.setOnClickListener(v -> confirmDelete());
    }

    @Override
    protected void onResume() {
        super.onResume();
        bindItem();
    }

    private void bindItem() {
        currentItem = dataSource.findById(itemId);
        if (currentItem == null) {
            finish();
            return;
        }

        tvTitle.setText(currentItem.getTitle());
        tvCategory.setText(currentItem.getCategory());
        tvReporter.setText(getString(R.string.detail_reported_by, currentItem.getReporterName()));
        tvLocation.setText(currentItem.getLocation());
        tvDate.setText(currentItem.getDate());
        tvDescription.setText(currentItem.getDescription());

        if (currentItem.isRecovered()) {
            tvBadge.setText(R.string.status_recovered);
            tvBadge.setBackgroundResource(R.drawable.bg_badge_recovered);
            tvBadge.setTextColor(ContextCompat.getColor(this, R.color.status_recovered));
            btnMarkRecovered.setVisibility(View.GONE);
        } else if (currentItem.isLost()) {
            tvBadge.setText(R.string.status_lost);
            tvBadge.setBackgroundResource(R.drawable.bg_badge_lost);
            tvBadge.setTextColor(ContextCompat.getColor(this, R.color.status_lost));
            btnMarkRecovered.setVisibility(View.VISIBLE);
        } else {
            tvBadge.setText(R.string.status_found);
            tvBadge.setBackgroundResource(R.drawable.bg_badge_found);
            tvBadge.setTextColor(ContextCompat.getColor(this, R.color.status_found));
            btnMarkRecovered.setVisibility(View.VISIBLE);
        }

        boolean hasCustomImage = false;
        if (!TextUtils.isEmpty(currentItem.getImagePath())) {
            try {
                ivDetailImage.setPadding(0, 0, 0, 0);
                ivDetailImage.setScaleType(ImageView.ScaleType.CENTER_CROP);
                ivDetailImage.clearColorFilter();
                ivDetailImage.setImageURI(Uri.parse(currentItem.getImagePath()));
                hasCustomImage = true;
            } catch (Exception ignored) {
                hasCustomImage = false;
            }
        }
        if (!hasCustomImage) {
            int padPx = Math.round(40 * getResources().getDisplayMetrics().density);
            ivDetailImage.setPadding(padPx, padPx, padPx, padPx);
            ivDetailImage.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
            ivDetailImage.setImageResource(dataSource.getCategoryIconRes(currentItem.getCategory()));
            ivDetailImage.setColorFilter(ContextCompat.getColor(this,
                    currentItem.isLost() ? R.color.status_lost : R.color.status_found));
        }

        User user = authStore.getCurrentUser();
        boolean isOwner = user != null && user.getUserId().equals(currentItem.getUserId());
        btnEdit.setVisibility(isOwner ? View.VISIBLE : View.GONE);
        btnDelete.setVisibility(isOwner ? View.VISIBLE : View.GONE);
    }

    private void showRecoveryDialog() {
        if (currentItem == null) return;
        final TextInputEditText input = new TextInputEditText(this);
        input.setHint(R.string.recovery_message_hint);
        int pad = Math.round(16 * getResources().getDisplayMetrics().density);
        input.setPadding(pad, pad, pad, pad);

        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.recovery_request_title)
                .setView(input)
                .setPositiveButton(R.string.recovery_submit_button, (dialog, which) -> {
                    String message = input.getText() != null ? input.getText().toString().trim() : "";
                    if (message.isEmpty()) {
                        Toast.makeText(this, R.string.recovery_empty_error, Toast.LENGTH_SHORT).show();
                        return;
                    }
                    User user = authStore.getCurrentUser();
                    String requesterId = user != null ? user.getUserId() : "guest";
                    String requesterName = user != null ? user.getName() : "Campus Student";
                    dataSource.submitRecoveryRequest(currentItem.getItemId(), requesterId, requesterName, message);
                    NotificationHelper.notifyRecoveryRequest(this, currentItem, requesterName);
                    Toast.makeText(this,
                            getString(R.string.recovery_sent_success, currentItem.getReporterName()),
                            Toast.LENGTH_LONG).show();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void markAsRecovered() {
        if (currentItem == null) return;
        dataSource.markAsRecovered(currentItem.getItemId());
        NotificationHelper.notifyItemRecovered(this, currentItem);
        Toast.makeText(this, R.string.item_marked_recovered, Toast.LENGTH_SHORT).show();
        bindItem();
    }

    private void shareItem() {
        if (currentItem == null) return;
        String shareText = "[" + currentItem.getItemType() + "] " + currentItem.getTitle()
                + "\nLocation: " + currentItem.getLocation()
                + "\nDate: " + currentItem.getDate()
                + "\nDetails: " + currentItem.getDescription();
        Intent shareIntent = new Intent(Intent.ACTION_SEND);
        shareIntent.setType("text/plain");
        shareIntent.putExtra(Intent.EXTRA_SUBJECT, currentItem.getTitle());
        shareIntent.putExtra(Intent.EXTRA_TEXT, shareText);
        startActivity(Intent.createChooser(shareIntent, getString(R.string.detail_share_item)));
    }

    private void openEdit() {
        if (currentItem == null) return;
        Intent intent = new Intent(ItemDetailActivity.this, ReportItemActivity.class);
        intent.putExtra(ReportItemActivity.EXTRA_EDIT_ITEM_ID, currentItem.getItemId());
        startActivity(intent);
    }

    private void confirmDelete() {
        if (currentItem == null) return;
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.delete_confirm_title)
                .setMessage(getString(R.string.delete_confirm_message, currentItem.getTitle()))
                .setPositiveButton(R.string.detail_delete_item, (dialog, which) -> {
                    dataSource.deleteItem(currentItem.getItemId());
                    Toast.makeText(this, R.string.item_deleted_message, Toast.LENGTH_SHORT).show();
                    finish();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }
}
