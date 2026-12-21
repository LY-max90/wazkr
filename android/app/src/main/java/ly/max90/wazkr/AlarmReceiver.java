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
            MainActivity.rescheduleConfiguredDailyPost(context, "wazkr_evening_post", "wazkr_evening_adhkar");
            MainActivity.rescheduleConfiguredDailyPost(context, "wazkr_prayer_post", "wazkr_prayer_times");
            return;
        }
        if (intent == null) return;

        String id = intent.getStringExtra("schedule_id");
        if ("wazkr_morning_adhkar".equals(id) || "wazkr_evening_adhkar".equals(id) || "wazkr_prayer_times".equals(id)) {
            boolean morning = "wazkr_morning_adhkar".equals(id);
            boolean evening = "wazkr_evening_adhkar".equals(id);
            String text = morning ? MainActivity.buildMorningPost(context)
                : (evening ? MainActivity.buildEveningPost(context) : MainActivity.buildPrayerTimesPost(context));
            if (text != null && !text.trim().isEmpty()) {
                String title = morning ? "ذكر الصباح من وَذَكِّرْ"
                    : (evening ? "ذكر المساء من وَذَكِّرْ" : "مواقيت الصلاة من وَذَكِّرْ");
                showNotification(context, id, text, title);
                // Keep the CPU/display awake briefly while Android attempts to open the publisher.
                try {
                    PowerManager power = (PowerManager) context.getSystemService(Context.POWER_SERVICE);
                    if (power != null) {
                        PowerManager.WakeLock wakeLock = power.newWakeLock(
                            PowerManager.SCREEN_BRIGHT_WAKE_LOCK | PowerManager.ACQUIRE_CAUSES_WAKEUP,
                            "wazkr:DailyPostWakeLock");
                        wakeLock.acquire(35_000L);
                    }
                } catch (Exception ignored) { }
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
                morning ? "wazkr_morning_post" : (evening ? "wazkr_evening_post" : "wazkr_prayer_post"), id);
            return;
        }
        if ("wazkr_daily_8am".equals(id)) {
            // Ignore any stale alarm from the retired combined-post feature.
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