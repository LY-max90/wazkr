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
        if (event == null) return;
        if (!getPackageName().equals(String.valueOf(event.getPackageName()))) return;

        SharedPreferences prefs = getSharedPreferences("wazkr_auto", MODE_PRIVATE);
        if (!prefs.getBoolean("armed", false)) {
            // Allow the next scheduled/manual post after a previous successful click.
            handled = false;
            return;
        }
        if (handled) return;

        long now = System.currentTimeMillis();
        if (now - lastAttempt < 300) return;
        lastAttempt = now;

        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return;

        AccessibilityNodeInfo target = findClickablePublishButton(root);
        if (target == null) return;

        boolean clicked = target.performAction(AccessibilityNodeInfo.ACTION_CLICK);
        if (clicked) {
            handled = true;
            prefs.edit().putBoolean("armed", false).apply();
            Toast.makeText(this, "تم إرسال أمر الضغط على زر «نشر». تحقق من ظهور المنشور في فيسبوك.", Toast.LENGTH_LONG).show();
        }
    }

    private AccessibilityNodeInfo findClickablePublishButton(AccessibilityNodeInfo node) {
        if (node == null || !node.isVisibleToUser()) return null;

        CharSequence textValue = node.getText();
        CharSequence descValue = node.getContentDescription();
        String text = normalize(textValue);
        String desc = normalize(descValue);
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

        // Do not stop at the first matching text node: another matching node
        // may have a clickable parent that represents the actual Publish button.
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
        handled = false;
        lastAttempt = 0;
    }
}
