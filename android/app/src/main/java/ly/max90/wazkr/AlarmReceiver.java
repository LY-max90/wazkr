package ly.max90.wazkr;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.PowerManager;

public class AlarmReceiver extends BroadcastReceiver {
    private static final String CHANNEL_ID = "wazkr_schedule";

    @Override public void onReceive(Context context, Intent intent) {
        if (intent != null && Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            MainActivity.rescheduleSavedSchedules(context);
            MainActivity.scheduleDailyPost(context);
            MainActivity.rescheduleConfiguredDailyPost(context, "wazkr_morning_post", "wazkr_morning_adhkar");
            MainActivity.rescheduleConfiguredDailyPost(context, "wazkr_prayer_post", "wazkr_prayer_times");
            return;
        }
        if (intent == null) return;

        String id = intent.getStringExtra("schedule_id");
        if ("wazkr_morning_adhkar".equals(id) || "wazkr_prayer_times".equals(id)) {
            boolean morning = "wazkr_morning_adhkar".equals(id);
            String text = morning ? MainActivity.buildMorningPost(context) : MainActivity.buildPrayerTimesPost(context);
            if (text != null && !text.trim().isEmpty()) {
                String title = morning ? "ذكر الصباح من وَذَكِّرْ" : "مواقيت الصلاة من وَذَكِّرْ";
                showNotification(context, id, text, title);
                try {
                    Intent open = new Intent(context, FacebookBrowserActivity.class);
                    open.putExtra("wazkr_post_text", text);
                    open.putExtra("wazkr_auto_start", true);
                    open.putExtra("wazkr_schedule_id", id);
                    open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
                    context.startActivity(open);
                } catch (Exception ignored) { }
            }
            MainActivity.rescheduleConfiguredDailyPost(context,
                morning ? "wazkr_morning_post" : "wazkr_prayer_post", id);
            return;
        }
        if ("wazkr_daily_8am".equals(id)) {
            // If the user already has a daily 08:00 morning-adhkar schedule,
            // that post now includes prayer times; suppress the separate daily
            // post to avoid publishing two posts at the same time.
            if (hasDailyMorningScheduleAtEight(context)) {
                MainActivity.scheduleDailyPost(context);
                return;
            }
            String dailyText = MainActivity.buildDailyPost(context);
            if (!dailyText.trim().isEmpty()) {
                showNotification(context, id, dailyText, "منشور وَذَكِّرْ اليومي");
                try {
                    Intent open = new Intent(context, FacebookBrowserActivity.class);
                    open.putExtra("wazkr_post_text", dailyText);
                    open.putExtra("wazkr_auto_start", true);
                    open.putExtra("wazkr_schedule_id", id);
                    open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
                    context.startActivity(open);
                } catch (Exception ignored) { }
            }
            MainActivity.scheduleDailyPost(context);
            return;
        }
        String text = intent.getStringExtra("post_text");
        String title = intent.getStringExtra("post_title");
        if (id == null || text == null || text.trim().isEmpty()) return;

        // Keep a fallback notification in case Android blocks the background launch.
        showNotification(context, id, text, title);

        // Briefly wake the display/CPU, then attempt the browser even over the lock screen.
        // Android may still block this launch; the notification remains the fallback.
        try {
            PowerManager power = (PowerManager) context.getSystemService(Context.POWER_SERVICE);
            if (power != null) {
                PowerManager.WakeLock wakeLock = power.newWakeLock(
                    PowerManager.SCREEN_BRIGHT_WAKE_LOCK | PowerManager.ACQUIRE_CAUSES_WAKEUP,
                    "wazkr:AutoPublishWakeLock");
                wakeLock.acquire(35_000L);
            }
        } catch (Exception ignored) {
            // Continue with the launch attempt even if the wake lock is unavailable.
        }

        try {
            Intent open = new Intent(context, FacebookBrowserActivity.class);
            open.putExtra("wazkr_post_text", text);
            open.putExtra("wazkr_auto_start", true);
            open.putExtra("wazkr_schedule_id", id);
            open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            context.startActivity(open);
        } catch (Exception ignored) {
            // The notification remains available if Android blocks background activity launch.
        }

        MainActivity.rescheduleSavedSchedule(context, id);
    }



    private boolean hasDailyMorningScheduleAtEight(Context context) {
        try {
            java.util.Map<String, ?> schedules =
                context.getSharedPreferences("wazkr_schedules", Context.MODE_PRIVATE).getAll();
            for (Object value : schedules.values()) {
                if (!(value instanceof String)) continue;
                org.json.JSONObject item = new org.json.JSONObject((String) value);
                if ("08:00".equals(item.optString("time"))
                    && "كل يوم".equals(item.optString("days"))
                    && item.optString("text").contains("[[WAZKR_PRAYER_TIMES]]")) {
                    return true;
                }
            }
        } catch (Exception ignored) { }
        return false;
    }

    private String buildPrayerTimesAppendix(Context context) {
        try {
            org.json.JSONObject config = new org.json.JSONObject(
                context.getSharedPreferences("wazkr_daily_post", Context.MODE_PRIVATE)
                    .getString("config", "{}"));
            java.text.SimpleDateFormat keyFormat =
                new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US);
            keyFormat.setTimeZone(java.util.TimeZone.getTimeZone("Africa/Tripoli"));
            String today = keyFormat.format(new java.util.Date());
            org.json.JSONArray days = config.optJSONArray("days");
            org.json.JSONObject day = null;
            if (days != null) {
                for (int i = 0; i < days.length(); i++) {
                    org.json.JSONObject candidate = days.optJSONObject(i);
                    if (candidate != null && today.equals(candidate.optString("date"))) {
                        day = candidate;
                        break;
                    }
                }
            }
            if (day == null) return "";
            org.json.JSONObject times = day.optJSONObject("times");
            if (times == null) return "";
            String city = config.optString("city", "المدينة المحددة");
            StringBuilder out = new StringBuilder();
            out.append("أوقات الصلاة في ").append(city).append(":\n");
            out.append("الفجر: ").append(formatPrayerTime(times.optString("fajr", ""))).append("\n");
            out.append("الشروق: ").append(formatPrayerTime(times.optString("sunrise", ""))).append("\n");
            out.append("الظهر: ").append(formatPrayerTime(times.optString("dhuhr", ""))).append("\n");
            out.append("العصر: ").append(formatPrayerTime(times.optString("asr", ""))).append("\n");
            out.append("المغرب: ").append(formatPrayerTime(times.optString("maghrib", ""))).append("\n");
            out.append("العشاء: ").append(formatPrayerTime(times.optString("isha", ""))).append("\n\n");
            out.append("﴿إِنَّ الصَّلَاةَ كَانَتْ عَلَى الْمُؤْمِنِينَ كِتَابًا مَوْقُوتًا﴾");
            return out.toString();
        } catch (Exception ignored) {
            return "";
        }
    }

    private String formatPrayerTime(String value) {
        try {
            String[] parts = value.split(":");
            int hour = Integer.parseInt(parts[0]);
            int minute = Integer.parseInt(parts[1]);
            String period = hour < 12 ? "صباحاً" : "مساءً";
            int displayHour = hour % 12;
            if (displayHour == 0) displayHour = 12;
            return String.format(java.util.Locale.US, "%d:%02d %s", displayHour, minute, period);
        } catch (Exception ignored) {
            return value == null || value.isEmpty() ? "—" : value;
        }
    }

    private void showNotification(Context context, String id, String postText, String title) {
        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager == null) return;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID, "مواعيد وَذَكِّرْ", NotificationManager.IMPORTANCE_HIGH);
            channel.setDescription("تنبيهات مواعيد نشر الأذكار");
            manager.createNotificationChannel(channel);
        }

        if (Build.VERSION.SDK_INT >= 33 &&
            context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        Intent open = new Intent(context, FacebookBrowserActivity.class);
        open.putExtra("wazkr_post_text", postText);
        open.putExtra("wazkr_auto_start", true);
        open.putExtra("wazkr_schedule_id", id);
        open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent content = PendingIntent.getActivity(
            context, id.hashCode(), open,
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Notification.Builder builder = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
            ? new Notification.Builder(context, CHANNEL_ID)
            : new Notification.Builder(context);

        String notificationTitle = (title == null || title.trim().isEmpty())
            ? "حان موعد التذكير من وَذَكِّرْ" : title;
        builder.setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(notificationTitle)
            .setContentText("اضغط لفتح فيسبوك وتجهيز المنشور تلقائياً")
            .setStyle(new Notification.BigTextStyle().bigText("حان موعد نشر الذكر. اضغط هنا لفتح متصفح فيسبوك وإدراج النص تلقائياً."))
            .setContentIntent(content)
            .setFullScreenIntent(content, true)
            .setCategory(Notification.CATEGORY_ALARM)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setPriority(Notification.PRIORITY_MAX);

        manager.notify(id.hashCode(), builder.build());
    }
}