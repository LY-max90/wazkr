package ly.max90.wazkr;

import android.accessibilityservice.AccessibilityService;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.content.SharedPreferences;
import android.widget.Toast;

import java.util.List;
import java.util.Locale;

public class FacebookAutoPublishService extends AccessibilityService {
    private boolean handled = false;

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event == null || handled) return;
        if (!getPackageName().equals(String.valueOf(event.getPackageName()))) return;

        SharedPreferences prefs = getSharedPreferences("wazkr_auto", MODE_PRIVATE);
        if (!prefs.getBoolean("armed", false)) return;

        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return;

        AccessibilityNodeInfo target = findPublishButton(root);
        if (target == null) return;

        handled = true;
        boolean clicked = target.performAction(AccessibilityNodeInfo.ACTION_CLICK);
        if (!clicked && target.getParent() != null) {
            clicked = target.getParent().performAction(AccessibilityNodeInfo.ACTION_CLICK);
        }

        if (clicked) {
            prefs.edit().putBoolean("armed", false).apply();
            Toast.makeText(this, "أُرسل أمر النشر إلى فيسبوك. تحقق من ظهور المنشور.", Toast.LENGTH_LONG).show();
        } else {
            handled = false;
        }
    }

    private AccessibilityNodeInfo findPublishButton(AccessibilityNodeInfo node) {
        if (node == null) return null;
        CharSequence text = node.getText();
        CharSequence desc = node.getContentDescription();
        String label = ((text == null ? "" : text.toString()) + " " +
                (desc == null ? "" : desc.toString())).trim().toLowerCase(Locale.ROOT);

        boolean publishLabel = label.equals("نشر") || label.equals("post") ||
                label.equals("publish") || label.equals("share now") ||
                label.equals("نشر الآن") || label.equals("publish now");
        if (publishLabel && (node.isClickable() || node.getParent() != null)) return node;

        for (int i = 0; i < node.getChildCount(); i++) {
            AccessibilityNodeInfo found = findPublishButton(node.getChild(i));
            if (found != null) return found;
        }
        return null;
    }

    @Override public void onInterrupt() { }

    @Override protected void onServiceConnected() {
        handled = false;
    }
}
