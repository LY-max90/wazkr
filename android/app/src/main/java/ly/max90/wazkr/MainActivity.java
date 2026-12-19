package ly.max90.wazkr;

import android.app.Activity;
import android.content.Intent;
import android.content.ClipboardManager;
import android.content.ClipData;
import android.content.Context;
import android.widget.Toast;
import android.net.Uri;
import android.graphics.Color;
import android.os.Bundle;
import android.webkit.CookieManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.WebResourceRequest;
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
        webView.addJavascriptInterface(new AppBridge(), "AndroidWazkr");
        webView.setWebViewClient(new WebViewClient() {
            private boolean isTrusted(String url) {
                try {
                    android.net.Uri uri = android.net.Uri.parse(url);
                    return "https".equalsIgnoreCase(uri.getScheme())
                        && "ly-max90.github.io".equalsIgnoreCase(uri.getHost())
                        && (uri.getPath() == null || uri.getPath().startsWith("/wazkr"));
                } catch (Exception ignored) { return false; }
            }
            @Override public void onPageStarted(WebView view, String url, android.graphics.Bitmap icon) {
                if (isTrusted(url)) view.addJavascriptInterface(new AppBridge(), "AndroidWazkr");
                else view.removeJavascriptInterface("AndroidWazkr");
                super.onPageStarted(view, url, icon);
            }
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                String url = request.getUrl().toString();
                if (isTrusted(url)) return false;
                try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))); }
                catch (Exception ignored) { }
                return true;
            }
            @Override public boolean shouldOverrideUrlLoading(WebView view, String url) {
                if (isTrusted(url)) return false;
                try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))); }
                catch (Exception ignored) { }
                return true;
            }
        });
        setContentView(webView, new FrameLayout.LayoutParams(-1, -1));

        if (state == null) webView.loadUrl(HOME);
        else webView.restoreState(state);
    }

    private final class AppBridge {
        @JavascriptInterface public void copyText(String value) {
            if (value == null) return;
            runOnUiThread(() -> {
                ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                clipboard.setPrimaryClip(ClipData.newPlainText("وَذَكِّرْ", value));
                Toast.makeText(MainActivity.this, "تم نسخ النص", Toast.LENGTH_SHORT).show();
            });
        }
        @JavascriptInterface public void openFacebookBrowser() {
            runOnUiThread(() -> startActivity(new Intent(MainActivity.this, FacebookBrowserActivity.class)));
        }
        @JavascriptInterface public void prepareFacebookPost(String postText) {
            if (postText == null || postText.trim().isEmpty()) return;
            runOnUiThread(() -> {
                Intent intent = new Intent(MainActivity.this, FacebookBrowserActivity.class);
                intent.putExtra("wazkr_post_text", postText);
                startActivity(intent);
            });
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
