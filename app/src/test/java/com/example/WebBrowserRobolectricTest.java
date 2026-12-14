package com.example;

import android.content.Intent;
import android.view.View;
import android.webkit.WebView;
import android.widget.ImageButton;

import com.example.activities.WebBrowserActivity;
import com.example.preferences.SessionManager;
import com.google.android.material.textfield.TextInputEditText;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35)
public class WebBrowserRobolectricTest {

    @Test
    public void normalizeUrlAddsHttpsAndBlocksUnsafeSchemes() {
        assertEquals("https://www.wikipedia.org", WebBrowserActivity.normalizeUrl("www.wikipedia.org"));
        assertEquals("https://campus.edu/portal", WebBrowserActivity.normalizeUrl("  https://campus.edu/portal  "));
        assertEquals("http://localhost:3000", WebBrowserActivity.normalizeUrl("http://localhost:3000"));

        assertNull(WebBrowserActivity.normalizeUrl(""));
        assertNull(WebBrowserActivity.normalizeUrl("   "));
        assertNull(WebBrowserActivity.normalizeUrl("javascript:alert(1)"));
        assertNull(WebBrowserActivity.normalizeUrl("file:///etc/passwd"));
        assertNull(WebBrowserActivity.normalizeUrl("data:text/html,<script>alert(1)</script>"));
        assertNull(WebBrowserActivity.normalizeUrl("content://com.example/secret"));
    }

    @Test
    public void activityLoadsInitialUrlAndSavesHomepage() {
        Intent intent = new Intent();
        intent.putExtra(WebBrowserActivity.EXTRA_INITIAL_URL, "https://www.wikipedia.org");

        WebBrowserActivity activity = Robolectric.buildActivity(WebBrowserActivity.class, intent)
                .setup()
                .get();

        WebView webView = activity.findViewById(R.id.webView);
        TextInputEditText etUrl = activity.findViewById(R.id.etWebUrl);
        ImageButton btnSetHome = activity.findViewById(R.id.btnWebSetHome);

        assertNotNull(webView);
        assertTrue(webView.getSettings().getJavaScriptEnabled());
        assertFalse(webView.getSettings().getAllowFileAccess());
        assertEquals("https://www.wikipedia.org", String.valueOf(etUrl.getText()));

        etUrl.setText("developer.android.com");
        btnSetHome.performClick();

        SessionManager sessionManager = new SessionManager(activity);
        assertEquals("https://developer.android.com", sessionManager.getCustomWebsiteUrl());
    }

    @Test
    public void offlineCampusGuideChipDisplaysWebViewContent() {
        WebBrowserActivity activity = Robolectric.buildActivity(WebBrowserActivity.class)
                .setup()
                .get();

        activity.findViewById(R.id.chipOfflineGuide).performClick();

        View errorLayout = activity.findViewById(R.id.layoutWebError);
        WebView webView = activity.findViewById(R.id.webView);
        assertEquals(View.GONE, errorLayout.getVisibility());
        assertEquals(View.VISIBLE, webView.getVisibility());
    }
}
