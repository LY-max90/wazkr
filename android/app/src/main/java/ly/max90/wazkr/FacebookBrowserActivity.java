package ly.max90.wazkr;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.provider.Settings;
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
import android.widget.Toast;

public class FacebookBrowserActivity extends Activity {
    private WebView browser;
    private EditText address;
    private TextView status;
    private String pendingPost = "";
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

        status = new TextView(this);
        status.setText("افتح إنشاء منشور في فيسبوك، ثم أدرج النص. يتطلب النشر التلقائي تفعيل خدمة إمكانية الوصول.");
        status.setTextSize(12);
        status.setPadding(12, 8, 12, 8);
        status.setTextColor(Color.DKGRAY);
        root.addView(status, new LinearLayout.LayoutParams(-1, -2));

        Button enableAutomation = new Button(this);
        enableAutomation.setText("تفعيل خدمة النشر التلقائي");
        enableAutomation.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        root.addView(enableAutomation, new LinearLayout.LayoutParams(-1, -2));

        Button insertPost = new Button(this);
        insertPost.setText("إدراج المنشور ثم النشر تلقائياً");
        insertPost.setOnClickListener(v -> insertPendingPost());
        root.addView(insertPost, new LinearLayout.LayoutParams(-1, -2));

        Button backToApp = new Button(this);
        backToApp.setText("العودة إلى وَذَكِّرْ");
        backToApp.setTextColor(Color.WHITE);
        backToApp.setBackgroundColor(Color.rgb(18, 61, 50));
        backToApp.setOnClickListener(v -> finish());
        root.addView(backToApp, new LinearLayout.LayoutParams(-1, -2));
        setContentView(root);

        pendingPost = getIntent().getStringExtra("wazkr_post_text");
        if (pendingPost == null) pendingPost = "";
        if (!pendingPost.isEmpty()) status.setText("المنشور جاهز. افتح نافذة إنشاء منشور في فيسبوك ثم اضغط زر الإدراج والنشر.");
        if (state == null) browser.loadUrl(START);
        else browser.restoreState(state);
    }

    private void insertPendingPost() {
        if (pendingPost == null || pendingPost.trim().isEmpty()) {
            Toast.makeText(this, "لا يوجد نص منشور قادم من وَذَكِّرْ", Toast.LENGTH_LONG).show();
            return;
        }
        String quoted = org.json.JSONObject.quote(pendingPost);
        String js = "(function(){"
            + "var text=" + quoted + ";"
            + "var all=Array.from(document.querySelectorAll('[contenteditable=true],[role=textbox],textarea'));"
            + "var visible=all.filter(function(e){return !!(e.offsetWidth||e.offsetHeight||e.getClientRects().length);});"
            + "var hints=['بم تفكر','اكتب','what\\'s on your mind','write something'];"
            + "var target=visible.find(function(e){var s=((e.getAttribute('aria-label')||'')+' '+(e.getAttribute('placeholder')||'')).toLowerCase();return hints.some(function(h){return s.indexOf(h)>=0;});});"
            + "if(!target) target=visible.find(function(e){return e.getAttribute('contenteditable')==='true'||e.getAttribute('role')==='textbox';});"
            + "if(!target) return 'NOT_FOUND';"
            + "target.focus();"
            + "if(target.tagName==='TEXTAREA'){var setter=Object.getOwnPropertyDescriptor(HTMLTextAreaElement.prototype,'value').set;setter.call(target,text);}"
            + "else {target.innerHTML='';document.execCommand('insertText',false,text);}"
            + "target.dispatchEvent(new InputEvent('input',{bubbles:true,inputType:'insertText',data:text}));"
            + "return 'READY';"
            + "})()";
        browser.evaluateJavascript(js, value -> {
            if ("READY".equals(value) || "\"READY\"".equals(value)) {
                getSharedPreferences("wazkr_auto", MODE_PRIVATE).edit().putBoolean("armed", true).apply();
                status.setText("تم إدراج النص. يحاول وَذَكِّرْ الآن الضغط على زر النشر. تحقق من النتيجة داخل فيسبوك.");
                pendingPost = "";
            } else {
                status.setText("لم أجد مربع كتابة المنشور. افتح نافذة إنشاء منشور ثم أعد المحاولة.");
            }
        });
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
