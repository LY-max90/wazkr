package ly.max90.wazkr;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Path;
import android.graphics.Rect;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityWindowInfo;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class FacebookAutoPublishService extends AccessibilityService {
    private boolean handled = false;
    private boolean gesturePending = false;
    private boolean awaitingClickCheck = false;
    private boolean gestureFallbackUsed = false;
    private boolean publishCloseScheduled = false;
    private final Runnable publishCloseRunnable = new Runnable() {
        @Override public void run() {
            if (publishCloseScheduled) {
                Log.i("WazkrFacebook", "PUBLISH_CLOSE_TIMER elapsedMs=25000; closing Facebook page.");
                finishAttempt(false, true);
            }
        }
    };
    private boolean pasteVerificationPending = false;
    private long clickSentAt = 0;
    private long lastAttempt = 0;
    private long armedAt = 0;
    private int attempts = 0;
    private int activeWindowId = -1;
    private String activeWindowPackage = "";

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable scanLoop = new Runnable() {
        @Override public void run() {
            scanAndClick();
            handler.postDelayed(this, 800);
        }
    };

    private static final class WindowRoot {
        final AccessibilityNodeInfo root;
        final int windowId;
        final String packageName;

        WindowRoot(AccessibilityNodeInfo root) {
            this.root = root;
            this.windowId = root.getWindowId();
            CharSequence pkg = root.getPackageName();
            this.packageName = pkg == null ? "" : pkg.toString();
        }
    }

    private static final class NodeMatch {
        final AccessibilityNodeInfo node;
        final int windowId;
        final String packageName;

        NodeMatch(AccessibilityNodeInfo node, int windowId, String packageName) {
            this.node = node;
            this.windowId = windowId;
            this.packageName = packageName;
        }
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent event) {
        scanAndClick();
    }

    private void scanAndClick() {
        SharedPreferences prefs = getSharedPreferences("wazkr_auto", MODE_PRIVATE);
        if (!prefs.getBoolean("armed", false) || !prefs.getBoolean("prepared_post_ready", false)) {
            handled = false;
            publishCloseScheduled = false;
            handler.removeCallbacks(publishCloseRunnable);
            gesturePending = false;
            awaitingClickCheck = false;
            gestureFallbackUsed = false;
            pasteVerificationPending = false;
            armedAt = 0;
            clickSentAt = 0;
            lastAttempt = 0;
            attempts = 0;
            activeWindowId = -1;
            activeWindowPackage = "";
            return;
        }
        if (handled || gesturePending) return;
        long now = System.currentTimeMillis();
        if (awaitingClickCheck) {
            if (hasExplicitPublishSuccessAcrossWindows()) {
                Log.i("WazkrFacebook", "PUBLISH_SUCCESS_SIGNAL detected; keeping page open until 25-second timer.");
                return;
            }
            if (publishCloseScheduled) return;
            if (now - clickSentAt < 800) return;

            // Retry only while the same composer is still present and its final
            // publish control is still visible/enabled. Never retry after a
            // transition away from the composer, to avoid duplicate posts.
            AccessibilityNodeInfo retryRoot = findRootForWindow(activeWindowId);
            int[] retryInspected = new int[]{0};
            StringBuilder retryCandidates = new StringBuilder();
            AccessibilityNodeInfo retryTarget = retryRoot == null ? null
                    : findPublishNode(retryRoot, retryInspected, retryCandidates);
            if (retryTarget != null && retryTarget.isVisibleToUser()
                    && retryTarget.isEnabled() && attempts < 5
                    && now - armedAt < 12000) {
                awaitingClickCheck = false;
                gesturePending = false;
                lastAttempt = now - 800;
                Log.w("WazkrFacebook", "PUBLISH_RETRY sameComposer=true attempt=" + attempts
                        + " windowId=" + activeWindowId + " every=800ms");
            } else {
                finishAttempt(false);
                return;
            }
        }
        if (armedAt == 0) armedAt = now;
        if (now - armedAt < 1200 || now - lastAttempt < 800) return;
        lastAttempt = now;
        attempts++;

        List<WindowRoot> roots = collectWindowRoots();
        AccessibilityNodeInfo root = null;
        int windowId = -1;
        String pkg = "";

        // Once text insertion has been verified, keep publishing in that same
        // Facebook window instead of accidentally selecting another window.
        if (activeWindowId >= 0) {
            AccessibilityNodeInfo preferredRoot = findRootForWindow(activeWindowId);
            if (preferredRoot != null
                    && getPackageName().equals(packageName(preferredRoot))) {
                root = preferredRoot;
                windowId = activeWindowId;
                pkg = packageName(preferredRoot);
            }
        }
        if (root == null) {
            for (WindowRoot item : roots) {
                if (getPackageName().equals(item.packageName)) {
                    root = item.root;
                    windowId = item.windowId;
                    pkg = item.packageName;
                    if (root != null) break;
                }
            }
        }
        if (root == null) {
            Log.i("WazkrFacebook", "PUBLISH_WAIT appWebViewRoot=false attempt=" + attempts);
            if (attempts >= 15 || now - armedAt >= 12000) finishAttempt(false);
            return;
        }

        int[] inspected = new int[]{0};
        StringBuilder candidates = new StringBuilder();
        AccessibilityNodeInfo target = findPublishNode(root, inspected, candidates);
        Log.i("WazkrFacebook", "PUBLISH_SCAN package=" + pkg + " windowId=" + windowId
                + " nodes=" + inspected[0] + " candidates=[" + candidates
                + "] target=" + describeNode(target));
        if (target == null || !target.isVisibleToUser() || !target.isEnabled()) {
            if (attempts >= 15 || now - armedAt >= 12000) finishAttempt(false);
            return;
        }
        Rect bounds = new Rect();
        target.getBoundsInScreen(bounds);
        if (bounds.isEmpty() || bounds.width() < 12 || bounds.height() < 12) {
            if (attempts >= 15 || now - armedAt >= 12000) finishAttempt(false);
            return;
        }
        boolean clickResult = target.performAction(AccessibilityNodeInfo.ACTION_CLICK);
        Log.i("WazkrFacebook", "PUBLISH_CLICK package=" + pkg + " actionClick=" + clickResult
                + " clickable=" + target.isClickable() + " enabled=" + target.isEnabled()
                + " visible=" + target.isVisibleToUser() + " bounds=" + bounds.toShortString());
        if (clickResult) {
            activeWindowId = windowId;
            activeWindowPackage = pkg;
            awaitingClickCheck = true;
            clickSentAt = System.currentTimeMillis();
            scheduleFacebookCloseAfterPublish();
            return;
        }
        if (!gestureFallbackUsed) {
            gestureFallbackUsed = true;
            tapNodeByGesture(target);
        } else {
            finishAttempt(false);
        }
    }

    private void attemptAccessibilityPaste(SharedPreferences prefs) {
        List<WindowRoot> roots = collectWindowRoots();
        StringBuilder windows = new StringBuilder();
        NodeMatch match = null;
        boolean editableSeen = false;
        boolean pasteSupportedSeen = false;

        for (WindowRoot item : roots) {
            if (windows.length() > 0) windows.append(" | ");
            windows.append("id=").append(item.windowId).append(",package=").append(item.packageName);
            StringBuilder editableDiagnostics = new StringBuilder();
            appendEditableDiagnostics(item.root, item.windowId, item.packageName,
                    false, editableDiagnostics);
            Log.i("WazkrFacebook", "PASTE_WINDOW id=" + item.windowId
                    + " package=" + item.packageName + " editableNodes=["
                    + editableDiagnostics + "]");
            NodeMatch candidate = findEditableNode(item.root, item.windowId, item.packageName);
            if (candidate != null) {
                editableSeen = true;
                if (supportsAction(candidate.node, AccessibilityNodeInfo.ACTION_PASTE)) {
                    pasteSupportedSeen = true;
                    match = candidate;
                    if (candidate.node.isFocused()) break;
                }
            }
        }

        Log.i("WazkrFacebook", "PASTE_DISCOVERY roots=[" + windows + "] editableFound="
                + editableSeen + " pasteActionSupported=" + pasteSupportedSeen
                + " selected=" + (match == null ? "none" : "windowId=" + match.windowId
                + ",package=" + match.packageName + ",focused=" + match.node.isFocused()));

        if (match == null) {
            stopPaste("No accessible editable WebView node supporting ACTION_PASTE was exposed.");
            return;
        }

        if (!match.node.isFocused()) {
            boolean focusResult = match.node.performAction(AccessibilityNodeInfo.ACTION_FOCUS);
            match.node.refresh();
            Log.i("WazkrFacebook", "PASTE_FOCUS result=" + focusResult
                    + " focusedAfter=" + match.node.isFocused());
            if (!focusResult && !match.node.isFocused()) {
                stopPaste("Editable node was found, but could not be focused.");
                return;
            }
        }

        String expected = prefs.getString("expected_post_text", "");
        if (expected.isEmpty()) {
            stopPaste("Expected post text is missing; refusing to paste.");
            return;
        }

        // Persist the one-shot lock BEFORE invoking ACTION_PASTE.
        boolean locked = prefs.edit()
                .putBoolean("paste_attempted", true)
                .putInt("paste_window_id", match.windowId)
                .putString("paste_window_package", match.packageName)
                .commit();
        if (!locked) {
            stopPaste("Could not persist the one-shot paste lock.");
            return;
        }

        String beforePasteText = nodeTextForLog(match.node);
        Log.i("WazkrFacebook", "PASTE_BEFORE windowId=" + match.windowId
                + " package=" + match.packageName + " nodeText=" + beforePasteText);
        boolean pasteResult = match.node.performAction(AccessibilityNodeInfo.ACTION_PASTE);
        match.node.refresh();
        String afterPasteText = nodeTextForLog(match.node);
        Log.i("WazkrFacebook", "PASTE_ACTION editableFound=true focused="
                + match.node.isFocused() + " actionSupported=true actionPasteResult=" + pasteResult
                + " windowId=" + match.windowId + " package=" + match.packageName
                + " nodeTextAfterAction=" + afterPasteText);
        if (!pasteResult) {
            stopPaste("ACTION_PASTE returned false; no retry will be attempted.");
            return;
        }

        prefs.edit().putBoolean("paste_action_accepted", true).apply();
        activeWindowId = match.windowId;
        activeWindowPackage = match.packageName;
        pasteVerificationPending = true;
        final int pasteWindowId = match.windowId;
        final String pasteWindowPackage = match.packageName;
        handler.postDelayed(() -> verifyAccessibilityPaste(pasteWindowId, pasteWindowPackage), 650);
    }

    private void verifyAccessibilityPaste(int windowId, String windowPackage) {
        pasteVerificationPending = false;
        SharedPreferences prefs = getSharedPreferences("wazkr_auto", MODE_PRIVATE);
        if (!prefs.getBoolean("armed", false) || !prefs.getBoolean("paste_attempted", false)) return;

        AccessibilityNodeInfo root = findRootForWindow(windowId);
        if (root == null) {
            stopPaste("The editor window disappeared before post-paste verification.");
            return;
        }

        NodeMatch editor = findEditableNode(root, windowId, packageName(root));
        String expected = prefs.getString("expected_post_text", "");
        String actual = editor == null || editor.node.getText() == null
                ? "" : editor.node.getText().toString();
        boolean matches = !expected.isEmpty()
                && normalizeLineEndings(actual).equals(normalizeLineEndings(expected));

        Log.i("WazkrFacebook", "PASTE_VERIFY package=" + windowPackage
                + " windowId=" + windowId + " editableFound=" + (editor != null)
                + " expectedChars=" + expected.length() + " actualChars=" + actual.length()
                + " exactTextMatch=" + matches + " newlinePreserved="
                + (matches && normalizeLineEndings(actual).contains("\n"))
                + " nodeTextAfterDelay=" + escapeLogText(actual));

        if (!matches) {
            stopPaste("ACTION_PASTE was accepted but the complete text/newlines were not verified.");
            return;
        }

        activeWindowId = windowId;
        activeWindowPackage = windowPackage;
        prefs.edit()
                .putBoolean("paste_verified", true)
                .putBoolean("paste_pending", false)
                .putBoolean("prepared_post_ready", true)
                .putBoolean("armed", true)
                .apply();
        armedAt = 0;
        lastAttempt = 0;
        attempts = 0;
        Log.i("WazkrFacebook", "PASTE_VERIFIED; publish search is now allowed in the same window.");
        handler.post(scanLoop);
    }

    private String normalizeLineEndings(String value) {
        if (value == null) return "";
        return value.replace("\r\n", "\n").replace("\r", "\n").replace('\u00A0', ' ');
    }

    private List<WindowRoot> collectWindowRoots() {
        List<WindowRoot> roots = new ArrayList<>();
        AccessibilityNodeInfo active = getRootInActiveWindow();
        if (active != null) addRootIfNew(roots, active);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            List<AccessibilityWindowInfo> windows = getWindows();
            if (windows != null) {
                for (AccessibilityWindowInfo window : windows) {
                    if (window == null) continue;
                    AccessibilityNodeInfo root = window.getRoot();
                    if (root != null) addRootIfNew(roots, root);
                }
            }
        }
        return roots;
    }

    private void addRootIfNew(List<WindowRoot> roots, AccessibilityNodeInfo root) {
        int id = root.getWindowId();
        for (WindowRoot item : roots) if (item.windowId == id) return;
        roots.add(new WindowRoot(root));
    }

    private NodeMatch findEditableNode(AccessibilityNodeInfo node, int windowId, String pkg) {
        if (node == null) return null;
        NodeMatch fallback = null;
        if (node.isEditable() && node.isVisibleToUser() && node.isEnabled()) {
            NodeMatch current = new NodeMatch(node, windowId, pkg);
            if (supportsAction(node, AccessibilityNodeInfo.ACTION_PASTE)) {
                if (node.isFocused()) return current;
                fallback = current;
            } else {
                fallback = current;
            }
        }
        for (int i = 0; i < node.getChildCount(); i++) {
            NodeMatch found = findEditableNode(node.getChild(i), windowId, pkg);
            if (found != null) {
                if (supportsAction(found.node, AccessibilityNodeInfo.ACTION_PASTE)) {
                    if (found.node.isFocused()) return found;
                    if (fallback == null || !supportsAction(fallback.node, AccessibilityNodeInfo.ACTION_PASTE)) {
                        fallback = found;
                    }
                } else if (fallback == null) {
                    fallback = found;
                }
            }
        }
        return fallback;
    }

    private void appendEditableDiagnostics(AccessibilityNodeInfo node, int windowId,
                                           String pkg, boolean insideWebView,
                                           StringBuilder output) {
        if (node == null) return;
        CharSequence classNameValue = node.getClassName();
        String className = classNameValue == null ? "" : classNameValue.toString();
        boolean inWebView = insideWebView || className.toLowerCase(Locale.ROOT).contains("webview");
        if (node.isEditable()) {
            if (output.length() > 0) output.append(" || ");
            output.append("windowId=").append(windowId)
                    .append(",package=").append(pkg)
                    .append(",class=").append(className)
                    .append(",insideWebView=").append(inWebView)
                    .append(",actionPasteSupported=")
                    .append(supportsAction(node, AccessibilityNodeInfo.ACTION_PASTE))
                    .append(",focused=").append(node.isFocused())
                    .append(",text=").append(nodeTextForLog(node));
        }
        for (int i = 0; i < node.getChildCount(); i++) {
            appendEditableDiagnostics(node.getChild(i), windowId, pkg, inWebView, output);
        }
    }

    private String nodeTextForLog(AccessibilityNodeInfo node) {
        if (node == null || node.getText() == null) return "<empty>";
        return escapeLogText(node.getText().toString());
    }

    private String escapeLogText(String value) {
        if (value == null || value.isEmpty()) return "<empty>";
        return value.replace("\\", "\\\\")
                .replace("\r", "\\r")
                .replace("\n", "\\n")
                .replace("\t", "\\t");
    }

    private boolean supportsAction(AccessibilityNodeInfo node, int actionId) {
        if (node == null) return false;
        List<AccessibilityNodeInfo.AccessibilityAction> actions = node.getActionList();
        if (actions == null) return false;
        for (AccessibilityNodeInfo.AccessibilityAction action : actions) {
            if (action != null && action.getId() == actionId) return true;
        }
        return false;
    }

    private AccessibilityNodeInfo findRootForWindow(int windowId) {
        if (windowId < 0) return null;
        AccessibilityNodeInfo active = getRootInActiveWindow();
        if (active != null && active.getWindowId() == windowId) return active;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            List<AccessibilityWindowInfo> windows = getWindows();
            if (windows != null) {
                for (AccessibilityWindowInfo window : windows) {
                    if (window == null || window.getId() != windowId) continue;
                    return window.getRoot();
                }
            }
        }
        return null;
    }

    private AccessibilityNodeInfo findPublishNode(AccessibilityNodeInfo node,
                                                   int[] inspected, StringBuilder candidates) {
        if (node == null) return null;
        inspected[0]++;
        String text = normalize(node.getText());
        String description = normalize(node.getContentDescription());
        String resourceId = node.getViewIdResourceName();
        String id = resourceId == null ? "" : resourceId.toLowerCase(Locale.ROOT);

        if (isExcludedLabel(text) || isExcludedLabel(description)) return null;
        boolean publishLabel = isPublishLabel(text) || isPublishLabel(description)
                || id.contains("publish_button") || id.contains("post_button") || id.contains("btn_post");
        if (candidates.length() < 1200 && (publishLabel || text.contains("نشر")
                || description.contains("نشر") || text.contains("post")
                || description.contains("post") || text.contains("publish")
                || description.contains("publish"))) {
            if (candidates.length() > 0) candidates.append(" | ");
            candidates.append("text=").append(text).append(",desc=").append(description)
                    .append(",id=").append(id).append(",click=").append(node.isClickable())
                    .append(",enabled=").append(node.isEnabled())
                    .append(",visible=").append(node.isVisibleToUser());
        }

        if (publishLabel && node.isVisibleToUser() && node.isEnabled()) {
            AccessibilityNodeInfo clickable = node;
            for (int depth = 0; clickable != null && depth < 12; depth++) {
                if (clickable.isClickable() && clickable.isEnabled()
                        && clickable.isVisibleToUser()) return clickable;
                clickable = clickable.getParent();
            }
            Rect bounds = new Rect();
            node.getBoundsInScreen(bounds);
            if (!bounds.isEmpty() && bounds.width() > 20 && bounds.height() > 20) return node;
        }

        for (int i = 0; i < node.getChildCount(); i++) {
            AccessibilityNodeInfo found = findPublishNode(node.getChild(i), inspected, candidates);
            if (found != null) return found;
        }
        return null;
    }

    private String packageName(AccessibilityNodeInfo node) {
        if (node == null || node.getPackageName() == null) return "";
        return node.getPackageName().toString();
    }

    private String describeNode(AccessibilityNodeInfo node) {
        if (node == null) return "none";
        String label = normalize(node.getText());
        if (label.isEmpty()) label = normalize(node.getContentDescription());
        String id = node.getViewIdResourceName();
        return "label=" + label + ",id=" + (id == null ? "" : id)
                + ",clickable=" + node.isClickable() + ",enabled=" + node.isEnabled()
                + ",visible=" + node.isVisibleToUser();
    }

    private void scheduleFacebookCloseAfterPublish() {
        if (publishCloseScheduled) return;
        publishCloseScheduled = true;
        handler.removeCallbacks(publishCloseRunnable);
        handler.postDelayed(publishCloseRunnable, 25000);
        Log.i("WazkrFacebook", "PUBLISH_CLOSE_TIMER scheduled delayMs=25000");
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
        boolean accepted = dispatchGesture(builder.build(), new GestureResultCallback() {
            @Override public void onCompleted(GestureDescription gesture) {
                gesturePending = false;
                awaitingClickCheck = true;
                clickSentAt = System.currentTimeMillis();
                scheduleFacebookCloseAfterPublish();
            }
            @Override public void onCancelled(GestureDescription gesture) {
                gesturePending = false;
                finishAttempt(false);
            }
        }, handler);
        Log.i("WazkrFacebook", "PUBLISH_GESTURE accepted=" + accepted
                + " bounds=" + bounds.toShortString());
        if (!accepted) gesturePending = false;
        return accepted;
    }

    private boolean hasExplicitPublishSuccessAcrossWindows() {
        for (WindowRoot item : collectWindowRoots()) {
            if (containsExplicitSuccess(item.root)) return true;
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

    private void stopPaste(String reason) {
        handled = true;
        pasteVerificationPending = false;
        getSharedPreferences("wazkr_auto", MODE_PRIVATE).edit()
                .putBoolean("armed", false)
                .putBoolean("paste_pending", false)
                .putBoolean("paste_verified", false)
                .putBoolean("prepared_post_ready", false)
                .remove("expected_post_text")
                .apply();
        Log.e("WazkrFacebook", "PASTE_STOP reason=" + reason + "; no retry and no publish click.");
        Toast.makeText(this, "توقف النشر لحماية المنشور: تعذر التحقق من إدراج النص. راجع سجل WazkrFacebook.", Toast.LENGTH_LONG).show();
    }

    private void finishAttempt(boolean confirmed) {
        finishAttempt(confirmed, confirmed);
    }

    private void finishAttempt(boolean confirmed, boolean closePage) {
        handler.removeCallbacks(publishCloseRunnable);
        publishCloseScheduled = false;
        handled = true;
        awaitingClickCheck = false;
        gesturePending = false;
        armedAt = 0;
        clickSentAt = 0;
        attempts = 0;
        SharedPreferences.Editor editor = getSharedPreferences("wazkr_auto", MODE_PRIVATE).edit()
                .putBoolean("armed", false)
                .putBoolean("prepared_post_ready", false)
                .putBoolean("paste_pending", false)
                .putBoolean("paste_verified", false)
                .remove("expected_post_text");
        editor.apply();

        String message = confirmed
                ? "ظهرت رسالة تأكيد صريحة من فيسبوك تفيد بنشر المنشور."
                : closePage
                    ? "انتهت مهلة 25 ثانية بعد الضغط على نشر. تم إغلاق صفحة فيسبوك؛ تحقق من ظهور المنشور."
                    : "لم تظهر رسالة تأكيد صريحة من فيسبوك بعد محاولات الضغط. نتيجة النشر غير مؤكدة؛ تحقق من الصفحة قبل إعادة المحاولة.";
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
        Log.i("WazkrFacebook", "PUBLISH_FINISH confirmed=" + confirmed + " closePage=" + closePage);
        if (closePage) {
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
        pasteVerificationPending = false;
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
