package com.example;

import android.app.Activity;
import android.content.Intent;
import android.view.View;
import android.widget.TextView;

import androidx.test.core.app.ApplicationProvider;

import com.example.activities.MapsActivity;
import com.example.repositories.CampusDataSource;
import com.example.utils.CampusLocationHelper;
import com.google.android.material.chip.ChipGroup;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowActivity;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35)
public class MapsRobolectricTest {

    @Before
    public void setUp() {
        CampusDataSource.init(ApplicationProvider.getApplicationContext());
    }

    @Test
    public void locationHelperResolvesCampusLandmarkAndCoordinates() {
        String nearLibrary = CampusLocationHelper.describeApproximateLocation(37.4279, -122.1675);
        assertEquals("Near Main Library", nearLibrary);

        String remotePin = CampusLocationHelper.describeApproximateLocation(40.7128, -74.0060);
        assertTrue(remotePin.startsWith("Campus Pin ("));
    }

    @Test
    public void mapsActivityBrowseModeFocusesSelectedItemAndFiltersPins() {
        Intent intent = new Intent();
        intent.putExtra(MapsActivity.EXTRA_FOCUS_ITEM_ID, "itm_101");

        MapsActivity activity = Robolectric.buildActivity(MapsActivity.class, intent)
                .setup()
                .get();

        TextView tvTitle = activity.findViewById(R.id.tvMapItemTitle);
        assertEquals("MacBook Air USB-C Charger", tvTitle.getText().toString());
        assertEquals(View.VISIBLE, activity.findViewById(R.id.scrollMapFilters).getVisibility());

        activity.findViewById(R.id.chipMapFound).performClick();
        ChipGroup pinStrip = activity.findViewById(R.id.chipGroupLandmarks);
        assertTrue(pinStrip.getChildCount() > 0);
    }

    @Test
    public void mapsActivityPickModeReturnsSelectedLandmarkResult() {
        Intent intent = new Intent();
        intent.putExtra(MapsActivity.EXTRA_PICK_LOCATION, true);

        MapsActivity activity = Robolectric.buildActivity(MapsActivity.class, intent)
                .setup()
                .get();

        assertEquals(View.GONE, activity.findViewById(R.id.scrollMapFilters).getVisibility());
        assertEquals(View.VISIBLE, activity.findViewById(R.id.layoutMapPickCard).getVisibility());

        ChipGroup landmarks = activity.findViewById(R.id.chipGroupLandmarks);
        assertTrue(landmarks.getChildCount() >= 2);
        landmarks.getChildAt(1).performClick(); // Science Block

        activity.findViewById(R.id.btnConfirmMapLocation).performClick();

        ShadowActivity shadow = Shadows.shadowOf(activity);
        assertEquals(Activity.RESULT_OK, shadow.getResultCode());
        Intent result = shadow.getResultIntent();
        assertNotNull(result);
        assertEquals("Science Block", result.getStringExtra(MapsActivity.EXTRA_RESULT_LOCATION_NAME));
        assertEquals(37.4268, result.getDoubleExtra(MapsActivity.EXTRA_RESULT_LAT, 0.0), 0.001);
    }
}
