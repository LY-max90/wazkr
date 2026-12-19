package ly.max90.wazkr;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.view.ViewGroup;
import android.webkit.CookieManager;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

public class FacebookBrowserActivity extends Activity {
    private WebView browser;
    private EditText address;
    private static final String GREEN = "#123d32";
    private static final String START = "https://m.facebook.com/";

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.rgb(18, 61, 50));
        getWindow().setNavigationBarColor(Color.rgb(18, 61, 50));
        CookieManager cookies = CookieManager.getInstance();
        cookies.setAcceptCookie(true);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.WHITE);

        TextView title = new TextView(this);
        title.setText("متصفح فيسبوك • وَذَكِّرْ");
        title.setTextColor(Color.WHITE);
        title.setTextSize(17);
        title.setPadding(16, 14, 16, 14);
        title.setBackgroundColor(Color.rgb(18, 61, 50));
        root.addView(title, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout bar = new LinearLayout(this);
        bar.setPadding(8, 6, 8, 6);
        address = new EditText(this);
        address.setSingleLine(true);
        address.setTextSize(13);
        address.setHint("https://m.facebook.com/");
        address.setText(START);
        bar.addView(address, new LinearLayout.LayoutParams(0, -2, 1));
        Button go = new Button(this);
        go.setText("اذهب");
        go.setOnClickListener(v -> navigate(address.getText().toString()));
        bar.addView(go, new LinearLayout.LayoutParams(-2, -2));
        root.addView(bar);

        browser = new WebView(this);
        WebSettings settings = browser.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        CookieManager.getInstance().setAcceptThirdPartyCookies(browser, true);
        browser.setWebChromeClient(new WebChromeClient());
        browser.setWebViewClient(new WebViewClient() {
            @Override public void onPageFinished(WebView view, String url) {
                address.setText(url);
                CookieManager.getInstance().flush();
            }
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return false;
            }
        });
        root.addView(browser, new LinearLayout.LayoutParams(-1, 0, 1));

        Button backToApp = new Button(this);
        backToApp.setText("العودة إلى وَذَكِّرْ");
        backToApp.setTextColor(Color.WHITE);
        backToApp.setBackgroundColor(Color.rgb(18, 61, 50));
        backToApp.setOnClickListener(v -> finish());
        root.addView(backToApp, new LinearLayout.LayoutParams(-1, -2));
        setContentView(root);

        if (state == null) browser.loadUrl(START);
        else browser.restoreState(state);
    }

    private void navigate(String value) {
        String url = value.trim();
        if (url.isEmpty()) return;
        if (!url.matches("(?i)^https://.*")) url = "https://" + url;
        browser.loadUrl(url);
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        if (browser != null) browser.saveState(out);
        super.onSaveInstanceState(out);
    }

    @Override public void onBackPressed() {
        if (browser != null && browser.canGoBack()) browser.goBack();
        else super.onBackPressed();
    }

    @Override protected void onPause() {
        CookieManager.getInstance().flush();
        super.onPause();
    }

    @Override protected void onDestroy() {
        if (browser != null) browser.destroy();
        super.onDestroy();
    }
}
