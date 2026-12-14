package com.example.activities;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.R;
import com.example.models.CampusItem;
import com.example.repositories.CampusDataSource;
import com.example.utils.CampusLocationHelper;
import com.example.utils.EdgeToEdgeHelper;
import com.example.utils.ItemMenuHelper;
import com.google.android.gms.common.ConnectionResult;
import com.google.android.gms.common.GoogleApiAvailability;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Displays Lost & Found items on an interactive Google Map with color-coded markers,
 * filter chips, GPS centering (with runtime permissions), external Google Maps directions,
 * and an approximate campus location picker mode for reporting items.
 */
public class MapsActivity extends AppCompatActivity implements OnMapReadyCallback {

    public static final String EXTRA_PICK_LOCATION = "extra_pick_location";
    public static final String EXTRA_FOCUS_ITEM_ID = "extra_focus_item_id";
    public static final String EXTRA_INITIAL_LAT = "extra_initial_lat";
    public static final String EXTRA_INITIAL_LNG = "extra_initial_lng";
    public static final String EXTRA_RESULT_LAT = "extra_result_lat";
    public static final String EXTRA_RESULT_LNG = "extra_result_lng";
    public static final String EXTRA_RESULT_LOCATION_NAME = "extra_result_location_name";

    private static final float CAMPUS_ZOOM = 15.5f;

    private CampusDataSource dataSource;
    private FusedLocationProviderClient fusedLocationClient;
    @Nullable
    private GoogleMap googleMap;

    private boolean isPickMode;
    private String focusItemId;
    private String activeFilter = CampusDataSource.CATEGORY_ALL;

    private double pickedLat = CampusLocationHelper.DEFAULT_CAMPUS_LAT;
    private double pickedLng = CampusLocationHelper.DEFAULT_CAMPUS_LNG;
    private String pickedLocationName = "Main Library";
    @Nullable
    private Marker pickerMarker;

    private final Map<Marker, CampusItem> markerItemMap = new HashMap<>();
    @Nullable
    private CampusItem selectedItem;

    // Views
    private View cardMapNotice;
    private HorizontalScrollView scrollMapFilters;
    private ChipGroup chipGroupLandmarks;
    private LinearLayout layoutMapFallback;
    private TextView tvMapFallbackCoords;
    private LinearLayout layoutBrowseCard;
    private LinearLayout layoutPickCard;

    private TextView tvMapItemBadge;
    private TextView tvMapItemDate;
    private TextView tvMapItemTitle;
    private TextView tvMapItemLocation;
    private TextView tvPickLocationName;
    private TextView tvPickCoordinates;

    private final ActivityResultLauncher<String[]> locationPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                boolean fine = Boolean.TRUE.equals(result.get(Manifest.permission.ACCESS_FINE_LOCATION));
                boolean coarse = Boolean.TRUE.equals(result.get(Manifest.permission.ACCESS_COARSE_LOCATION));
                if (fine || coarse) {
                    enableAndCenterMyLocation();
                } else {
                    Toast.makeText(this, R.string.maps_permission_denied, Toast.LENGTH_LONG).show();
                }
            });

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_maps);
        EdgeToEdgeHelper.setup(this, findViewById(R.id.mapsRoot));

        dataSource = CampusDataSource.getInstance();
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        isPickMode = getIntent().getBooleanExtra(EXTRA_PICK_LOCATION, false);
        focusItemId = getIntent().getStringExtra(EXTRA_FOCUS_ITEM_ID);
        if (getIntent().hasExtra(EXTRA_INITIAL_LAT) && getIntent().hasExtra(EXTRA_INITIAL_LNG)) {
            pickedLat = getIntent().getDoubleExtra(EXTRA_INITIAL_LAT, CampusLocationHelper.DEFAULT_CAMPUS_LAT);
            pickedLng = getIntent().getDoubleExtra(EXTRA_INITIAL_LNG, CampusLocationHelper.DEFAULT_CAMPUS_LNG);
            pickedLocationName = CampusLocationHelper.describeApproximateLocation(pickedLat, pickedLng);
        }

        bindViews();
        configureModeUi();
        attachMapFragmentSafely();
    }

    private void bindViews() {
        MaterialToolbar toolbar = findViewById(R.id.toolbarMaps);
        toolbar.setNavigationOnClickListener(v -> finish());
        toolbar.setTitle(isPickMode ? R.string.maps_pick_title : R.string.maps_title);

        cardMapNotice = findViewById(R.id.cardMapNotice);
        scrollMapFilters = findViewById(R.id.scrollMapFilters);
        chipGroupLandmarks = findViewById(R.id.chipGroupLandmarks);
        layoutMapFallback = findViewById(R.id.layoutMapFallback);
        tvMapFallbackCoords = findViewById(R.id.tvMapFallbackCoords);
        layoutBrowseCard = findViewById(R.id.layoutMapBrowseCard);
        layoutPickCard = findViewById(R.id.layoutMapPickCard);

        tvMapItemBadge = findViewById(R.id.tvMapItemBadge);
        tvMapItemDate = findViewById(R.id.tvMapItemDate);
        tvMapItemTitle = findViewById(R.id.tvMapItemTitle);
        tvMapItemLocation = findViewById(R.id.tvMapItemLocation);
        tvPickLocationName = findViewById(R.id.tvPickLocationName);
        tvPickCoordinates = findViewById(R.id.tvPickCoordinates);

        if (!CampusLocationHelper.isMapsApiKeyConfigured()) {
            cardMapNotice.setVisibility(View.VISIBLE);
        }

        findViewById(R.id.fabMyLocation).setOnClickListener(v -> requestOrCenterLocation());

        findViewById(R.id.btnMapViewDetails).setOnClickListener(v -> {
            if (selectedItem != null) {
                ItemMenuHelper.openItemDetail(this, selectedItem);
            }
        });

        findViewById(R.id.btnMapDirections).setOnClickListener(v -> {
            if (selectedItem != null) {
                CampusLocationHelper.openExternalGoogleMaps(
                        this,
                        selectedItem.getLatitude(),
                        selectedItem.getLongitude(),
                        selectedItem.getTitle()
                );
            }
        });

        findViewById(R.id.btnConfirmMapLocation).setOnClickListener(v -> {
            Intent data = new Intent();
            data.putExtra(EXTRA_RESULT_LAT, pickedLat);
            data.putExtra(EXTRA_RESULT_LNG, pickedLng);
            data.putExtra(EXTRA_RESULT_LOCATION_NAME, pickedLocationName);
            setResult(RESULT_OK, data);
            finish();
        });

        ChipGroup filterGroup = findViewById(R.id.chipGroupMapFilter);
        filterGroup.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) return;
            int id = checkedIds.get(0);
            if (id == R.id.chipMapLost) {
                activeFilter = CampusItem.TYPE_LOST;
            } else if (id == R.id.chipMapFound) {
                activeFilter = CampusItem.TYPE_FOUND;
            } else {
                activeFilter = CampusDataSource.CATEGORY_ALL;
            }
            populateLandmarkOrItemStrip();
            renderMapPins();
        });
    }

    private void configureModeUi() {
        if (isPickMode) {
            scrollMapFilters.setVisibility(View.GONE);
            layoutBrowseCard.setVisibility(View.GONE);
            layoutPickCard.setVisibility(View.VISIBLE);
            updatePickedLocationPreview(pickedLat, pickedLng, pickedLocationName);
        } else {
            scrollMapFilters.setVisibility(View.VISIBLE);
            layoutPickCard.setVisibility(View.GONE);
            List<CampusItem> items = getFilteredItems();
            CampusItem initial = null;
            if (!TextUtils.isEmpty(focusItemId)) {
                initial = dataSource.findById(focusItemId);
            }
            if (initial == null && !items.isEmpty()) {
                initial = items.get(0);
            }
            if (initial != null) {
                selectItemForPreview(initial);
            }
        }
        populateLandmarkOrItemStrip();
    }

    private void attachMapFragmentSafely() {
        try {
            int status = GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(this);
            if (status == ConnectionResult.SUCCESS) {
                SupportMapFragment mapFragment = SupportMapFragment.newInstance();
                getSupportFragmentManager()
                        .beginTransaction()
                        .replace(R.id.mapFragmentContainer, mapFragment)
                        .commitAllowingStateLoss();
                mapFragment.getMapAsync(this);
                layoutMapFallback.setVisibility(View.GONE);
                return;
            }
        } catch (Exception ignored) {
            // Fall back cleanly if Play Services map fragment cannot initialize (e.g., Robolectric/no GMS)
        }
        showFallbackMapNotice();
    }

    private void showFallbackMapNotice() {
        layoutMapFallback.setVisibility(View.VISIBLE);
        if (isPickMode) {
            tvMapFallbackCoords.setText(pickedLocationName + "\n"
                    + CampusLocationHelper.formatCoordinates(pickedLat, pickedLng));
        } else if (selectedItem != null) {
            tvMapFallbackCoords.setText(selectedItem.getTitle() + "\n"
                    + selectedItem.getLocation() + " ("
                    + CampusLocationHelper.formatCoordinates(selectedItem.getLatitude(), selectedItem.getLongitude()) + ")");
        } else {
            tvMapFallbackCoords.setText(R.string.maps_title);
        }
    }

    @Override
    public void onMapReady(@NonNull GoogleMap map) {
        this.googleMap = map;
        map.getUiSettings().setZoomControlsEnabled(true);
        map.getUiSettings().setCompassEnabled(true);
        map.getUiSettings().setMapToolbarEnabled(true);

        if (isPickMode) {
            LatLng start = new LatLng(pickedLat, pickedLng);
            updatePickerMarker(start, pickedLocationName);
            map.moveCamera(CameraUpdateFactory.newLatLngZoom(start, CAMPUS_ZOOM));
            map.setOnMapClickListener(latLng -> {
                String desc = CampusLocationHelper.describeApproximateLocation(latLng.latitude, latLng.longitude);
                updatePickedLocationPreview(latLng.latitude, latLng.longitude, desc);
                updatePickerMarker(latLng, desc);
            });
        } else {
            renderMapPins();
            map.setOnMarkerClickListener(marker -> {
                CampusItem item = markerItemMap.get(marker);
                if (item != null) {
                    selectItemForPreview(item);
                }
                return false; // allow default info window + camera centering
            });
            map.setOnInfoWindowClickListener(marker -> {
                CampusItem item = markerItemMap.get(marker);
                if (item != null) {
                    ItemMenuHelper.openItemDetail(MapsActivity.this, item);
                }
            });
        }

        if (hasLocationPermission()) {
            enableMyLocationLayerSafely();
        }
    }

    private void renderMapPins() {
        if (googleMap == null || isPickMode) return;
        googleMap.clear();
        markerItemMap.clear();

        List<CampusItem> items = getFilteredItems();
        CampusItem focusTarget = null;
        for (CampusItem item : items) {
            LatLng pos = new LatLng(item.getLatitude(), item.getLongitude());
            float hue = item.isRecovered()
                    ? BitmapDescriptorFactory.HUE_AZURE
                    : (item.isLost() ? BitmapDescriptorFactory.HUE_RED : BitmapDescriptorFactory.HUE_GREEN);
            Marker marker = googleMap.addMarker(new MarkerOptions()
                    .position(pos)
                    .title(item.getTitle())
                    .snippet(item.getItemType() + " • " + item.getLocation())
                    .icon(BitmapDescriptorFactory.defaultMarker(hue)));
            if (marker != null) {
                markerItemMap.put(marker, item);
                if (focusItemId != null && focusItemId.equals(item.getItemId())) {
                    focusTarget = item;
                    marker.showInfoWindow();
                }
            }
        }

        if (focusTarget != null) {
            googleMap.animateCamera(CameraUpdateFactory.newLatLngZoom(
                    new LatLng(focusTarget.getLatitude(), focusTarget.getLongitude()), CAMPUS_ZOOM));
            selectItemForPreview(focusTarget);
        } else if (!items.isEmpty()) {
            CampusItem first = items.get(0);
            googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(
                    new LatLng(first.getLatitude(), first.getLongitude()), CAMPUS_ZOOM));
            selectItemForPreview(first);
        } else {
            googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(
                    new LatLng(CampusLocationHelper.DEFAULT_CAMPUS_LAT, CampusLocationHelper.DEFAULT_CAMPUS_LNG),
                    CAMPUS_ZOOM));
        }
    }

    private void populateLandmarkOrItemStrip() {
        chipGroupLandmarks.removeAllViews();
        if (isPickMode) {
            for (CampusLocationHelper.CampusLandmark landmark : CampusLocationHelper.getCampusLandmarks()) {
                Chip chip = new Chip(this);
                chip.setText(landmark.name);
                chip.setOnClickListener(v -> {
                    updatePickedLocationPreview(landmark.latitude, landmark.longitude, landmark.name);
                    if (googleMap != null) {
                        LatLng pos = new LatLng(landmark.latitude, landmark.longitude);
                        updatePickerMarker(pos, landmark.name);
                        googleMap.animateCamera(CameraUpdateFactory.newLatLngZoom(pos, CAMPUS_ZOOM));
                    } else {
                        showFallbackMapNotice();
                    }
                });
                chipGroupLandmarks.addView(chip);
            }
        } else {
            List<CampusItem> items = getFilteredItems();
            for (CampusItem item : items) {
                Chip chip = new Chip(this);
                chip.setText(item.getTitle());
                chip.setOnClickListener(v -> {
                    selectItemForPreview(item);
                    if (googleMap != null) {
                        LatLng pos = new LatLng(item.getLatitude(), item.getLongitude());
                        googleMap.animateCamera(CameraUpdateFactory.newLatLngZoom(pos, CAMPUS_ZOOM));
                        for (Map.Entry<Marker, CampusItem> entry : markerItemMap.entrySet()) {
                            if (entry.getValue().getItemId().equals(item.getItemId())) {
                                entry.getKey().showInfoWindow();
                                break;
                            }
                        }
                    } else {
                        showFallbackMapNotice();
                    }
                });
                chipGroupLandmarks.addView(chip);
            }
        }
    }

    private List<CampusItem> getFilteredItems() {
        List<CampusItem> all = dataSource.getAllItems();
        if (CampusDataSource.CATEGORY_ALL.equalsIgnoreCase(activeFilter)) {
            return all;
        }
        List<CampusItem> filtered = new ArrayList<>();
        for (CampusItem item : all) {
            if (activeFilter.equalsIgnoreCase(item.getItemType())) {
                filtered.add(item);
            }
        }
        return filtered;
    }

    private void selectItemForPreview(@NonNull CampusItem item) {
        selectedItem = item;
        layoutBrowseCard.setVisibility(View.VISIBLE);
        tvMapItemTitle.setText(item.getTitle());
        tvMapItemDate.setText(item.getDate());
        tvMapItemLocation.setText(item.getLocation() + " ("
                + CampusLocationHelper.formatCoordinates(item.getLatitude(), item.getLongitude()) + ")");

        if (item.isRecovered()) {
            tvMapItemBadge.setText(R.string.status_recovered);
            tvMapItemBadge.setBackgroundResource(R.drawable.bg_badge_recovered);
            tvMapItemBadge.setTextColor(ContextCompat.getColor(this, R.color.status_recovered));
        } else if (item.isLost()) {
            tvMapItemBadge.setText(R.string.status_lost);
            tvMapItemBadge.setBackgroundResource(R.drawable.bg_badge_lost);
            tvMapItemBadge.setTextColor(ContextCompat.getColor(this, R.color.status_lost));
        } else {
            tvMapItemBadge.setText(R.string.status_found);
            tvMapItemBadge.setBackgroundResource(R.drawable.bg_badge_found);
            tvMapItemBadge.setTextColor(ContextCompat.getColor(this, R.color.status_found));
        }
    }

    private void updatePickedLocationPreview(double lat, double lng, @NonNull String label) {
        pickedLat = lat;
        pickedLng = lng;
        pickedLocationName = label;
        tvPickLocationName.setText(label);
        tvPickCoordinates.setText(getString(
                R.string.maps_selected_coords,
                CampusLocationHelper.formatCoordinates(lat, lng)
        ));
    }

    private void updatePickerMarker(@NonNull LatLng pos, @NonNull String title) {
        if (googleMap == null) return;
        if (pickerMarker != null) {
            pickerMarker.remove();
        }
        pickerMarker = googleMap.addMarker(new MarkerOptions()
                .position(pos)
                .title(title)
                .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE)));
        if (pickerMarker != null) {
            pickerMarker.showInfoWindow();
        }
    }

    private boolean hasLocationPermission() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void requestOrCenterLocation() {
        if (hasLocationPermission()) {
            enableAndCenterMyLocation();
        } else {
            locationPermissionLauncher.launch(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
            });
        }
    }

    @SuppressLint("MissingPermission")
    private void enableMyLocationLayerSafely() {
        if (googleMap != null && hasLocationPermission()) {
            try {
                googleMap.setMyLocationEnabled(true);
            } catch (SecurityException ignored) {
            }
        }
    }

    @SuppressLint("MissingPermission")
    private void enableAndCenterMyLocation() {
        if (!hasLocationPermission()) return;
        enableMyLocationLayerSafely();
        try {
            fusedLocationClient.getLastLocation()
                    .addOnSuccessListener(this, location -> {
                        if (location != null) {
                            double lat = location.getLatitude();
                            double lng = location.getLongitude();
                            if (isPickMode) {
                                String label = CampusLocationHelper.describeApproximateLocation(lat, lng);
                                updatePickedLocationPreview(lat, lng, label);
                                if (googleMap != null) {
                                    LatLng pos = new LatLng(lat, lng);
                                    updatePickerMarker(pos, label);
                                    googleMap.animateCamera(CameraUpdateFactory.newLatLngZoom(pos, CAMPUS_ZOOM));
                                }
                            } else if (googleMap != null) {
                                googleMap.animateCamera(CameraUpdateFactory.newLatLngZoom(
                                        new LatLng(lat, lng), CAMPUS_ZOOM));
                            }
                            Toast.makeText(this, R.string.maps_my_location_updated, Toast.LENGTH_SHORT).show();
                        } else {
                            Toast.makeText(this, R.string.maps_location_unavailable, Toast.LENGTH_SHORT).show();
                        }
                    })
                    .addOnFailureListener(e ->
                            Toast.makeText(this, R.string.maps_location_unavailable, Toast.LENGTH_SHORT).show());
        } catch (Exception e) {
            Toast.makeText(this, R.string.maps_location_unavailable, Toast.LENGTH_SHORT).show();
        }
    }
}
