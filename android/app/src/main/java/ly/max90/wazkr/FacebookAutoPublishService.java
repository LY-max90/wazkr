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
            armedAt = 0;
            attempts = 0;
            return;
        }
        if (handled || gesturePending) return;

        long now = System.currentTimeMillis();
        if (awaitingClickCheck) {
            if (now - clickSentAt < 2200) return;
            AccessibilityNodeInfo stillVisible = findPublishButtonAcrossWindows();
            if (stillVisible != null && !gestureFallbackUsed) {
                gestureFallbackUsed = true;
                tapNodeByGesture(stillVisible);
                return;
            }
            finishAttempt();
            return;
        }
        if (armedAt == 0) armedAt = now;
        // انتظر حتى يستقر محرر فيسبوك ويظهر زر النشر.
        if (now - armedAt < 1500 || now - lastAttempt < 700) return;

        lastAttempt = now;
        attempts++;

        AccessibilityNodeInfo target = findPublishButtonAcrossWindows();
        if (target == null) return;

        // جرّب إجراء Accessibility أولاً.
        if (target.isClickable() && target.isEnabled()
                && target.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
            // قبول ACTION_CLICK يعني أن النظام أرسل النقرة فقط؛ انتظر ثم افحص استجابة واجهة فيسبوك.
            awaitingClickCheck = true;
            clickSentAt = System.currentTimeMillis();
            return;
        }

        // النقر بالإحداثيات احتياطي فقط، وبعد فشل المحاولة المباشرة.
        if (attempts >= 2) tapNodeByGesture(target);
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

        boolean publishLabel = isPublishLabel(text) || isPublishLabel(description)
                || id.contains("publish") || id.contains("post_button")
                || id.contains("btn_post");

        if (publishLabel && node.isVisibleToUser()) {
            AccessibilityNodeInfo clickable = node;
            for (int depth = 0; clickable != null && depth < 12; depth++) {
                if (clickable.isClickable() && clickable.isEnabled()) return clickable;
                clickable = clickable.getParent();
            }

            // قد يكون النص داخل زر لا يعلن عن قابلية النقر؛ احتفظ بعقدة النص للإيماءة الاحتياطية.
            Rect bounds = new Rect();
            node.getBoundsInScreen(bounds);
            if (!bounds.isEmpty() && bounds.width() > 20 && bounds.height() > 20) {
                return node;
            }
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

        if (!accepted) gesturePending = false;
        return accepted;
    }

    private void finishAttempt() {
        handled = true;
        awaitingClickCheck = false;
        gesturePending = false;
        armedAt = 0;
        clickSentAt = 0;
        attempts = 0;
        getSharedPreferences("wazkr_auto", MODE_PRIVATE)
                .edit().putBoolean("armed", false).apply();
        Toast.makeText(this,
                "أُرسل أمر النقر إلى زر «نشر». لم يتأكد التطبيق بعد من قبول فيسبوك للمنشور؛ تحقق من الشاشة قبل المغادرة.",
                Toast.LENGTH_LONG).show();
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

    private boolean isPublishLabel(String label) {
        if (label.isEmpty() || label.length() > 40) return false;
        return label.equals("نشر") || label.startsWith("نشر ")
                || label.equals("نشر الآن") || label.equals("مشاركة الآن")
                || label.equals("post") || label.equals("publish")
                || label.equals("post now") || label.equals("publish now")
                || label.equals("share now");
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
        handler.removeCallbacks(scanLoop);
        handler.post(scanLoop);
    }

    @Override public void onDestroy() {
        handler.removeCallbacks(scanLoop);
        super.onDestroy();
    }
}