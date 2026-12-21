package ly.max90.wazkr;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.content.SharedPreferences;
import android.content.Intent;
import android.graphics.Path;
import android.graphics.Rect;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityWindowInfo;
import android.widget.Toast;

import java.util.List;
import java.util.Locale;

public class FacebookAutoPublishService extends AccessibilityService {
    private boolean handled = false;
    private boolean gesturePending = false;
    private boolean awaitingClickCheck = false;
    private boolean gestureFallbackUsed = false;
    private long clickSentAt = 0;
    private long lastAttempt = 0;
    private long armedAt = 0;
    private int attempts = 0;
    private String stableCandidate = "";
    private int stableCandidateCount = 0;
    private boolean sessionChecked = false;
    private String sessionFingerprint = "";
    private final Handler handler = new Handler(Looper.getMainLooper());

    private final Runnable scanLoop = new Runnable() {
        @Override public void run() {
            scanAndClick();
            handler.postDelayed(this, 600);
        }
    };

    @Override public void onAccessibilityEvent(AccessibilityEvent event) {
        scanAndClick();
    }

    private void scanAndClick() {
        SharedPreferences prefs = getSharedPreferences("wazkr_auto", MODE_PRIVATE);
        if (!prefs.getBoolean("armed", false)) {
            handled = false;
            gesturePending = false;
            awaitingClickCheck = false;
            gestureFallbackUsed = false;
            armedAt = 0;
            clickSentAt = 0;
            lastAttempt = 0;
            attempts = 0;
            stableCandidate = "";
            stableCandidateCount = 0;
            sessionChecked = false;
            sessionFingerprint = "";
            return;
        }
        if (handled || gesturePending) return;

        long now = System.currentTimeMillis();
        if (!sessionChecked) {
            sessionChecked = true;
            sessionFingerprint = prefs.getString("publish_fingerprint", "");
            String previousFingerprint = prefs.getString("last_publish_attempt_fingerprint", "");
            long previousAttemptAt = prefs.getLong("last_publish_attempt_at", 0);
            if (!sessionFingerprint.isEmpty()
                    && sessionFingerprint.equals(previousFingerprint)
                    && now - previousAttemptAt < 180000) {
                handled = true;
                prefs.edit().putBoolean("armed", false).apply();
                Toast.makeText(this,
                        "تم منع محاولة مكررة لنفس المنشور خلال فترة الحماية. تحقق من فيسبوك قبل إعادة المحاولة.",
                        Toast.LENGTH_LONG).show();
                return;
            }
        }
        if (awaitingClickCheck) {
            if (hasPublishSuccessConfirmationAcrossWindows()) {
                finishAttempt(true);
                return;
            }
            // لا نكرر النقر بعد إرسال الأمر؛ ننتظر تأكيداً صريحاً أو ننهي بنتيجة غير مؤكدة.
            if (now - clickSentAt >= 12000) finishAttempt(false);
            return;
        }

        if (armedAt == 0) armedAt = now;
        if (now - armedAt >= 10000) {
            finishAttempt(false);
            return;
        }
        if (now - lastAttempt < 800) return;

        lastAttempt = now;
        attempts++;
        AccessibilityNodeInfo target = findPublishButtonAcrossWindows();
        if (target == null || !target.isVisibleToUser() || !target.isEnabled()) {
            stableCandidate = "";
            stableCandidateCount = 0;
            if (attempts >= 12) finishAttempt(false);
            return;
        }

        Rect bounds = new Rect();
        target.getBoundsInScreen(bounds);
        if (!isOnScreen(bounds)) {
            stableCandidate = "";
            stableCandidateCount = 0;
            if (attempts >= 12) finishAttempt(false);
            return;
        }

        String signature = buildCandidateSignature(target, bounds);
        if (signature.equals(stableCandidate)) {
            stableCandidateCount++;
        } else {
            stableCandidate = signature;
            stableCandidateCount = 1;
        }

        // لا نضغط حتى يبقى نفس الزر ظاهراً وثابتاً في فحصين متتاليين.
        if (stableCandidateCount < 2) return;

        rememberPublishAttempt(prefs);
        boolean clickAccepted = target.performAction(AccessibilityNodeInfo.ACTION_CLICK);
        if (clickAccepted) {
            beginPublishVerification();
            return;
        }

        // الإيماءة احتياطية فقط بعد فشل ACTION_CLICK، وعلى هدف ظاهر داخل الشاشة.
        if (!gestureFallbackUsed) {
            gestureFallbackUsed = true;
            if (!tapNodeByGesture(target)) finishAttempt(false);
        } else {
            finishAttempt(false);
        }
    }

    private void rememberPublishAttempt(SharedPreferences prefs) {
        if (sessionFingerprint == null || sessionFingerprint.isEmpty()) return;
        prefs.edit()
                .putString("last_publish_attempt_fingerprint", sessionFingerprint)
                .putLong("last_publish_attempt_at", System.currentTimeMillis())
                .apply();
    }

    private String buildCandidateSignature(AccessibilityNodeInfo node, Rect bounds) {
        String label = normalize(node.getText());
        if (label.isEmpty()) label = normalize(node.getContentDescription());
        String id = node.getViewIdResourceName();
        return node.getWindowId() + "|" + bounds.flattenToString() + "|"
                + label + "|" + (id == null ? "" : id);
    }

    private boolean isOnScreen(Rect bounds) {
        if (bounds == null || bounds.isEmpty()) return false;
        int width = getResources().getDisplayMetrics().widthPixels;
        int height = getResources().getDisplayMetrics().heightPixels;
        Rect visible = new Rect(bounds);
        return visible.intersect(0, 0, width, height)
                && visible.width() >= 12 && visible.height() >= 12;
    }

    private void beginPublishVerification() {
        awaitingClickCheck = true;
        clickSentAt = System.currentTimeMillis();
        stableCandidate = "";
        stableCandidateCount = 0;
    }

    private AccessibilityNodeInfo findPublishButtonAcrossWindows() {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root != null) {
            AccessibilityNodeInfo found = findPublishNode(root);
            if (found != null) return found;
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            List<AccessibilityWindowInfo> windows = getWindows();
            if (windows != null) {
                for (AccessibilityWindowInfo window : windows) {
                    if (window == null) continue;
                    AccessibilityNodeInfo windowRoot = window.getRoot();
                    if (windowRoot == null) continue;
                    AccessibilityNodeInfo found = findPublishNode(windowRoot);
                    if (found != null) return found;
                }
            }
        }
        return null;
    }

    private AccessibilityNodeInfo findPublishNode(AccessibilityNodeInfo node) {
        if (node == null) return null;

        String text = normalize(node.getText());
        String description = normalize(node.getContentDescription());
        String resourceId = node.getViewIdResourceName();
        String id = resourceId == null ? "" : resourceId.toLowerCase(Locale.ROOT);

        // استبعد هذا العنصر كهدف فقط، لكن استمر في فحص أطفاله.
        boolean excluded = isExcludedLabel(text) || isExcludedLabel(description);
        boolean publishLabel = !excluded && (isPublishLabel(text) || isPublishLabel(description)
                || id.contains("publish_button") || id.contains("post_button")
                || id.contains("btn_post"));

        if (publishLabel && node.isVisibleToUser()) {
            AccessibilityNodeInfo clickable = node;
            for (int depth = 0; clickable != null && depth < 12; depth++) {
                Rect clickableBounds = new Rect();
                clickable.getBoundsInScreen(clickableBounds);
                String parentLabel = normalize(clickable.getText());
                String parentDescription = normalize(clickable.getContentDescription());
                if (clickable.isVisibleToUser() && clickable.isEnabled()
                        && clickable.isClickable()
                        && !isExcludedLabel(parentLabel)
                        && !isExcludedLabel(parentDescription)
                        && isOnScreen(clickableBounds)) {
                    return clickable;
                }
                clickable = clickable.getParent();
            }

            Rect bounds = new Rect();
            node.getBoundsInScreen(bounds);
            if (node.isEnabled() && isOnScreen(bounds)) return node;
        }

        for (int i = 0; i < node.getChildCount(); i++) {
            AccessibilityNodeInfo found = findPublishNode(node.getChild(i));
            if (found != null) return found;
        }
        return null;
    }

    private boolean tapNodeByGesture(AccessibilityNodeInfo node) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N || node == null) return false;

        Rect bounds = new Rect();
        node.getBoundsInScreen(bounds);
        if (!isOnScreen(bounds)) return false;

        int screenWidth = getResources().getDisplayMetrics().widthPixels;
        int screenHeight = getResources().getDisplayMetrics().heightPixels;
        Rect screen = new Rect(0, 0, screenWidth, screenHeight);
        if (!bounds.intersect(screen)) return false;

        Path path = new Path();
        path.moveTo(bounds.centerX(), bounds.centerY());
        path.lineTo(bounds.centerX() + 1, bounds.centerY() + 1);
        GestureDescription.Builder builder = new GestureDescription.Builder();
        builder.addStroke(new GestureDescription.StrokeDescription(path, 0, 100));

        gesturePending = true;
        boolean accepted = dispatchGesture(builder.build(),
                new GestureResultCallback() {
                    @Override public void onCompleted(GestureDescription gesture) {
                        gesturePending = false;
                        // اكتمال الإيماءة لا يعني نجاح النشر؛ ابدأ فترة تحقق مستقلة.
                        beginPublishVerification();
                    }

                    @Override public void onCancelled(GestureDescription gesture) {
                        gesturePending = false;
                        finishAttempt(false);
                    }
                }, handler);

        if (!accepted) gesturePending = false;
        return accepted;
    }

    private boolean hasPublishSuccessConfirmationAcrossWindows() {
        AccessibilityNodeInfo active = getRootInActiveWindow();
        if (active != null && containsPublishSuccessConfirmation(active)) return true;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            List<AccessibilityWindowInfo> windows = getWindows();
            if (windows != null) {
                for (AccessibilityWindowInfo window : windows) {
                    if (window == null) continue;
                    AccessibilityNodeInfo root = window.getRoot();
                    if (root != null && containsPublishSuccessConfirmation(root)) return true;
                }
            }
        }
        return false;
    }

    private boolean containsPublishSuccessConfirmation(AccessibilityNodeInfo node) {
        if (node == null) return false;
        String text = normalize(node.getText());
        String description = normalize(node.getContentDescription());
        if (isPublishSuccessText(text) || isPublishSuccessText(description)) return true;
        for (int i = 0; i < node.getChildCount(); i++) {
            if (containsPublishSuccessConfirmation(node.getChild(i))) return true;
        }
        return false;
    }

    private boolean isPublishSuccessText(String value) {
        if (value == null || value.isEmpty() || value.length() > 100) return false;
        // عبارات تأكيد قصيرة ومحددة فقط؛ لا نطابق نصوص المنشورات العادية داخل الخلاصة.
        return value.equals("تم نشر منشورك")
                || value.equals("تم نشر المنشور")
                || value.equals("تمت مشاركة منشورك")
                || value.equals("تمت مشاركة المنشور")
                || value.equals("your post has been published")
                || value.equals("your post was published")
                || value.equals("your post has been shared")
                || value.equals("your post was shared")
                || value.equals("post shared");
    }

    private void finishAttempt(boolean confirmed) {
        if (handled) return;
        handled = true;
        awaitingClickCheck = false;
        gesturePending = false;
        armedAt = 0;
        clickSentAt = 0;
        attempts = 0;
        stableCandidate = "";
        stableCandidateCount = 0;
        getSharedPreferences("wazkr_auto", MODE_PRIVATE)
                .edit().putBoolean("armed", false).apply();

        if (confirmed) {
            Toast.makeText(this, "أكدت واجهة فيسبوك اكتمال نشر المنشور.", Toast.LENGTH_LONG).show();
            // اسمح للمتصفح بإغلاق نفسه فقط بعد ظهور تأكيد صريح من فيسبوك.
            sendBroadcast(new Intent(FacebookBrowserActivity.ACTION_FACEBOOK_POST_CLICKED));
        } else {
            Toast.makeText(this,
                    "لم يصل تأكيد صريح من فيسبوك على النشر. أوقفنا المحاولة لتجنب التكرار؛ تحقق من المنشور يدوياً.",
                    Toast.LENGTH_LONG).show();
        }
    }

    private String normalize(CharSequence value) {
        if (value == null) return "";
        return value.toString()
                .replaceAll("[\\u200B-\\u200F\\u202A-\\u202E\\u2066-\\u2069\\uFEFF]", "")
                .replaceAll("[\\u064B-\\u065F\\u0670\\u0640]", "")
                .replace('\u00A0', ' ')
                .trim()
                .toLowerCase(Locale.ROOT)
                .replaceAll("\\s+", " ");
    }

    private boolean isExcludedLabel(String label) {
        return label.equals("التالي") || label.equals("حفظ كمسودة")
                || label.equals("حفظ المسودة") || label.equals("إلغاء")
                || label.equals("الغاء") || label.equals("إغلاق")
                || label.equals("اغلاق") || label.equals("next")
                || label.equals("save draft") || label.equals("draft")
                || label.equals("cancel") || label.equals("close");
    }

    private boolean isPublishLabel(String label) {
        if (label.isEmpty() || label.length() > 24 || isExcludedLabel(label)) return false;
        return label.equals("نشر") || label.equals("نشر الآن")
                || label.equals("مشاركة الآن") || label.equals("post")
                || label.equals("publish") || label.equals("post now")
                || label.equals("publish now") || label.equals("share now");
    }

    @Override public void onInterrupt() { }

    @Override protected void onServiceConnected() {
        super.onServiceConnected();
        handled = false;
        gesturePending = false;
        lastAttempt = 0;
        armedAt = 0;
        attempts = 0;
        awaitingClickCheck = false;
        gestureFallbackUsed = false;
        clickSentAt = 0;
        lastAttempt = 0;
        stableCandidate = "";
        stableCandidateCount = 0;
        verificationStarted = false;
        handler.removeCallbacks(scanLoop);
        handler.post(scanLoop);
    }

    @Override public void onDestroy() {
        handler.removeCallbacks(scanLoop);
        super.onDestroy();
    }
}