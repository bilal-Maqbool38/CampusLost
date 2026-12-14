package com.example;

import android.widget.AutoCompleteTextView;

import androidx.test.core.app.ApplicationProvider;

import com.example.activities.ReportItemActivity;
import com.example.repositories.CampusDataSource;
import com.example.utils.SmartItemAssistant;
import com.google.android.material.textfield.TextInputEditText;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35)
public class SmartItemAssistantRobolectricTest {

    @Before
    public void setUp() {
        CampusDataSource.init(ApplicationProvider.getApplicationContext());
    }

    @Test
    public void smartCategorySuggestionMatchesExpectedCampusCategories() {
        assertEquals("ID & Cards", SmartItemAssistant.suggestCategory("University Student ID Card Alex"));
        assertEquals("Electronics", SmartItemAssistant.suggestCategory("Apple MacBook 67W USB-C Charger"));
        assertEquals("Books & Notes", SmartItemAssistant.suggestCategory("Algorithms Textbook 4th Edition ISBN"));
        assertEquals("Keys & Bags", SmartItemAssistant.suggestCategory("Silver dorm keyring and blue backpack"));
        assertEquals("Accessories", SmartItemAssistant.suggestCategory("Black HydroFlask water bottle"));
        assertNull(SmartItemAssistant.suggestCategory("Unknown plain object"));
    }

    @Test
    public void cleanupAndTitleSuggestionNormalizeRecognizedOcrText() {
        String raw = "   \n  STANFORD   UNIVERSITY  \n\n  Student ID: 2026104  \n ";
        String cleaned = SmartItemAssistant.cleanupRecognizedText(raw);
        assertEquals("STANFORD UNIVERSITY\nStudent ID: 2026104", cleaned);
        assertEquals("STANFORD UNIVERSITY", SmartItemAssistant.suggestTitleFromText(cleaned));
    }

    @Test
    public void reportActivityAutoDetectCategoryUpdatesDropdownAndHandlesEmptyScan() {
        ReportItemActivity activity = Robolectric.buildActivity(ReportItemActivity.class)
                .setup()
                .get();

        TextInputEditText etTitle = activity.findViewById(R.id.etItemTitle);
        AutoCompleteTextView actvCategory = activity.findViewById(R.id.actvItemCategory);

        etTitle.setText("TI-84 Calculator and USB Charger");
        activity.findViewById(R.id.btnAutoSuggestCategory).performClick();
        assertEquals("Electronics", actvCategory.getText().toString());

        // Clicking OCR scan without photo should safely prompt rather than crash
        activity.findViewById(R.id.btnScanTextOcr).performClick();
    }
}
