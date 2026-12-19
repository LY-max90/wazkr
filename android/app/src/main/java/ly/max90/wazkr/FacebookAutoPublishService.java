package ly.max90.wazkr;

import android.accessibilityservice.AccessibilityService;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.content.SharedPreferences;
import android.widget.Toast;

import java.util.Locale;

public class FacebookAutoPublishService extends AccessibilityService {
    private boolean handled = false;
    private long lastAttempt = 0;

    @Override public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event == null || handled) return;
        if (!getPackageName().equals(String.valueOf(event.getPackageName()))) return;

        SharedPreferences prefs = getSharedPreferences("wazkr_auto", MODE_PRIVATE);
        if (!prefs.getBoolean("armed", false)) return;

        long now = System.currentTimeMillis();
        if (now - lastAttempt < 500) return;
        lastAttempt = now;

        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return;

        AccessibilityNodeInfo target = findPublishButton(root);
        if (target == null) return;

        // Facebook often exposes the visible label on a child, while the clickable
        // surface is one or more levels above it in the accessibility tree.
        AccessibilityNodeInfo clickable = target;
        for (int depth = 0; clickable != null && depth < 6; depth++) {
            if (clickable.isClickable() && clickable.isEnabled()) break;
            clickable = clickable.getParent();
        }

        if (clickable == null || !clickable.isClickable() || !clickable.isEnabled()) return;

        boolean clicked = clickable.performAction(AccessibilityNodeInfo.ACTION_CLICK);
        if (clicked) {
            handled = true;
            prefs.edit().putBoolean("armed", false).apply();
            Toast.makeText(this, "تم الضغط على زر «نشر». تحقق من ظهور المنشور في فيسبوك.", Toast.LENGTH_LONG).show();
        }
    }

    private AccessibilityNodeInfo findPublishButton(AccessibilityNodeInfo node) {
        if (node == null || !node.isVisibleToUser()) return null;

        CharSequence text = node.getText();
        CharSequence desc = node.getContentDescription();
        String label = ((text == null ? "" : text.toString()) + " " +
                (desc == null ? "" : desc.toString())).trim().toLowerCase(Locale.ROOT);
        label = label.replaceAll("\\s+", " ");

        boolean publishLabel =
                label.equals("نشر") || label.equals("نشر الآن") ||
                label.equals("نشر المنشور") || label.equals("مشاركة") ||
                label.equals("post") || label.equals("publish") ||
                label.equals("share") || label.equals("share now") ||
                label.equals("publish now") || label.equals("post now");

        if (publishLabel && node.isEnabled()) return node;

        for (int i = 0; i < node.getChildCount(); i++) {
            AccessibilityNodeInfo found = findPublishButton(node.getChild(i));
            if (found != null) return found;
        }
        return null;
    }

    @Override public void onInterrupt() { }
    @Override protected void onServiceConnected() {
        handled = false;
        lastAttempt = 0;
    }
}