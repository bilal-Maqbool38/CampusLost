package com.example.activities;

import android.annotation.SuppressLint;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.net.http.SslError;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.webkit.SslErrorHandler;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.example.R;
import com.example.preferences.SessionManager;
import com.example.utils.EdgeToEdgeHelper;
import com.example.utils.NetworkUtils;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.Locale;

/**
 * In-app Mini Browser using Android WebView for visiting campus portals, university guides,
 * or a user-configured custom website URL saved in SharedPreferences.
 */
public class WebBrowserActivity extends AppCompatActivity {

    public static final String EXTRA_INITIAL_URL = "extra_initial_url";

    private static final String URL_WIKIPEDIA = "https://www.wikipedia.org";
    private static final String URL_ANDROID_DOCS = "https://developer.android.com";

    private SessionManager sessionManager;

    private MaterialToolbar toolbar;
    private TextInputLayout tilWebUrl;
    private TextInputEditText etWebUrl;
    private ProgressBar progressBar;
    private WebView webView;
    private LinearLayout layoutWebError;
    private TextView tvWebErrorTitle;
    private TextView tvWebErrorMessage;

    private ImageButton btnBack;
    private ImageButton btnForward;

    private String lastRequestedUrl;
    private boolean pageHadError;

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_web_browser);
        EdgeToEdgeHelper.setup(this, findViewById(R.id.webBrowserRoot));

        sessionManager = new SessionManager(this);

        toolbar = findViewById(R.id.toolbarWebBrowser);
        toolbar.setNavigationOnClickListener(v -> finish());

        tilWebUrl = findViewById(R.id.tilWebUrl);
        etWebUrl = findViewById(R.id.etWebUrl);
        progressBar = findViewById(R.id.webProgressBar);
        webView = findViewById(R.id.webView);
        layoutWebError = findViewById(R.id.layoutWebError);
        tvWebErrorTitle = findViewById(R.id.tvWebErrorTitle);
        tvWebErrorMessage = findViewById(R.id.tvWebErrorMessage);

        btnBack = findViewById(R.id.btnWebBack);
        btnForward = findViewById(R.id.btnWebForward);
        ImageButton btnRefresh = findViewById(R.id.btnWebRefresh);
        ImageButton btnHome = findViewById(R.id.btnWebHome);
        ImageButton btnSetHome = findViewById(R.id.btnWebSetHome);
        ImageButton btnExternal = findViewById(R.id.btnWebExternal);

        configureWebView();
        setupAddressBarAndChips();
        setupBottomControls(btnRefresh, btnHome, btnSetHome, btnExternal);

        findViewById(R.id.btnWebRetry).setOnClickListener(v -> {
            if (!TextUtils.isEmpty(lastRequestedUrl)) {
                loadNormalizedUrl(lastRequestedUrl);
            } else {
                loadNormalizedUrl(sessionManager.getCustomWebsiteUrl());
            }
        });
        findViewById(R.id.btnWebOfflineGuide).setOnClickListener(v -> loadOfflineCampusGuide());

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (webView != null && webView.canGoBack()) {
                    webView.goBack();
                } else {
                    setEnabled(false);
                    getOnBackPressedDispatcher().onBackPressed();
                }
            }
        });

        String initialUrl = getIntent().getStringExtra(EXTRA_INITIAL_URL);
        if (TextUtils.isEmpty(initialUrl)) {
            initialUrl = sessionManager.getCustomWebsiteUrl();
        }
        loadNormalizedUrl(initialUrl);
    }

    @SuppressLint("SetJavaScriptEnabled")
    private void configureWebView() {
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setBuiltInZoomControls(true);
        settings.setDisplayZoomControls(false);
        settings.setUseWideViewPort(true);
        settings.setLoadWithOverviewMode(true);
        // Restrict local file/content URI access for WebView security
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);

        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView view, int newProgress) {
                if (newProgress < 100) {
                    progressBar.setVisibility(View.VISIBLE);
                    progressBar.setProgress(newProgress);
                } else {
                    progressBar.setVisibility(View.GONE);
                }
            }

            @Override
            public void onReceivedTitle(WebView view, String title) {
                if (!TextUtils.isEmpty(title) && !title.startsWith("about:")) {
                    toolbar.setTitle(title);
                }
            }
        });

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri uri = request.getUrl();
                if (uri == null) return false;
                String scheme = uri.getScheme() != null ? uri.getScheme().toLowerCase(Locale.US) : "";
                if ("http".equals(scheme) || "https".equals(scheme)) {
                    return false; // Handle inside WebView
                }
                // Handle tel:, mailto:, etc. safely via external Activity without executing dangerous schemes
                if ("mailto".equals(scheme) || "tel".equals(scheme)) {
                    openExternalUri(uri);
                }
                return true;
            }

            @Override
            public void onPageStarted(WebView view, String url, Bitmap favicon) {
                super.onPageStarted(view, url, favicon);
                pageHadError = false;
                layoutWebError.setVisibility(View.GONE);
                webView.setVisibility(View.VISIBLE);
                if (!TextUtils.isEmpty(url) && !url.startsWith("data:") && !url.startsWith("about:")) {
                    etWebUrl.setText(url);
                    lastRequestedUrl = url;
                }
                updateNavigationButtons();
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                progressBar.setVisibility(View.GONE);
                if (!pageHadError) {
                    layoutWebError.setVisibility(View.GONE);
                    webView.setVisibility(View.VISIBLE);
                }
                updateNavigationButtons();
            }

            @Override
            public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                super.onReceivedError(view, request, error);
                if (request != null && request.isForMainFrame()) {
                    showErrorState(
                            getString(R.string.web_error_title),
                            getString(R.string.web_error_message)
                    );
                }
            }

            @Override
            public void onReceivedSslError(WebView view, SslErrorHandler handler, SslError error) {
                // Security policy: never ignore or proceed on SSL certificate errors
                handler.cancel();
                showErrorState(
                        getString(R.string.web_error_title),
                        getString(R.string.web_ssl_blocked)
                );
                Toast.makeText(WebBrowserActivity.this, R.string.web_ssl_blocked, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void setupAddressBarAndChips() {
        findViewById(R.id.btnWebGo).setOnClickListener(v -> submitAddressBar());

        etWebUrl.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_GO || actionId == EditorInfo.IME_ACTION_DONE) {
                submitAddressBar();
                return true;
            }
            return false;
        });

        findViewById(R.id.chipSavedHome).setOnClickListener(v ->
                loadNormalizedUrl(sessionManager.getCustomWebsiteUrl()));
        findViewById(R.id.chipOfflineGuide).setOnClickListener(v -> loadOfflineCampusGuide());
        findViewById(R.id.chipWikipedia).setOnClickListener(v -> loadNormalizedUrl(URL_WIKIPEDIA));
        findViewById(R.id.chipAndroidDocs).setOnClickListener(v -> loadNormalizedUrl(URL_ANDROID_DOCS));
    }

    private void setupBottomControls(
            ImageButton btnRefresh,
            ImageButton btnHome,
            ImageButton btnSetHome,
            ImageButton btnExternal
    ) {
        btnBack.setOnClickListener(v -> {
            if (webView.canGoBack()) {
                webView.goBack();
            }
        });

        btnForward.setOnClickListener(v -> {
            if (webView.canGoForward()) {
                webView.goForward();
            }
        });

        btnRefresh.setOnClickListener(v -> {
            if (layoutWebError.getVisibility() == View.VISIBLE && !TextUtils.isEmpty(lastRequestedUrl)) {
                loadNormalizedUrl(lastRequestedUrl);
            } else {
                webView.reload();
            }
        });

        btnHome.setOnClickListener(v -> loadNormalizedUrl(sessionManager.getCustomWebsiteUrl()));

        btnSetHome.setOnClickListener(v -> {
            String candidate = etWebUrl.getText() != null ? etWebUrl.getText().toString() : "";
            String normalized = normalizeUrl(candidate);
            if (normalized == null) {
                tilWebUrl.setError(getString(R.string.web_invalid_url));
                return;
            }
            tilWebUrl.setError(null);
            sessionManager.setCustomWebsiteUrl(normalized);
            Toast.makeText(this, getString(R.string.web_home_saved, normalized), Toast.LENGTH_SHORT).show();
        });

        btnExternal.setOnClickListener(v -> {
            String candidate = etWebUrl.getText() != null ? etWebUrl.getText().toString() : lastRequestedUrl;
            String normalized = normalizeUrl(candidate);
            if (normalized == null) {
                Toast.makeText(this, R.string.web_invalid_url, Toast.LENGTH_SHORT).show();
                return;
            }
            openExternalUri(Uri.parse(normalized));
        });

        updateNavigationButtons();
    }

    private void submitAddressBar() {
        hideKeyboard();
        String raw = etWebUrl.getText() != null ? etWebUrl.getText().toString() : "";
        loadNormalizedUrl(raw);
    }

    public void loadNormalizedUrl(@Nullable String rawUrl) {
        String normalized = normalizeUrl(rawUrl);
        if (normalized == null) {
            tilWebUrl.setError(getString(R.string.web_invalid_url));
            return;
        }
        tilWebUrl.setError(null);
        etWebUrl.setText(normalized);
        lastRequestedUrl = normalized;

        if (!NetworkUtils.isOnline(this)) {
            showErrorState(
                    getString(R.string.web_error_title),
                    getString(R.string.web_error_message)
            );
            return;
        }

        layoutWebError.setVisibility(View.GONE);
        webView.setVisibility(View.VISIBLE);
        webView.loadUrl(normalized);
    }

    /**
     * Normalizes user-entered URLs, prepending https:// when no scheme is provided,
     * and rejects unsafe or unsupported schemes (javascript:, file:, content:, data:).
     *
     * @return valid http/https URL string, or null if invalid/blocked.
     */
    @Nullable
    public static String normalizeUrl(@Nullable String rawInput) {
        if (rawInput == null) {
            return null;
        }
        String trimmed = rawInput.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        String lower = trimmed.toLowerCase(Locale.US);
        if (lower.startsWith("javascript:")
                || lower.startsWith("file:")
                || lower.startsWith("content:")
                || lower.startsWith("data:")
                || lower.startsWith("intent:")) {
            return null;
        }
        String candidate = trimmed;
        if (!lower.startsWith("http://") && !lower.startsWith("https://")) {
            if (trimmed.contains("://")) {
                return null;
            }
            candidate = "https://" + trimmed;
        }
        Uri parsed = Uri.parse(candidate);
        String host = parsed.getHost();
        if (host == null || host.trim().isEmpty() || !host.contains(".")) {
            // Allow localhost or IP addresses explicitly if needed
            if (!"localhost".equalsIgnoreCase(host) && !"10.0.2.2".equals(host)) {
                return null;
            }
        }
        return candidate;
    }

    private void loadOfflineCampusGuide() {
        pageHadError = false;
        tilWebUrl.setError(null);
        layoutWebError.setVisibility(View.GONE);
        webView.setVisibility(View.VISIBLE);
        toolbar.setTitle(R.string.web_offline_guide_title);

        String html = "<!DOCTYPE html><html><head>"
                + "<meta name='viewport' content='width=device-width, initial-scale=1.0'>"
                + "<style>"
                + "body{font-family:sans-serif;margin:0;padding:20px;background:#F5F7FB;color:#0F172A;line-height:1.5;}"
                + ".hero{background:#1A357A;color:#fff;padding:20px;border-radius:16px;margin-bottom:16px;}"
                + ".hero h2{margin:0 0 6px 0;font-size:20px;}"
                + ".card{background:#fff;padding:16px;border-radius:12px;margin-bottom:12px;border:1px solid #CBD5E1;}"
                + "h3{margin:0 0 8px 0;color:#1A357A;font-size:16px;}"
                + "ul{margin:0;padding-left:18px;}"
                + "</style></head><body>"
                + "<div class='hero'><h2>Campus Lost &amp; Found Desk</h2>"
                + "<p>Student Recovery Guidelines &amp; Campus Drop-off Locations</p></div>"
                + "<div class='card'><h3>Main Campus Drop-off Desks</h3><ul>"
                + "<li><strong>Central Library Front Desk:</strong> Open 8:00 AM – 10:00 PM</li>"
                + "<li><strong>Student Union Welcome Center:</strong> Open 24/7 for Student IDs &amp; Keys</li>"
                + "<li><strong>Engineering Building Security Booth:</strong> Electronics &amp; Lab Gear</li>"
                + "</ul></div>"
                + "<div class='card'><h3>How to Verify Ownership</h3><ul>"
                + "<li>Submit a Recovery Request inside CampusLostFound with unique identifiers.</li>"
                + "<li>Bring your University Student ID card when picking up items.</li>"
                + "<li>Never share sensitive personal passwords or financial PINs.</li>"
                + "</ul></div>"
                + "</body></html>";

        webView.loadDataWithBaseURL("https://campuslostfound.local/guide", html, "text/html", "UTF-8", null);
    }

    private void showErrorState(@NonNull String title, @NonNull String message) {
        pageHadError = true;
        progressBar.setVisibility(View.GONE);
        webView.setVisibility(View.GONE);
        layoutWebError.setVisibility(View.VISIBLE);
        tvWebErrorTitle.setText(title);
        tvWebErrorMessage.setText(message);
        updateNavigationButtons();
    }

    private void updateNavigationButtons() {
        boolean canBack = webView != null && webView.canGoBack();
        boolean canForward = webView != null && webView.canGoForward();
        btnBack.setEnabled(canBack);
        btnBack.setAlpha(canBack ? 1.0f : 0.35f);
        btnForward.setEnabled(canForward);
        btnForward.setAlpha(canForward ? 1.0f : 0.35f);
    }

    private void openExternalUri(Uri uri) {
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, uri);
            startActivity(intent);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, R.string.web_no_external_browser, Toast.LENGTH_SHORT).show();
        }
    }

    private void hideKeyboard() {
        View focus = getCurrentFocus();
        if (focus != null) {
            InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
            if (imm != null) {
                imm.hideSoftInputFromWindow(focus.getWindowToken(), 0);
            }
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (webView != null) {
            webView.onResume();
        }
    }

    @Override
    protected void onPause() {
        if (webView != null) {
            webView.onPause();
        }
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        if (webView != null) {
            webView.stopLoading();
            webView.destroy();
        }
        super.onDestroy();
    }
}
