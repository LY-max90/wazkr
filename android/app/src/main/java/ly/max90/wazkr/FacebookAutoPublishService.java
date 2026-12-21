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
import android.util.Log;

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
    private int inspectedNodes = 0;
    private int inspectedWindows = 0;
    private final StringBuilder diagnosticCandidates = new StringBuilder();
    private final Handler handler = new Handler(Looper.getMainLooper());

    private final Runnable scanLoop = new Runnable() {
        @Override public void run() {
            scanAndClick();
            handler.postDelayed(this, 800);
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
            return;
        }
        if (handled || gesturePending) return;

        long now = System.currentTimeMillis();
        if (awaitingClickCheck) {
            if (now - clickSentAt < 3000) return;
            // اختفاء زر النشر ليس دليلاً على النجاح؛ نبحث عن رسالة نجاح صريحة فقط.
            finishAttempt(hasExplicitPublishSuccessAcrossWindows());
            return;
        }

        if (armedAt == 0) armedAt = now;
        if (now - armedAt < 1200 || now - lastAttempt < 800) return;

        lastAttempt = now;
        attempts++;
        inspectedNodes = 0;
        inspectedWindows = 0;
        diagnosticCandidates.setLength(0);
        AccessibilityNodeInfo target = findPublishButtonAcrossWindows();
        Log.i("WazkrFacebook", "DIAG armed=" + prefs.getBoolean("armed", false)
                + " attempt=" + attempts + " windows=" + inspectedWindows
                + " nodes=" + inspectedNodes + " candidates=[" + diagnosticCandidates
                + "] target=" + describeNode(target));

        // انتظر تحميل زر النشر وتفعيله، بحد أقصى يقارب 8 ثوانٍ.
        if (target == null || !target.isVisibleToUser() || !target.isEnabled()) {
            if (attempts >= 15 || now - armedAt >= 12000) {
                finishAttempt(false);
            }
            return;
        }

        Rect bounds = new Rect();
        target.getBoundsInScreen(bounds);
        if (bounds.isEmpty() || bounds.width() < 12 || bounds.height() < 12) {
            if (attempts >= 15 || now - armedAt >= 12000) finishAttempt(false);
            return;
        }

        // نقرة Accessibility واحدة فقط. إذا رفضها النظام، نستخدم الإيماءة مرة واحدة.
        boolean clickResult = target.performAction(AccessibilityNodeInfo.ACTION_CLICK);
        Log.i("WazkrFacebook", "ACTION_CLICK=" + clickResult + " clickable=" + target.isClickable()
                + " bounds=" + bounds.toShortString());
        if (clickResult) {
            awaitingClickCheck = true;
            clickSentAt = System.currentTimeMillis();
            return;
        }

        if (!gestureFallbackUsed) {
            gestureFallbackUsed = true;
            tapNodeByGesture(target);
        } else {
            finishAttempt(false);
        }
    }

    private AccessibilityNodeInfo findPublishButtonAcrossWindows() {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root != null) {
            inspectedWindows++;
            AccessibilityNodeInfo found = findPublishNode(root);
            if (found != null) return found;
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            List<AccessibilityWindowInfo> windows = getWindows();
            if (windows != null) {
                inspectedWindows = Math.max(inspectedWindows, windows.size());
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
        inspectedNodes++;

        String text = normalize(node.getText());
        String description = normalize(node.getContentDescription());
        String resourceId = node.getViewIdResourceName();
        String id = resourceId == null ? "" : resourceId.toLowerCase(Locale.ROOT);

        if (isExcludedLabel(text) || isExcludedLabel(description)) return null;
        boolean publishLabel = isPublishLabel(text) || isPublishLabel(description)
                || id.contains("publish_button") || id.contains("post_button")
                || id.contains("btn_post");
        if (diagnosticCandidates.length() < 1200 && (publishLabel
                || text.contains("نشر") || description.contains("نشر")
                || text.contains("مشاركة") || description.contains("مشاركة")
                || text.contains("post") || description.contains("post")
                || text.contains("publish") || description.contains("publish"))) {
            if (diagnosticCandidates.length() > 0) diagnosticCandidates.append(" | ");
            diagnosticCandidates.append("text=").append(text)
                    .append(",desc=").append(description)
                    .append(",id=").append(id)
                    .append(",click=").append(node.isClickable())
                    .append(",enabled=").append(node.isEnabled());
        }

        if (publishLabel && node.isVisibleToUser()) {
            AccessibilityNodeInfo clickable = node;
            for (int depth = 0; clickable != null && depth < 12; depth++) {
                if (clickable.isClickable()) return clickable;
                clickable = clickable.getParent();
            }
            Rect bounds = new Rect();
            node.getBoundsInScreen(bounds);
            if (!bounds.isEmpty() && bounds.width() > 20 && bounds.height() > 20) return node;
        }

        for (int i = 0; i < node.getChildCount(); i++) {
            AccessibilityNodeInfo found = findPublishNode(node.getChild(i));
            if (found != null) return found;
        }
        return null;
    }

    private String describeNode(AccessibilityNodeInfo node) {
        if (node == null) return "none";
        String label = normalize(node.getText());
        if (label.isEmpty()) label = normalize(node.getContentDescription());
        String id = node.getViewIdResourceName();
        return "label=" + label + ",id=" + (id == null ? "" : id)
                + ",clickable=" + node.isClickable() + ",enabled=" + node.isEnabled();
    }

    private boolean tapNodeByGesture(AccessibilityNodeInfo node) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N || node == null) return false;

        Rect bounds = new Rect();
        node.getBoundsInScreen(bounds);
        if (bounds.isEmpty() || bounds.width() < 12 || bounds.height() < 12) return false;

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
                        // لا نعتبر اكتمال الإيماءة دليلاً على نشر المنشور.
                        awaitingClickCheck = true;
                        clickSentAt = System.currentTimeMillis();
                    }

                    @Override public void onCancelled(GestureDescription gesture) {
                        gesturePending = false;
                    }
                }, handler);

        Log.i("WazkrFacebook", "dispatchGesture accepted=" + accepted + " bounds=" + bounds.toShortString());
        if (!accepted) gesturePending = false;
        return accepted;
    }

    private boolean hasExplicitPublishSuccessAcrossWindows() {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root != null && containsExplicitSuccess(root)) return true;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            List<AccessibilityWindowInfo> windows = getWindows();
            if (windows != null) {
                for (AccessibilityWindowInfo window : windows) {
                    if (window == null) continue;
                    AccessibilityNodeInfo windowRoot = window.getRoot();
                    if (windowRoot != null && containsExplicitSuccess(windowRoot)) return true;
                }
            }
        }
        return false;
    }

    private boolean containsExplicitSuccess(AccessibilityNodeInfo node) {
        if (node == null) return false;
        String text = normalize(node.getText());
        String description = normalize(node.getContentDescription());
        if (isExplicitSuccessText(text) || isExplicitSuccessText(description)) return true;
        for (int i = 0; i < node.getChildCount(); i++) {
            if (containsExplicitSuccess(node.getChild(i))) return true;
        }
        return false;
    }

    private boolean isExplicitSuccessText(String value) {
        if (value == null || value.isEmpty()) return false;
        return value.contains("تم نشر منشورك")
                || value.contains("تمت مشاركة منشورك")
                || value.contains("تم نشر منشورك بنجاح")
                || value.contains("your post has been published")
                || value.contains("your post was published")
                || value.contains("post published");
    }

    private void finishAttempt(boolean confirmed) {
        handled = true;
        awaitingClickCheck = false;
        gesturePending = false;
        armedAt = 0;
        clickSentAt = 0;
        attempts = 0;
        getSharedPreferences("wazkr_auto", MODE_PRIVATE)
                .edit()
                .putBoolean("armed", false)
                .putBoolean("prepared_post_ready", false)
                .apply();
        String message = confirmed
                ? "ظهرت رسالة تأكيد صريحة من فيسبوك تفيد بنشر المنشور."
                : "أُرسلت نقرة واحدة، لكن لم تظهر رسالة تأكيد صريحة من فيسبوك. نتيجة النشر غير مؤكدة؛ تحقق من الصفحة قبل إعادة المحاولة.";
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
        if (confirmed) {
            Intent done = new Intent(FacebookBrowserActivity.ACTION_FACEBOOK_POST_CLICKED);
            done.setPackage(getPackageName());
            sendBroadcast(done);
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
        handler.removeCallbacks(scanLoop);
        handler.post(scanLoop);
    }

    @Override public void onDestroy() {
        handler.removeCallbacks(scanLoop);
        super.onDestroy();
    }
}