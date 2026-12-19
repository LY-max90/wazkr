package ly.max90.wazkr;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.webkit.CookieManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;

public class MainActivity extends Activity {
    private WebView webView;
    private static final String HOME = "https://ly-max90.github.io/wazkr/";

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.rgb(18, 61, 50));
        getWindow().setNavigationBarColor(Color.rgb(18, 61, 50));
        CookieManager.getInstance().setAcceptCookie(true);

        webView = new WebView(this);
        webView.setBackgroundColor(Color.rgb(245, 243, 236));
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        settings.setJavaScriptCanOpenWindowsAutomatically(false);
        webView.setWebChromeClient(new WebChromeClient());
        webView.setWebViewClient(new WebViewClient());
        webView.addJavascriptInterface(new AppBridge(), "AndroidWazkr");
        setContentView(webView, new FrameLayout.LayoutParams(-1, -1));

        if (state == null) webView.loadUrl(HOME);
        else webView.restoreState(state);
    }

    private final class AppBridge {
        @JavascriptInterface public void openFacebookBrowser() {
            runOnUiThread(() -> startActivity(new Intent(MainActivity.this, FacebookBrowserActivity.class)));
        }
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        if (webView != null) webView.saveState(out);
        super.onSaveInstanceState(out);
    }

    @Override public void onBackPressed() {
        if (webView != null && webView.canGoBack()) webView.goBack();
        else super.onBackPressed();
    }

    @Override protected void onDestroy() {
        if (webView != null) {
            webView.removeJavascriptInterface("AndroidWazkr");
            webView.destroy();
        }
        super.onDestroy();
    }
}
