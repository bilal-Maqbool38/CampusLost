package com.example.utils;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.text.TextUtils;

import androidx.annotation.NonNull;

import com.example.BuildConfig;
import com.example.activities.WebBrowserActivity;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Provides campus landmark coordinates, approximate location helpers,
 * API key detection, and external Google Maps navigation intents.
 */
public final class CampusLocationHelper {

    public static final double DEFAULT_CAMPUS_LAT = 37.4275;
    public static final double DEFAULT_CAMPUS_LNG = -122.1697;

    public static final class CampusLandmark {
        public final String name;
        public final double latitude;
        public final double longitude;

        public CampusLandmark(String name, double latitude, double longitude) {
            this.name = name;
            this.latitude = latitude;
            this.longitude = longitude;
        }
    }

    private static final List<CampusLandmark> LANDMARKS = Arrays.asList(
            new CampusLandmark("Main Library", 37.4279, -122.1675),
            new CampusLandmark("Science Block", 37.4268, -122.1712),
            new CampusLandmark("Student Union Cafeteria", 37.4245, -122.1701),
            new CampusLandmark("Engineering Quad", 37.4284, -122.1731),
            new CampusLandmark("Computer Science Lab", 37.4292, -122.1739),
            new CampusLandmark("Campus Recreation Center", 37.4252, -122.1649)
    );

    private CampusLocationHelper() {
    }

    @NonNull
    public static List<CampusLandmark> getCampusLandmarks() {
        return LANDMARKS;
    }

    public static boolean isMapsApiKeyConfigured() {
        String key = BuildConfig.MAPS_API_KEY;
        return !TextUtils.isEmpty(key)
                && !"MY_MAPS_API_KEY".equalsIgnoreCase(key.trim())
                && !"null".equalsIgnoreCase(key.trim());
    }

    @NonNull
    public static String formatCoordinates(double lat, double lng) {
        return String.format(Locale.US, "%.4f, %.4f", lat, lng);
    }

    /**
     * Resolves an approximate campus landmark label for a chosen latitude/longitude.
     */
    @NonNull
    public static String describeApproximateLocation(double lat, double lng) {
        CampusLandmark closest = null;
        double minDistSq = Double.MAX_VALUE;
        for (CampusLandmark landmark : LANDMARKS) {
            double dLat = landmark.latitude - lat;
            double dLng = landmark.longitude - lng;
            double distSq = dLat * dLat + dLng * dLng;
            if (distSq < minDistSq) {
                minDistSq = distSq;
                closest = landmark;
            }
        }
        // Within ~350 meters of a known campus building
        if (closest != null && minDistSq < 0.000015) {
            return "Near " + closest.name;
        }
        return "Campus Pin (" + formatCoordinates(lat, lng) + ")";
    }

    /**
     * Launches external Google Maps navigation with safe fallback to web Maps URL.
     */
    public static void openExternalGoogleMaps(
            @NonNull Context context,
            double lat,
            double lng,
            @NonNull String label
    ) {
        String encodedLabel = Uri.encode(label);
        Uri geoUri = Uri.parse(String.format(
                Locale.US, "geo:%f,%f?q=%f,%f(%s)", lat, lng, lat, lng, encodedLabel));
        Intent mapIntent = new Intent(Intent.ACTION_VIEW, geoUri);
        mapIntent.setPackage("com.google.android.apps.maps");
        try {
            context.startActivity(mapIntent);
            return;
        } catch (ActivityNotFoundException ignored) {
            // Fall through to generic geo/web Maps
        }

        Uri webMapsUri = Uri.parse(String.format(
                Locale.US, "https://www.google.com/maps/search/?api=1&query=%f,%f", lat, lng));
        try {
            context.startActivity(new Intent(Intent.ACTION_VIEW, webMapsUri));
        } catch (ActivityNotFoundException e) {
            Intent webIntent = new Intent(context, WebBrowserActivity.class);
            webIntent.putExtra(WebBrowserActivity.EXTRA_INITIAL_URL, webMapsUri.toString());
            context.startActivity(webIntent);
        }
    }
}
