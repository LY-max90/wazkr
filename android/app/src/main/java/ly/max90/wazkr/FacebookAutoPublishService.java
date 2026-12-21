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
            if (now - clickSentAt < 2200) return;

            AccessibilityNodeInfo remainingButton = findPublishButtonAcrossWindows();
            if (remainingButton == null) {
                finishAttempt(true);
            } else {
                // لا نكرر النقر: قد يكون فيسبوك قبل الطلب ولم يحدّث الشجرة بعد.
                finishAttempt(false);
            }
            return;
        }

        if (armedAt == 0) armedAt = now;
        if (now - armedAt < 1500 || now - lastAttempt < 800) return;

        lastAttempt = now;
        attempts++;
        AccessibilityNodeInfo target = findPublishButtonAcrossWindows();

        // انتظر تحميل زر النشر وتفعيله، بحد أقصى يقارب 8 ثوانٍ.
        if (target == null || !target.isVisibleToUser()
                || !target.isEnabled() || !target.isClickable()) {
            if (attempts >= 10 || now - armedAt >= 10000) {
                finishAttempt(false);
            }
            return;
        }

        Rect bounds = new Rect();
        target.getBoundsInScreen(bounds);
        if (bounds.isEmpty() || bounds.width() < 12 || bounds.height() < 12) {
            if (attempts >= 10 || now - armedAt >= 10000) finishAttempt(false);
            return;
        }

        // نقرة Accessibility واحدة فقط. إذا رفضها النظام، نستخدم الإيماءة مرة واحدة.
        if (target.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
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

        if (isExcludedLabel(text) || isExcludedLabel(description)) return null;
        boolean publishLabel = isPublishLabel(text) || isPublishLabel(description)
                || id.contains("publish_button") || id.contains("post_button")
                || id.contains("btn_post");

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

    private void finishAttempt(boolean uiChanged) {
        handled = true;
        awaitingClickCheck = false;
        gesturePending = false;
        armedAt = 0;
        clickSentAt = 0;
        attempts = 0;
        getSharedPreferences("wazkr_auto", MODE_PRIVATE)
                .edit().putBoolean("armed", false).apply();
        String message = uiChanged
                ? "تغيّرت واجهة فيسبوك بعد أمر النشر. تحقق من ظهور المنشور؛ لم يصلنا تأكيد نهائي من فيسبوك."
                : "لم يتأكد تنفيذ النشر؛ بقي زر «نشر» ظاهراً أو لم يظهر. أوقفنا المحاولة لتجنب تكرار المنشور. تحقق من فيسبوك.";
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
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