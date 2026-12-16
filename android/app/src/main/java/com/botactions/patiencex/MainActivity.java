package com.botactions.patiencex;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Insets;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.window.OnBackInvokedCallback;
import android.window.OnBackInvokedDispatcher;

import java.util.Locale;

public class MainActivity extends Activity {
    private WebView webView;
    private float safeTop;
    private float safeRight;
    private float safeBottom;
    private float safeLeft;
    private boolean pageLoaded;
    private volatile boolean overlayOpen;
    private Object backInvokedCallback;
    private boolean backCallbackRegistered;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        webView = new WebView(this);
        setContentView(webView);
        configureEdgeToEdge();

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(true);
        settings.setMediaPlaybackRequiresUserGesture(false);
        settings.setSupportZoom(false);
        settings.setBuiltInZoomControls(false);
        settings.setDisplayZoomControls(false);

        webView.setOverScrollMode(View.OVER_SCROLL_NEVER);
        webView.setHorizontalScrollBarEnabled(false);
        webView.setVerticalScrollBarEnabled(false);
        webView.setHapticFeedbackEnabled(false);
        webView.setLongClickable(false);
        webView.setOnLongClickListener(v -> true);
        webView.setBackgroundColor(0xFF0C4433);

        webView.addJavascriptInterface(new AndroidBridge(), "AndroidBridge");
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                pageLoaded = true;
                applySafeInsetsToWeb();
            }
        });

        webView.setOnApplyWindowInsetsListener((v, insets) -> {
            float density = getResources().getDisplayMetrics().density;
            if (density <= 0f) {
                density = 1f;
            }
            if (Build.VERSION.SDK_INT >= 30) {
                Insets bars = insets.getInsets(
                        WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                safeTop = bars.top / density;
                safeRight = bars.right / density;
                safeBottom = bars.bottom / density;
                safeLeft = bars.left / density;
            } else {
                safeTop = insets.getSystemWindowInsetTop() / density;
                safeRight = insets.getSystemWindowInsetRight() / density;
                safeBottom = insets.getSystemWindowInsetBottom() / density;
                safeLeft = insets.getSystemWindowInsetLeft() / density;
            }
            applySafeInsetsToWeb();
            return insets;
        });

        webView.loadUrl("file:///android_asset/index.html");
        webView.requestApplyInsets();
    }

    private void configureEdgeToEdge() {
        Window window = getWindow();
        window.setStatusBarColor(Color.TRANSPARENT);
        window.setNavigationBarColor(Color.TRANSPARENT);

        if (Build.VERSION.SDK_INT >= 28) {
            WindowManager.LayoutParams lp = window.getAttributes();
            lp.layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
            window.setAttributes(lp);
        }

        if (Build.VERSION.SDK_INT >= 30) {
            window.setDecorFitsSystemWindows(false);
            WindowInsetsController controller = window.getInsetsController();
            if (controller != null) {
                controller.setSystemBarsAppearance(
                        0,
                        WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                                | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS);
            }
        } else {
            window.getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                            | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        }
    }

    private void applySafeInsetsToWeb() {
        if (!pageLoaded || webView == null) {
            return;
        }
        String js = String.format(
                Locale.US,
                "window.__setSafeAreaInsets && window.__setSafeAreaInsets(%.2f, %.2f, %.2f, %.2f);",
                safeTop, safeRight, safeBottom, safeLeft);
        webView.evaluateJavascript(js, null);
    }

    private void updateBackCallback(boolean open) {
        overlayOpen = open;
        if (Build.VERSION.SDK_INT < 33) {
            return;
        }
        OnBackInvokedDispatcher dispatcher = getOnBackInvokedDispatcher();
        if (backInvokedCallback == null) {
            backInvokedCallback = (OnBackInvokedCallback) () -> {
                if (webView != null) {
                    webView.evaluateJavascript(
                            "window.__handleBack && window.__handleBack();",
                            null);
                }
            };
        }
        OnBackInvokedCallback callback = (OnBackInvokedCallback) backInvokedCallback;
        if (open && !backCallbackRegistered) {
            dispatcher.registerOnBackInvokedCallback(
                    OnBackInvokedDispatcher.PRIORITY_DEFAULT, callback);
            backCallbackRegistered = true;
        } else if (!open && backCallbackRegistered) {
            dispatcher.unregisterOnBackInvokedCallback(callback);
            backCallbackRegistered = false;
        }
    }

    @Override
    protected void onPause() {
        if (webView != null) {
            webView.evaluateJavascript(
                    "window.__onLifecycle && window.__onLifecycle('pause');", null);
            webView.onPause();
        }
        super.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (webView != null) {
            webView.onResume();
            webView.evaluateJavascript(
                    "window.__onLifecycle && window.__onLifecycle('resume');", null);
        }
    }

    @Override
    protected void onDestroy() {
        if (webView != null) {
            webView.destroy();
            webView = null;
        }
        super.onDestroy();
    }

    @SuppressWarnings("deprecation")
    @Override
    public void onBackPressed() {
        if (overlayOpen && webView != null) {
            webView.evaluateJavascript("window.__handleBack && window.__handleBack();", null);
            return;
        }
        if (webView != null && webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }

    private final class AndroidBridge {
        @JavascriptInterface
        public void setOverlayOpen(final boolean open) {
            runOnUiThread(() -> updateBackCallback(open));
        }
    }
}
