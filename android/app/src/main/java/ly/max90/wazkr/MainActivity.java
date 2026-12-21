package ly.max90.wazkr;

import android.Manifest;
import android.app.Activity;
import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Intent;
import android.content.ClipboardManager;
import android.content.ClipData;
import android.content.Context;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.webkit.CookieManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.WebResourceRequest;
import android.widget.FrameLayout;
import android.widget.Toast;

import org.json.JSONObject;

import java.util.Calendar;
import java.util.Locale;
import java.util.Set;
import java.util.Map;

public class MainActivity extends Activity {
    // Facebook publishing stays isolated; personal reminders use ReminderReceiver.
    private WebView webView;
    private static final String HOME = "https://ly-max90.github.io/wazkr/";
    private static final String SCHEDULE_PREFS = "wazkr_schedules";
    private static final String REMINDER_PREFS = "wazkr_reminders";

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.rgb(18, 61, 50));
        getWindow().setNavigationBarColor(Color.rgb(18, 61, 50));
        CookieManager.getInstance().setAcceptCookie(true);

        webView = new WebView(this);
        webView.setBackgroundColor(Color.rgb(245, 243, 236));
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setMediaPlaybackRequiresUserGesture(false);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        settings.setJavaScriptCanOpenWindowsAutomatically(false);
        webView.setWebChromeClient(new WebChromeClient());
        webView.addJavascriptInterface(new AppBridge(), "AndroidWazkr");
        webView.setWebViewClient(new WebViewClient() {
            private boolean isTrusted(String url) {
                try {
                    android.net.Uri uri = android.net.Uri.parse(url);
                    return "https".equalsIgnoreCase(uri.getScheme())
                        && "ly-max90.github.io".equalsIgnoreCase(uri.getHost())
                        && (uri.getPath() == null || uri.getPath().startsWith("/wazkr"));
                } catch (Exception ignored) { return false; }
            }
            private boolean isBlockedWrongSite(String url) {
                try {
                    String host = Uri.parse(url).getHost();
                    return host != null && ("max90.github.io".equalsIgnoreCase(host)
                        || host.toLowerCase(Locale.ROOT).endsWith(".max90.github.io"));
                } catch (Exception ignored) { return false; }
            }
            private void blockWrongSite() {
                Toast.makeText(MainActivity.this, "تم منع رابط غير صحيح لحماية وَذَكِّرْ.", Toast.LENGTH_LONG).show();
            }
            @Override public void onPageStarted(WebView view, String url, android.graphics.Bitmap icon) {
                if (isBlockedWrongSite(url)) {
                    view.stopLoading();
                    blockWrongSite();
                    view.post(() -> view.loadUrl(HOME));
                    return;
                }
                if (isTrusted(url)) view.addJavascriptInterface(new AppBridge(), "AndroidWazkr");
                else view.removeJavascriptInterface("AndroidWazkr");
                super.onPageStarted(view, url, icon);
            }
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                String url = request.getUrl().toString();
                if (isBlockedWrongSite(url)) { blockWrongSite(); return true; }
                if (isTrusted(url)) return false;
                try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))); }
                catch (Exception ignored) { }
                return true;
            }
            @Override public boolean shouldOverrideUrlLoading(WebView view, String url) {
                if (isBlockedWrongSite(url)) { blockWrongSite(); return true; }
                if (isTrusted(url)) return false;
                try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))); }
                catch (Exception ignored) { }
                return true;
            }
        });
        setContentView(webView, new FrameLayout.LayoutParams(-1, -1));
        if (state == null) webView.loadUrl(HOME);
        else webView.restoreState(state);
        UpdateChecker.check(this);
    }

    private final class AppBridge {
        @JavascriptInterface public void copyText(String value) {
            if (value == null) return;
            runOnUiThread(() -> {
                ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                clipboard.setPrimaryClip(ClipData.newPlainText("وَذَكِّرْ", value));
                Toast.makeText(MainActivity.this, "تم نسخ النص", Toast.LENGTH_SHORT).show();
            });
        }
        @JavascriptInterface public void scheduleReminder(String id, String title, String body, long whenMillis, boolean repeatDaily) {
            if (id == null || title == null || whenMillis <= System.currentTimeMillis()) return;
            runOnUiThread(() -> {
                MainActivity.scheduleReminder(MainActivity.this, id, title, body, whenMillis, repeatDaily);
                if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                    requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 7402);
                } else requestExactAlarmAccess();
            });
        }
        @JavascriptInterface public void cancelReminder(String id) {
            if (id != null) runOnUiThread(() -> MainActivity.cancelReminder(MainActivity.this, id));
        }
        @JavascriptInterface public void openFacebookBrowser() {
            runOnUiThread(() -> startActivity(new Intent(MainActivity.this, FacebookBrowserActivity.class)));
        }
        @JavascriptInterface public void prepareFacebookPost(String postText) {
            if (postText == null || postText.trim().isEmpty()) return;
            runOnUiThread(() -> {
                Intent intent = new Intent(MainActivity.this, FacebookBrowserActivity.class);
                intent.putExtra("wazkr_post_text", postText);
                startActivity(intent);
            });
        }
        @JavascriptInterface public void scheduleFacebookPost(String id, String postText, String time, String days, String title) {
            if (id == null || postText == null || postText.trim().isEmpty() || time == null) return;
            runOnUiThread(() -> {
                MainActivity.scheduleFacebookPost(MainActivity.this, id, postText, time,
                    days == null ? "كل يوم" : days, title == null ? "تذكير من وَذَكِّرْ" : title);
                if (Build.VERSION.SDK_INT >= 33 &&
                    checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                    requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 7401);
                } else {
                    requestExactAlarmAccess();
                }
            });
        }
        @JavascriptInterface public void cancelFacebookSchedule(String id) {
            if (id != null) runOnUiThread(() -> MainActivity.cancelFacebookSchedule(MainActivity.this, id));
        }
        @JavascriptInterface public void openPermissionSettings(String kind) {
            if (kind == null) return;
            runOnUiThread(() -> {
                Intent intent = new Intent();
                try {
                    switch (kind) {
                        case "overlay":
                            if (Build.VERSION.SDK_INT >= 23) {
                                intent = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName()));
                            } else return;
                            break;
                        case "battery":
                            intent = new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS);
                            break;
                        case "notifications":
                            if (Build.VERSION.SDK_INT >= 26) {
                                intent = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS);
                                intent.putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName());
                            } else {
                                intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName()));
                            }
                            break;
                        case "exact":
                            if (Build.VERSION.SDK_INT >= 31) {
                                intent = new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:" + getPackageName()));
                            } else {
                                intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName()));
                            }
                            break;
                        case "autostart":
                            intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName()));
                            Toast.makeText(MainActivity.this, "ابحث عن خيار التشغيل التلقائي أو السماح بالنشاط في الخلفية ضمن إعدادات هاتفك", Toast.LENGTH_LONG).show();
                            break;
                        default: return;
                    }
                    startActivity(intent);
                } catch (Exception e) {
                    try { startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName()))); }
                    catch (Exception ignored) { Toast.makeText(MainActivity.this, "تعذر فتح إعدادات الصلاحية", Toast.LENGTH_SHORT).show(); }
                }
            });
        }

        @JavascriptInterface public void configureMorningPost(String config, String time) {
            saveConfiguredDailyPost(MainActivity.this, "wazkr_morning_post", "wazkr_morning_adhkar", config, time);
        }
        @JavascriptInterface public void configurePrayerPost(String config, String time) {
            saveConfiguredDailyPost(MainActivity.this, "wazkr_prayer_post", "wazkr_prayer_times", config, time);
        }
        @JavascriptInterface public void cancelMorningPost() {
            cancelConfiguredDailyPost(MainActivity.this, "wazkr_morning_post", "wazkr_morning_adhkar");
        }
        @JavascriptInterface public void cancelPrayerPost() {
            cancelConfiguredDailyPost(MainActivity.this, "wazkr_prayer_post", "wazkr_prayer_times");
        }
        @JavascriptInterface public void configureDailyPost(String config) {
            if (config == null || config.trim().isEmpty()) return;
            try {
                JSONObject parsed = new JSONObject(config);
                if (parsed.optJSONArray("days") == null || parsed.optJSONArray("days").length() == 0) return;
                if (parsed.optJSONArray("adhkar") == null || parsed.optJSONArray("adhkar").length() == 0) return;
                if (parsed.optJSONArray("ayahs") == null || parsed.optJSONArray("ayahs").length() == 0) return;
                getSharedPreferences("wazkr_daily_post", MODE_PRIVATE).edit()
                    .putString("config", config).putBoolean("enabled", true).apply();
                scheduleDailyPost(MainActivity.this);
                runOnUiThread(() -> {
                    if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                        requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 7403);
                    } else requestExactAlarmAccess();
                    Toast.makeText(MainActivity.this, "تم تفعيل المنشور اليومي الساعة 8 صباحاً", Toast.LENGTH_LONG).show();
                });
            } catch (Exception e) {
                runOnUiThread(() -> Toast.makeText(MainActivity.this, "تعذر حفظ إعداد المنشور اليومي", Toast.LENGTH_SHORT).show());
            }
        }
        @JavascriptInterface public void cancelDailyPost() {
            MainActivity.cancelDailyPost(MainActivity.this);
            runOnUiThread(() -> Toast.makeText(MainActivity.this, "تم إيقاف المنشور اليومي", Toast.LENGTH_SHORT).show());
        }
        @JavascriptInterface public boolean isDailyPostEnabled() {
            return getSharedPreferences("wazkr_daily_post", MODE_PRIVATE).getBoolean("enabled", false);
        }
        @JavascriptInterface public String getPermissionStatus() {
            boolean overlay = Build.VERSION.SDK_INT < 23 || Settings.canDrawOverlays(MainActivity.this);
            android.os.PowerManager pm = (android.os.PowerManager) getSystemService(Context.POWER_SERVICE);
            boolean battery = Build.VERSION.SDK_INT < 23 || (pm != null && pm.isIgnoringBatteryOptimizations(getPackageName()));
            android.app.NotificationManager nm = (android.app.NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            boolean notifications = nm == null || nm.areNotificationsEnabled();
            AlarmManager am = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
            boolean exact = Build.VERSION.SDK_INT < 31 || (am != null && am.canScheduleExactAlarms());
            try {
                JSONObject status = new JSONObject();
                status.put("overlay", overlay); status.put("battery", battery);
                status.put("notifications", notifications); status.put("exact", exact);
                return status.toString();
            } catch (Exception e) { return "{}"; }
        }
    }

    private void requestExactAlarmAccess() {
        if (Build.VERSION.SDK_INT >= 31) {
            AlarmManager alarms = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
            if (alarms != null && !alarms.canScheduleExactAlarms()) {
                try {
                    Intent settings = new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM);
                    settings.setData(Uri.parse("package:" + getPackageName()));
                    startActivity(settings);
                } catch (Exception ignored) { }
            }
        }
    }

    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == 7401 || requestCode == 7402 || requestCode == 7403) requestExactAlarmAccess();
    }

    @Override protected void onResume() {
        super.onResume();
        rescheduleSavedSchedules(this);
        scheduleDailyPost(this);
        UpdateChecker.resumePending(this);
    }

    private static final String DAILY_POST_ID = "wazkr_daily_8am";


    private static void saveConfiguredDailyPost(Context context, String prefsName, String id, String config, String time) {
        if (config == null || config.trim().isEmpty() || time == null || !time.matches("[0-9]{2}:[0-9]{2}")) return;
        try {
            JSONObject parsed = new JSONObject(config);
            if (prefsName.equals("wazkr_morning_post")) {
                if (parsed.optJSONArray("adhkar") == null || parsed.optJSONArray("adhkar").length() == 0) return;
            } else if (parsed.optJSONArray("days") == null || parsed.optJSONArray("days").length() == 0) return;
            context.getSharedPreferences(prefsName, Context.MODE_PRIVATE).edit().putString("config", config).putString("time", time).putBoolean("enabled", true).apply();
            scheduleConfiguredDailyPost(context, prefsName, id);
        } catch (Exception ignored) { }
    }

    private static void scheduleConfiguredDailyPost(Context context, String prefsName, String id) {
        android.content.SharedPreferences prefs = context.getSharedPreferences(prefsName, Context.MODE_PRIVATE);
        if (!prefs.getBoolean("enabled", false)) return;
        Intent intent = new Intent(context, AlarmReceiver.class);
        intent.putExtra("schedule_id", id);
        PendingIntent pending = PendingIntent.getBroadcast(context, id.hashCode(), intent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        AlarmManager alarms = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarms == null) return;
        long at;
        try { at = nextTriggerMillis(prefs.getString("time", "08:00"), "كل يوم"); } catch (Exception e) { return; }
        if (Build.VERSION.SDK_INT >= 31 && alarms.canScheduleExactAlarms()) alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending);
        else alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending);
    }

    public static void rescheduleConfiguredDailyPost(Context context, String prefsName, String id) {
        scheduleConfiguredDailyPost(context, prefsName, id);
    }

    private static void cancelConfiguredDailyPost(Context context, String prefsName, String id) {
        Intent intent = new Intent(context, AlarmReceiver.class);
        PendingIntent pending = PendingIntent.getBroadcast(context, id.hashCode(), intent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        AlarmManager alarms = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarms != null) alarms.cancel(pending);
        context.getSharedPreferences(prefsName, Context.MODE_PRIVATE).edit().putBoolean("enabled", false).apply();
    }

    public static String buildMorningPost(Context context) {
        try {
            JSONObject config = new JSONObject(context.getSharedPreferences("wazkr_morning_post", Context.MODE_PRIVATE).getString("config", "{}"));
            org.json.JSONArray list = config.optJSONArray("adhkar");
            if (list == null || list.length() == 0) return "";
            long day = Math.floorDiv(System.currentTimeMillis() + 7200000L, 86400000L);
            JSONObject item = list.optJSONObject((int)Math.floorMod(day, list.length()));
            if (item == null) return "";
            return "وَذَكِّرْ | ذكر الصباح\n\n" + item.optString("text", "") +
                (item.optString("source", "").isEmpty() ? "" : "\nالمصدر: " + item.optString("source"));
        } catch (Exception e) { return ""; }
    }

    public static String buildPrayerTimesPost(Context context) {
        try {
            JSONObject config = new JSONObject(context.getSharedPreferences("wazkr_prayer_post", Context.MODE_PRIVATE).getString("config", "{}"));
            java.text.SimpleDateFormat fmt = new java.text.SimpleDateFormat("yyyy-MM-dd", Locale.US);
            fmt.setTimeZone(java.util.TimeZone.getTimeZone("Africa/Tripoli"));
            String today = fmt.format(new java.util.Date());
            org.json.JSONArray days = config.optJSONArray("days");
            JSONObject day = null;
            if (days != null) for (int i = 0; i < days.length(); i++) {
                JSONObject candidate = days.optJSONObject(i);
                if (candidate != null && today.equals(candidate.optString("date"))) { day = candidate; break; }
            }
            if (day == null) return "";
            JSONObject times = day.optJSONObject("times");
            if (times == null) return "";
            StringBuilder out = new StringBuilder("وَذَكِّرْ | مواقيت الصلاة\n");
            out.append("التاريخ: ").append(day.optString("gregorian", today)).append("\n");
            out.append("التاريخ الهجري: ").append(day.optString("hijri", "غير متاح")).append("\n\n");
            out.append("مواقيت الصلاة في ").append(config.optString("city", "المدينة المحددة")).append(":\n");
            out.append("الفجر: ").append(formatPrayerTime(times.optString("fajr", "—"))).append("\n");
            out.append("الشروق: ").append(formatPrayerTime(times.optString("sunrise", "—"))).append("\n");
            out.append("الظهر: ").append(formatPrayerTime(times.optString("dhuhr", "—"))).append("\n");
            out.append("العصر: ").append(formatPrayerTime(times.optString("asr", "—"))).append("\n");
            out.append("المغرب: ").append(formatPrayerTime(times.optString("maghrib", "—"))).append("\n");
            out.append("العشاء: ").append(formatPrayerTime(times.optString("isha", "—")));
            return out.toString();
        } catch (Exception e) { return ""; }
    }

    public static void scheduleDailyPost(Context context) {
        if (!context.getSharedPreferences("wazkr_daily_post", Context.MODE_PRIVATE).getBoolean("enabled", false)) return;
        Intent intent = new Intent(context, AlarmReceiver.class);
        intent.putExtra("schedule_id", DAILY_POST_ID);
        PendingIntent pending = PendingIntent.getBroadcast(context, DAILY_POST_ID.hashCode(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        AlarmManager alarms = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarms == null) return;
        Calendar next = Calendar.getInstance(java.util.TimeZone.getTimeZone("Africa/Tripoli"), Locale.ROOT);
        next.set(Calendar.HOUR_OF_DAY, 8);
        next.set(Calendar.MINUTE, 0);
        next.set(Calendar.SECOND, 0);
        next.set(Calendar.MILLISECOND, 0);
        if (next.getTimeInMillis() <= System.currentTimeMillis()) next.add(Calendar.DAY_OF_YEAR, 1);
        if (Build.VERSION.SDK_INT >= 31 && alarms.canScheduleExactAlarms())
            alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.getTimeInMillis(), pending);
        else alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.getTimeInMillis(), pending);
    }

    public static void cancelDailyPost(Context context) {
        Intent intent = new Intent(context, AlarmReceiver.class);
        PendingIntent pending = PendingIntent.getBroadcast(context, DAILY_POST_ID.hashCode(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        AlarmManager alarms = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarms != null) alarms.cancel(pending);
        context.getSharedPreferences("wazkr_daily_post", Context.MODE_PRIVATE).edit().putBoolean("enabled", false).apply();
    }

    private static String formatPrayerTime(String value) {
        try {
            String[] parts = value.split(":");
            int hour = Integer.parseInt(parts[0]);
            int minute = Integer.parseInt(parts[1]);
            String period = hour < 12 ? "صباحاً" : "مساءً";
            int displayHour = hour % 12;
            if (displayHour == 0) displayHour = 12;
            return String.format(Locale.US, "%d:%02d %s", displayHour, minute, period);
        } catch (Exception e) { return value; }
    }

    public static String buildDailyPost(Context context) {
        try {
            JSONObject config = new JSONObject(context.getSharedPreferences("wazkr_daily_post", Context.MODE_PRIVATE).getString("config", "{}"));
            java.text.SimpleDateFormat keyFormat = new java.text.SimpleDateFormat("yyyy-MM-dd", Locale.US);
            keyFormat.setTimeZone(java.util.TimeZone.getTimeZone("Africa/Tripoli"));
            String today = keyFormat.format(new java.util.Date());
            org.json.JSONArray days = config.optJSONArray("days");
            JSONObject day = null;
            int sequence = 0;
            if (days != null) for (int i = 0; i < days.length(); i++) {
                JSONObject candidate = days.optJSONObject(i);
                if (candidate != null && today.equals(candidate.optString("date"))) { day = candidate; sequence = candidate.optInt("sequence", i); break; }
            }
            if (day == null) return "";
            org.json.JSONArray adhkar = config.optJSONArray("adhkar");
            org.json.JSONArray ayahs = config.optJSONArray("ayahs");
            if (adhkar == null || adhkar.length() == 0 || ayahs == null || ayahs.length() == 0) return "";
            JSONObject dhikr = adhkar.optJSONObject(sequence % adhkar.length());
            JSONObject ayah = ayahs.optJSONObject(sequence % ayahs.length());
            if (dhikr == null || ayah == null) return "";
            JSONObject times = day.optJSONObject("times");
            if (times == null) return "";
            String city = config.optString("city", "ليبيا");
            String gregorian = day.optString("gregorian", today);
            String hijri = day.optString("hijri", "غير متاح");
            StringBuilder post = new StringBuilder();
            post.append("وَذَكِّرْ | ").append(gregorian).append("\n");
            post.append("التاريخ الهجري: ").append(hijri).append("\n\n");
            post.append("أوقات الصلاة في ").append(city).append(":\n");
            post.append("الفجر: ").append(formatPrayerTime(times.optString("fajr", "—"))).append("\n");
            post.append("الشروق: ").append(formatPrayerTime(times.optString("sunrise", "—"))).append("\n");
            post.append("الظهر: ").append(formatPrayerTime(times.optString("dhuhr", "—"))).append("\n");
            post.append("العصر: ").append(formatPrayerTime(times.optString("asr", "—"))).append("\n");
            post.append("المغرب: ").append(formatPrayerTime(times.optString("maghrib", "—"))).append("\n");
            post.append("العشاء: ").append(formatPrayerTime(times.optString("isha", "—"))).append("\n\n");
            post.append("﴿إِنَّ الصَّلَاةَ كَانَتْ عَلَى الْمُؤْمِنِينَ كِتَابًا مَوْقُوتًا﴾").append("\n\n");
            post.append("🌿 ذكر اليوم:\n").append(dhikr.optString("text", "")).append("\n");
            if (!dhikr.optString("source", "").isEmpty()) post.append("المصدر: ").append(dhikr.optString("source")).append("\n");
            post.append("\n📖 آية اليوم:\n").append(ayah.optString("text", "")).append("\n");
            if (!ayah.optString("source", "").isEmpty()) post.append("— ").append(ayah.optString("source")).append("\n");
            post.append("\nوَذَكِّرْ فَإِنَّ الذِّكْرَىٰ تَنْفَعُ الْمُؤْمِنِينَ");
            return post.toString();
        } catch (Exception e) { return ""; }
    }

    public static void scheduleReminder(Context context, String id, String title, String body, long whenMillis, boolean repeatDaily) {
        try {
            JSONObject saved = new JSONObject(); saved.put("id", id); saved.put("title", title); saved.put("body", body); saved.put("when", whenMillis); saved.put("repeatDaily", repeatDaily);
            context.getSharedPreferences(REMINDER_PREFS, Context.MODE_PRIVATE).edit().putString("reminder_" + id, saved.toString()).apply();
            Intent intent = new Intent(context, ReminderReceiver.class);
            intent.putExtra("reminder_id", id); intent.putExtra("reminder_title", title); intent.putExtra("reminder_body", body); intent.putExtra("reminder_repeat", repeatDaily);
            PendingIntent pending = PendingIntent.getBroadcast(context, id.hashCode() ^ 0x525A4B, intent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            AlarmManager alarms = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE); if (alarms == null) return;
            if (Build.VERSION.SDK_INT >= 31 && alarms.canScheduleExactAlarms()) alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, whenMillis, pending);
            else alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, whenMillis, pending);
        } catch (Exception ignored) { }
    }

    public static void cancelReminder(Context context, String id) {
        if (id == null) return;
        Intent intent = new Intent(context, ReminderReceiver.class);
        PendingIntent pending = PendingIntent.getBroadcast(context, id.hashCode() ^ 0x525A4B, intent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        AlarmManager alarms = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE); if (alarms != null) alarms.cancel(pending);
        context.getSharedPreferences(REMINDER_PREFS, Context.MODE_PRIVATE).edit().remove("reminder_" + id).apply();
    }

    public static void rescheduleSavedReminders(Context context) {
        Map<String, ?> all = context.getSharedPreferences(REMINDER_PREFS, Context.MODE_PRIVATE).getAll();
        for (String key : all.keySet()) {
            if (!key.startsWith("reminder_")) continue;
            try {
                JSONObject item = new JSONObject(String.valueOf(all.get(key)));
                long when = item.optLong("when", 0L); boolean repeat = item.optBoolean("repeatDaily", false);
                if (when <= System.currentTimeMillis() && repeat) {
                    Calendar next = Calendar.getInstance(); next.setTimeInMillis(when);
                    Calendar now = Calendar.getInstance(); next.set(Calendar.YEAR, now.get(Calendar.YEAR)); next.set(Calendar.MONTH, now.get(Calendar.MONTH)); next.set(Calendar.DAY_OF_MONTH, now.get(Calendar.DAY_OF_MONTH));
                    if (next.getTimeInMillis() <= System.currentTimeMillis()) next.add(Calendar.DAY_OF_YEAR, 1);
                    when = next.getTimeInMillis();
                }
                if (when > System.currentTimeMillis()) scheduleReminder(context, item.getString("id"), item.optString("title", "تذكير من وَذَكِّرْ"), item.optString("body", "حان موعد وردك اليومي"), when, repeat);
                else cancelReminder(context, item.optString("id", key.substring(9)));
            } catch (Exception ignored) { }
        }
    }

    public static void scheduleFacebookPost(Context context, String id, String postText, String time, String days, String title) {
        try {
            JSONObject saved = new JSONObject();
            saved.put("id", id);
            saved.put("text", postText);
            saved.put("time", time);
            saved.put("days", days);
            saved.put("title", title);
            context.getSharedPreferences(SCHEDULE_PREFS, Context.MODE_PRIVATE)
                .edit().putString("schedule_" + id, saved.toString()).apply();

            int requestCode = id.hashCode();
            Intent intent = new Intent(context, AlarmReceiver.class);
            intent.putExtra("schedule_id", id);
            intent.putExtra("post_text", postText);
            intent.putExtra("post_title", title);
            PendingIntent pending = PendingIntent.getBroadcast(context, requestCode, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            AlarmManager alarms = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
            if (alarms == null) return;
            long triggerAt = nextTriggerMillis(time, days);
            if (Build.VERSION.SDK_INT >= 31 && alarms.canScheduleExactAlarms()) {
                alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending);
            } else {
                alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending);
            }
        } catch (Exception ignored) { }
    }

    public static void cancelFacebookSchedule(Context context, String id) {
        if (id == null) return;
        Intent intent = new Intent(context, AlarmReceiver.class);
        PendingIntent pending = PendingIntent.getBroadcast(context, id.hashCode(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        AlarmManager alarms = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarms != null) alarms.cancel(pending);
        context.getSharedPreferences(SCHEDULE_PREFS, Context.MODE_PRIVATE)
            .edit().remove("schedule_" + id).apply();
    }

    public static void rescheduleSavedSchedule(Context context, String id) {
        String raw = context.getSharedPreferences(SCHEDULE_PREFS, Context.MODE_PRIVATE)
            .getString("schedule_" + id, null);
        if (raw == null) return;
        try {
            JSONObject item = new JSONObject(raw);
            scheduleFacebookPost(context, id, item.getString("text"), item.getString("time"),
                item.optString("days", "كل يوم"), item.optString("title", "تذكير من وَذَكِّرْ"));
        } catch (Exception ignored) { }
    }

    public static void rescheduleSavedSchedules(Context context) {
        Map<String, ?> all = context.getSharedPreferences(SCHEDULE_PREFS, Context.MODE_PRIVATE).getAll();
        for (String key : all.keySet()) {
            if (key.startsWith("schedule_")) rescheduleSavedSchedule(context, key.substring("schedule_".length()));
        }
    }

    private static long nextTriggerMillis(String time, String days) {
        String[] parts = time.split(":");
        int hour = Integer.parseInt(parts[0]);
        int minute = Integer.parseInt(parts[1]);
        Calendar now = Calendar.getInstance();
        Calendar candidate = (Calendar) now.clone();
        candidate.set(Calendar.SECOND, 0);
        candidate.set(Calendar.MILLISECOND, 0);
        candidate.set(Calendar.HOUR_OF_DAY, hour);
        candidate.set(Calendar.MINUTE, minute);
        if (!candidate.after(now)) candidate.add(Calendar.DAY_OF_YEAR, 1);

        for (int i = 0; i < 8; i++) {
            int day = candidate.get(Calendar.DAY_OF_WEEK);
            boolean match = "كل يوم".equals(days)
                || ("أيام الأسبوع".equals(days) && day >= Calendar.MONDAY && day <= Calendar.FRIDAY)
                || ("الجمعة فقط".equals(days) && day == Calendar.FRIDAY)
                || ("السبت فقط".equals(days) && day == Calendar.SATURDAY);
            if (match) return candidate.getTimeInMillis();
            candidate.add(Calendar.DAY_OF_YEAR, 1);
        }
        candidate.add(Calendar.DAY_OF_YEAR, 1);
        return candidate.getTimeInMillis();
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        if (webView != null) webView.saveState(out);
        super.onSaveInstanceState(out);
    }

    @Override public void onBackPressed() {
        if (webView != null && webView.canGoBack()) webView.goBack();
        else super.onBackPressed();
    }

    @Override protected void onDestroy() {
        if (webView != null) {
            webView.removeJavascriptInterface("AndroidWazkr");
            webView.destroy();
        }
        super.onDestroy();
    }
}
