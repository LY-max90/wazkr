package ly.max90.wazkr;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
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
    private boolean inserting = false;
    private final Handler handler = new Handler(Looper.getMainLooper());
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
                if (!pendingPost.isEmpty() && !inserting) {
                    handler.postDelayed(() -> insertPendingPost(), 900);
                }
            }
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return false;
            }
        });
        root.addView(browser, new LinearLayout.LayoutParams(-1, 0, 1));

        status = new TextView(this);
        status.setText("سجّل الدخول مرة واحدة. عند إرسال منشور سيحاول التطبيق فتح محرر المنشور وإرساله تلقائياً.");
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
        if (!pendingPost.isEmpty()) status.setText("جارٍ فتح محرر المنشور وإدراج النص...");
        if (state == null) browser.loadUrl(pendingPost.isEmpty() ? START : "https://m.facebook.com/composer/");
        else browser.restoreState(state);
    }

    private void insertPendingPost() {
        if (pendingPost == null || pendingPost.trim().isEmpty() || inserting) return;
        inserting = true;
        getSharedPreferences("wazkr_auto", MODE_PRIVATE).edit().putBoolean("armed", false).apply();
        String quoted = org.json.JSONObject.quote(pendingPost);
        String js = "(function(){"
            + "var text=" + quoted + ";"
            + "function visible(e){return !!(e&&(e.offsetWidth||e.offsetHeight||e.getClientRects().length));}"
            + "function findEditor(){var a=Array.from(document.querySelectorAll('[contenteditable=true],[role=textbox],textarea')).filter(visible);"
            + "return a.find(function(e){var s=((e.getAttribute('aria-label')||'')+' '+(e.getAttribute('placeholder')||'')).toLowerCase();return /بم تفكر|اكتب|what.s on your mind|write something|create post/.test(s);})||a.find(function(e){return e.getAttribute('contenteditable')==='true'||e.getAttribute('role')==='textbox';});}"
            + "var editor=findEditor();"
            + "if(!editor){var triggers=Array.from(document.querySelectorAll('[role=button],button,a,div[tabindex]')).filter(visible);"
            + "var trigger=triggers.find(function(e){var s=(e.innerText||e.getAttribute('aria-label')||'').trim().toLowerCase();return /بم تفكر|اكتب منشور|إنشاء منشور|what.s on your mind|create post/.test(s);});"
            + "if(trigger)trigger.click();return 'OPENING';}"
            + "editor.focus();"
            + "if(editor.tagName==='TEXTAREA'||editor.tagName==='INPUT'){var proto=editor.tagName==='TEXTAREA'?HTMLTextAreaElement.prototype:HTMLInputElement.prototype;var setter=Object.getOwnPropertyDescriptor(proto,'value').set;setter.call(editor,text);}"
            + "else{editor.innerHTML='';document.execCommand('insertText',false,text);}"
            + "editor.dispatchEvent(new InputEvent('input',{bubbles:true,inputType:'insertText',data:text}));"
            + "editor.dispatchEvent(new Event('change',{bubbles:true}));return 'READY';"
            + "})()";
        browser.evaluateJavascript(js, value -> {
            if ("READY".equals(value) || "\"READY\"".equals(value)) {
                getSharedPreferences("wazkr_auto", MODE_PRIVATE).edit().putBoolean("armed", true).apply();
                status.setText("تم إدراج النص. يجري البحث عن زر «نشر» والضغط عليه تلقائياً. انتظر وتحقق من ظهور المنشور.");
                pendingPost = "";
                inserting = false;
            } else if ("OPENING".equals(value) || "\"OPENING\"".equals(value)) {
                status.setText("فتحنا محرر المنشور. جارٍ تجهيز النص تلقائياً...");
                inserting = false;
                handler.postDelayed(this::insertPendingPost, 700);
            } else {
                status.setText("لم أتمكن من فتح محرر المنشور تلقائياً. تأكد من تسجيل الدخول وأن صفحة فيسبوك اكتملت.");
                inserting = false;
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
        handler.removeCallbacksAndMessages(null);
        if (browser != null) browser.destroy();
        super.onDestroy();
    }
}