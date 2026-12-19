package ly.max90.wazkr;

import android.accessibilityservice.AccessibilityService;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

import java.util.Locale;

public class FacebookAutoPublishService extends AccessibilityService {
    private boolean handled = false;
    private long lastAttempt = 0;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable scanLoop = new Runnable() {
        @Override public void run() {
            scanAndClick();
            handler.postDelayed(this, 500);
        }
    };

    @Override public void onAccessibilityEvent(AccessibilityEvent event) {
        scanAndClick();
    }

    private void scanAndClick() {
        SharedPreferences prefs = getSharedPreferences("wazkr_auto", MODE_PRIVATE);
        if (!prefs.getBoolean("armed", false)) {
            handled = false;
            return;
        }
        if (handled) return;
        long now = System.currentTimeMillis();
        if (now - lastAttempt < 500) return;
        lastAttempt = now;

        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return;

        AccessibilityNodeInfo target = findClickablePublishButton(root);
        if (target == null) return;

        boolean clicked = target.performAction(AccessibilityNodeInfo.ACTION_CLICK);
        if (clicked) {
            handled = true;
            prefs.edit().putBoolean("armed", false).apply();
            Toast.makeText(this, "نفّذ النظام ضغطة على زر «نشر». تحقّق من ظهور المنشور في صفحتك.", Toast.LENGTH_LONG).show();
        }
    }

    private AccessibilityNodeInfo findClickablePublishButton(AccessibilityNodeInfo node) {
        if (node == null || !node.isVisibleToUser()) return null;

        String text = normalize(node.getText());
        String desc = normalize(node.getContentDescription());
        String viewId = node.getViewIdResourceName();
        String id = viewId == null ? "" : viewId.toLowerCase(Locale.ROOT);

        boolean publishLabel = isPublishLabel(text) || isPublishLabel(desc)
                || id.contains("publish") || id.contains("post_button");

        if (publishLabel && node.isEnabled()) {
            AccessibilityNodeInfo clickable = node;
            for (int depth = 0; clickable != null && depth < 10; depth++) {
                if (clickable.isClickable() && clickable.isEnabled()) return clickable;
                clickable = clickable.getParent();
            }
        }

        for (int i = 0; i < node.getChildCount(); i++) {
            AccessibilityNodeInfo found = findClickablePublishButton(node.getChild(i));
            if (found != null) return found;
        }
        return null;
    }

    private String normalize(CharSequence value) {
        if (value == null) return "";
        return value.toString().trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
    }

    private boolean isPublishLabel(String label) {
        if (label.isEmpty() || label.length() > 40) return false;
        return label.equals("نشر") || label.startsWith("نشر ")
                || label.equals("مشاركة") || label.equals("مشاركة الآن")
                || label.equals("post") || label.equals("publish")
                || label.equals("share") || label.equals("share now")
                || label.equals("publish now") || label.equals("post now");
    }

    @Override public void onInterrupt() { }

    @Override protected void onServiceConnected() {
        super.onServiceConnected();
        handled = false;
        lastAttempt = 0;
        handler.removeCallbacks(scanLoop);
        handler.post(scanLoop);
    }

    @Override public void onDestroy() {
        handler.removeCallbacks(scanLoop);
        super.onDestroy();
    }
}