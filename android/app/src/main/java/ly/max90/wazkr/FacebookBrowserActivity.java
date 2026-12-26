package ly.max90.wazkr;

import android.app.Activity;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.ViewGroup;
import android.view.WindowManager;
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

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

public class FacebookBrowserActivity extends Activity {
    private WebView browser;
    private EditText address;
    private TextView status;
    private String pendingPost = "";
    private boolean inserting = false;
    private int insertionAttempts = 0;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private static final String START = "https://m.facebook.com/";
    public static final String ACTION_FACEBOOK_POST_CLICKED = "ly.max90.wazkr.FACEBOOK_POST_CLICKED";
    public static final String EXTRA_PUBLISH_CONFIRMED = "publish_confirmed";
    private boolean postReceiverRegistered = false;
    private final android.content.BroadcastReceiver postReceiver = new android.content.BroadcastReceiver() {
        @Override public void onReceive(android.content.Context context, Intent intent) {
            if (intent == null || !ACTION_FACEBOOK_POST_CLICKED.equals(intent.getAction())) return;
            boolean confirmed = intent.getBooleanExtra(EXTRA_PUBLISH_CONFIRMED, false);
            releaseScreenAwakeState();
            if (confirmed) {
                android.util.Log.i("WazkrFacebook", "Confirmed publish event received; closing Facebook immediately.");
                finish();
            } else {
                android.util.Log.w("WazkrFacebook", "Publish was not confirmed; auto-publish stopped and screen-awake flags released.");
                if (status != null) {
                    status.setText("لم يصل تأكيد نجاح النشر؛ أوقفت المحاولة وحررت إبقاء الشاشة مضاءة. تحقق من المنشور يدوياً.");
                }
            }
        }
    };
    private boolean domPublishClickSent = false;

    private void releaseScreenAwakeState() {
        getWindow().clearFlags(
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON |
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED |
                WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
        );
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(false);
            setTurnScreenOn(false);
        }
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        IntentFilter postFilter = new IntentFilter(ACTION_FACEBOOK_POST_CLICKED);
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(postReceiver, postFilter, android.content.Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(postReceiver, postFilter);
        }
        postReceiverRegistered = true;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true);
            setTurnScreenOn(true);
        } else {
            getWindow().addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED |
                WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            );
        }
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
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
            private boolean isBlockedWrongSite(String url) {
                try {
                    String host = android.net.Uri.parse(url).getHost();
                    return host != null && ("max90.github.io".equalsIgnoreCase(host)
                        || host.toLowerCase(java.util.Locale.ROOT).endsWith(".max90.github.io"));
                } catch (Exception ignored) { return false; }
            }
            @Override public void onPageStarted(WebView view, String url, android.graphics.Bitmap icon) {
                if (isBlockedWrongSite(url)) {
                    view.stopLoading();
                    status.setText("تم منع رابط غير صحيح. ارجع إلى فيسبوك أو وَذَكِّرْ.");
                    view.post(() -> view.loadUrl(START));
                    return;
                }
                super.onPageStarted(view, url, icon);
            }
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                if (isBlockedWrongSite(request.getUrl().toString())) {
                    status.setText("تم منع رابط غير صحيح لحماية وَذَكِّرْ.");
                    return true;
                }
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
        if (state != null && !pendingPost.isEmpty()) {
            android.content.SharedPreferences saved = getSharedPreferences("wazkr_auto", MODE_PRIVATE);
            String savedFingerprint = saved.getString("publish_fingerprint", "");
            if ((saved.getBoolean("prepared_post_ready", false)
                    || saved.getBoolean("paste_pending", false)
                    || saved.getBoolean("paste_attempted", false))
                    && createPostFingerprint(pendingPost.replace("\r\n", "\n").replace("\r", "\n")).equals(savedFingerprint)) {
                pendingPost = "";
                android.util.Log.i("WazkrFacebook", "Skipped duplicate paste after activity restore");
            }
        }
        if (!pendingPost.isEmpty()) status.setText("جارٍ فتح محرر المنشور وإدراج النص...");
        if (state == null) browser.loadUrl(pendingPost.isEmpty() ? START : "https://m.facebook.com/composer/");
        else browser.restoreState(state);
    }

    private void insertPendingPost() {
        if (pendingPost == null || pendingPost.trim().isEmpty() || inserting) return;
        inserting = true;
        final String normalizedText = pendingPost.replace("\r\n", "\n").replace("\r", "\n");
        if (insertionAttempts == 0) {
            String fingerprint = createPostFingerprint(normalizedText);
            android.content.SharedPreferences prefs = getSharedPreferences("wazkr_auto", MODE_PRIVATE);
            if (prefs.getBoolean("prepared_post_ready", false)
                    && fingerprint.equals(prefs.getString("publish_fingerprint", ""))) {
                pendingPost = "";
                inserting = false;
                status.setText("هذا المنشور أُدرج وتحقق منه سابقاً؛ لن نعيد إدراجه.");
                return;
            }
        }
        String quotedText = org.json.JSONObject.quote(normalizedText);
        String js = "(function(){"
            + "function visible(e){return !!(e&&(e.offsetWidth||e.offsetHeight||e.getClientRects().length));}"
            + "function findEditor(){var a=Array.from(document.querySelectorAll('[contenteditable=true],[role=textbox],textarea')).filter(visible);"
            + "return a.find(function(e){var q=((e.getAttribute('aria-label')||'')+' '+(e.getAttribute('placeholder')||'')).toLowerCase();return /بم تفكر|اكتب|what.s on your mind|write something|create post/.test(q);})"
            + "||a.find(function(e){return e.getAttribute('contenteditable')==='true'||e.getAttribute('role')==='textbox'||e.tagName==='TEXTAREA';});}"
            + "var e=findEditor();if(!e){var ts=Array.from(document.querySelectorAll('[role=button],button,a,div[tabindex]')).filter(visible);"
            + "var t=ts.find(function(x){var q=(x.innerText||x.getAttribute('aria-label')||'').trim().toLowerCase();return /بم تفكر|اكتب منشور|إنشاء منشور|what.s on your mind|create post/.test(q);});"
            + "if(t){t.click();return 'OPENING';}return 'MISSING';}"
            + "var expected=" + quotedText + ";"
            + "var current=(e.tagName==='TEXTAREA'||e.tagName==='INPUT')?e.value:(e.innerText||e.textContent||'');"
            + "if(current.trim().length>0 && current.replace(/\\r\\n?/g,'\\n')!==expected)return 'EDITOR_NOT_EMPTY';"
            + "e.focus();"
            + "if(e.tagName==='TEXTAREA'||e.tagName==='INPUT'){e.value=expected;}"
            + "else{while(e.firstChild)e.removeChild(e.firstChild);var lines=expected.split('\\n');"
            + "for(var i=0;i<lines.length;i++){if(i)e.appendChild(document.createElement('br'));e.appendChild(document.createTextNode(lines[i]));}}"
            + "try{e.dispatchEvent(new InputEvent('input',{bubbles:true,inputType:'insertText',data:expected}));}"
            + "catch(_){e.dispatchEvent(new Event('input',{bubbles:true}));}"
            + "e.dispatchEvent(new Event('change',{bubbles:true}));"
            + "setTimeout(function(){var actual=(e.tagName==='TEXTAREA'||e.tagName==='INPUT')?e.value:(e.innerText||e.textContent||'');"
            + "actual=actual.replace(/\\r\\n?/g,'\\n');window.__wazkrInsertResult=(actual===expected?'VERIFIED':'MISMATCH');},220);"
            + "return 'CHECKING';})()";
        browser.evaluateJavascript(js, value -> {
            String result = value == null ? "" : value.replace("\"", "");
            if ("OPENING".equals(result)) {
                status.setText("فتحنا محرر المنشور. جارٍ البحث عنه...");
                inserting = false;
                handler.postDelayed(this::insertPendingPost, 650);
            } else if ("CHECKING".equals(result)) {
                handler.postDelayed(() -> browser.evaluateJavascript(
                    "window.__wazkrInsertResult||'WAITING'", checked -> {
                        String verified = checked == null ? "" : checked.replace("\"", "");
                        if ("VERIFIED".equals(verified)) {
                            completeDirectInsertion(normalizedText);
                        } else {
                            retryDirectInsertion(normalizedText, verified);
                        }
                    }), 350);
            } else if ("EDITOR_NOT_EMPTY".equals(result)) {
                inserting = false;
                status.setText("محرر فيسبوك يحتوي نصاً مختلفاً؛ أوقفت الإدراج لمنع دمج منشورين.");
            } else {
                inserting = false;
                status.setText("لم يظهر محرر قابل للتحرير. لم يتم إدراج النص.");
            }
        });
    }

    private void retryDirectInsertion(String postText, String result) {
        if (insertionAttempts < 2) {
            insertionAttempts++;
            status.setText("لم يطابق النص بعد الإدراج. إعادة المحاولة " + insertionAttempts + " من 2...");
            inserting = false;
            browser.evaluateJavascript("(function(){var e=document.querySelector('[contenteditable=true],[role=textbox],textarea');"
                + "if(e){if(e.tagName==='TEXTAREA')e.value='';else e.textContent='';}return true;})()", ignored ->
                handler.postDelayed(this::insertPendingPost, 450));
        } else {
            inserting = false;
            getSharedPreferences("wazkr_auto", MODE_PRIVATE).edit()
                .putBoolean("armed", false).putBoolean("prepared_post_ready", false).apply();
            status.setText("فشل التحقق بعد محاولتين كحد أقصى. لم يتم تفعيل النشر؛ راجع محرر فيسبوك يدوياً.");
            android.util.Log.e("WazkrFacebook", "DIRECT_INSERT_FAILED attempts=2 result=" + result);
        }
    }

    private void completeDirectInsertion(String postText) {
        String fingerprint = createPostFingerprint(postText);
        boolean serviceEnabled = isFacebookAccessibilityEnabled();
        boolean saved = getSharedPreferences("wazkr_auto", MODE_PRIVATE).edit()
            .putString("expected_post_text", postText)
            .putString("publish_fingerprint", fingerprint)
            .putBoolean("paste_pending", false)
            .putBoolean("paste_attempted", false)
            .putBoolean("paste_action_accepted", false)
            .putBoolean("paste_verified", true)
            .putBoolean("prepared_post_ready", true)
            .putBoolean("armed", serviceEnabled)
            .remove("paste_window_id")
            .remove("paste_window_package")
            .commit();
        pendingPost = "";
        inserting = false;
        if (!saved) {
            getSharedPreferences("wazkr_auto", MODE_PRIVATE).edit().putBoolean("armed", false).apply();
            status.setText("تم إدراج النص والتحقق منه، لكن تعذر حفظ حالة النشر. انشر يدوياً.");
            return;
        }
        insertionAttempts = 0;
        android.util.Log.i("WazkrFacebook", "DIRECT_INSERT_VERIFIED chars=" + postText.length()
            + " newlinePreserved=" + postText.contains("\n") + " accessibilityEnabled=" + serviceEnabled);
        status.setText(serviceEnabled
            ? "تم إدراج النص والتحقق منه مع الحفاظ على الأسطر. خدمة الوصول ستساعد في النقر على «نشر»."
            : "تم إدراج النص والتحقق منه مع الحفاظ على الأسطر. سأجرب ضغطة برمجية واحدة على «نشر»؛ تحقق يدوياً من النتيجة.");
        if (!serviceEnabled) handler.postDelayed(() -> tryDomPublishOnce(0), 700);
    }

    // One DOM click fallback only when the Accessibility service is disabled.
    // Polling only waits for the button; the actual click is sent at most once.
    private void tryDomPublishOnce(int poll) {
        if (browser == null || isFinishing() || domPublishClickSent) return;
        if (isFacebookAccessibilityEnabled()) {
            status.setText("تم تفعيل خدمة الوصول؛ أوقفت محاولة الضغط البرمجية.");
            return;
        }
        if (poll >= 25) {
            status.setText("لم يظهر زر «نشر» القابل للضغط. لم تُرسل أي ضغطة؛ راجع المنشور يدوياً.");
            android.util.Log.w("WazkrFacebook", "DOM_PUBLISH_NOT_FOUND polls=" + poll);
            return;
        }
        String js = "(function(){"
            + "function visible(e){var r=e.getBoundingClientRect(),s=getComputedStyle(e);return r.width>0&&r.height>0&&s.visibility!=='hidden'&&s.display!=='none';}"
            + "function label(e){return ((e.innerText||e.textContent||'')+' '+(e.getAttribute('aria-label')||'')+' '+(e.getAttribute('title')||'')+' '+(e.getAttribute('data-testid')||'')).replace(/\\s+/g,' ').trim().toLowerCase();}"
            + "var all=Array.from(document.querySelectorAll('button,[role=button],input[type=submit]'));"
            + "var candidates=all.filter(function(e){var t=label(e);return visible(e)&&!e.disabled&&(/^(نشر|post|publish)$/.test(t)||/^(نشر|post|publish)\\s/.test(t)||/^(مشاركة الآن|share now)$/.test(t));});"
            + "if(!candidates.length)return 'NOT_FOUND';"
            + "var e=candidates.find(function(x){return x.getAttribute('aria-disabled')!=='true';})||candidates[0];"
            + "if(e.getAttribute('aria-disabled')==='true')return 'NOT_FOUND';"
            + "e.click();return 'CLICK_SENT';"
            + "})()";
        browser.evaluateJavascript(js, value -> {
            String result = value == null ? "" : value.replace("\"", "");
            if ("CLICK_SENT".equals(result)) {
                domPublishClickSent = true;
                getSharedPreferences("wazkr_auto", MODE_PRIVATE).edit().putBoolean("armed", false).apply();
                status.setText("تم الضغط على «نشر». أنتظر تأكيد فيسبوك لإغلاق الصفحة...");
                android.util.Log.i("WazkrFacebook", "DOM_PUBLISH_SINGLE_CLICK_SENT; waiting_for_explicit_confirmation");
                checkDomPublishConfirmation(0);
            } else if (!domPublishClickSent) {
                handler.postDelayed(() -> tryDomPublishOnce(poll + 1), 600);
            }
        });
    }

    // DOM fallback must confirm the actual Facebook success message before closing.
    // This is a short polling check, not a fixed-delay close timer.
    private void checkDomPublishConfirmation(int poll) {
        if (browser == null || isFinishing() || isDestroyed() || !domPublishClickSent) return;
        if (poll >= 60) {
            android.util.Log.w("WazkrFacebook", "DOM_PUBLISH_CONFIRMATION_TIMEOUT polls=" + poll
                    + "; auto-publish stopped and screen-awake flags released.");
            releaseScreenAwakeState();
            status.setText("لم يظهر تأكيد النشر من فيسبوك؛ أوقفت المحاولة وحررت إبقاء الشاشة مضاءة. تحقق يدوياً.");
            return;
        }
        String js = "(function(){"
                + "var t=(document.body&&document.body.innerText||'').replace(/\\s+/g,' ').toLowerCase();"
                + "var ok=['تم نشر منشورك','تمت مشاركة منشورك','تم نشر منشورك بنجاح',"
                + "'تمت مشاركة منشورك بنجاح','your post has been published',"
                + "'your post was published','post published','your post is now published'];"
                + "return ok.some(function(x){return t.indexOf(x)!==-1;})?'CONFIRMED':'WAITING';"
                + "})()";
        browser.evaluateJavascript(js, value -> {
            String result = value == null ? "" : value.replace("\\"", "");
            if ("CONFIRMED".equals(result)) {
                android.util.Log.i("WazkrFacebook", "DOM_PUBLISH_SUCCESS_CONFIRMED; closing activity.");
                releaseScreenAwakeState();
                finish();
            } else {
                handler.postDelayed(() -> checkDomPublishConfirmation(poll + 1), 500);
            }
        });
    }

    private String createPostFingerprint(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder result = new StringBuilder(digest.length * 2);
            for (byte item : digest) result.append(String.format(java.util.Locale.ROOT, "%02x", item & 0xff));
            return result.toString();
        } catch (Exception ignored) {
            return Integer.toHexString(value.hashCode()) + ":" + value.length();
        }
    }

    private boolean isFacebookAccessibilityEnabled() {
        String enabled = Settings.Secure.getString(
                getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        if (enabled == null || enabled.isEmpty()) return false;
        String expected = new android.content.ComponentName(
                this, FacebookAutoPublishService.class).flattenToString();
        for (String item : enabled.split(":")) {
            if (expected.equalsIgnoreCase(item)) return true;
        }
        return false;
    }

    private void navigate(String value) {
        String url = value.trim();
        if (url.isEmpty()) return;
        if (!url.matches("(?i)^https://.*")) url = "https://" + url;
        browser.loadUrl(url);
    }

    @Override protected void onResume() {
        super.onResume();
        android.content.SharedPreferences autoPrefs = getSharedPreferences("wazkr_auto", MODE_PRIVATE);
        if (autoPrefs.getBoolean("prepared_post_ready", false)
                && isFacebookAccessibilityEnabled()) {
            autoPrefs.edit().putBoolean("armed", true).apply();
            if (status != null) status.setText("تم التحقق من إدراج النص مسبقاً. خدمة الوصول تبحث عن زر «نشر» فقط.");
        }
        String scheduleId = getIntent().getStringExtra("wazkr_schedule_id");
        if (scheduleId != null && !scheduleId.isEmpty()) {
            android.app.NotificationManager manager =
                (android.app.NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            if (manager != null) manager.cancel(scheduleId.hashCode());
        }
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
        releaseScreenAwakeState();
        if (postReceiverRegistered) {
            try {
                unregisterReceiver(postReceiver);
            } catch (IllegalArgumentException ignored) {
                android.util.Log.w("WazkrFacebook", "Post receiver was already unregistered.");
            } finally {
                postReceiverRegistered = false;
            }
        }
        if (browser != null) browser.destroy();
        super.onDestroy();
    }
}