package ly.max90.wazkr;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import java.util.Calendar;

public class ReminderReceiver extends BroadcastReceiver {
    // Personal reminders are intentionally separate from the Facebook publisher.
    // Version 1.0.8 uses a persistent signing key for subsequent in-place updates.
    // Dedicated receiver keeps personal task alerts separate from Facebook publishing.
    private static final String CHANNEL_ID = "wazkr_personal_reminders";

    @Override public void onReceive(Context context, Intent intent) {
        if (intent != null && Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            MainActivity.rescheduleSavedReminders(context);
            return;
        }
        if (intent == null) return;
        String id = intent.getStringExtra("reminder_id");
        String title = intent.getStringExtra("reminder_title");
        String body = intent.getStringExtra("reminder_body");
        boolean repeat = intent.getBooleanExtra("reminder_repeat", false);
        if (id == null) return;

        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID, "تذكيرات وَذَكِّرْ", NotificationManager.IMPORTANCE_HIGH);
                channel.setDescription("تنبيهات الورد والمهام اليومية");
                manager.createNotificationChannel(channel);
            }
            Intent open = new Intent(context, MainActivity.class);
            open.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            PendingIntent content = PendingIntent.getActivity(context, id.hashCode() ^ 0x525A4B, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            Notification.Builder builder = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? new Notification.Builder(context, CHANNEL_ID) : new Notification.Builder(context);
            builder.setSmallIcon(android.R.drawable.ic_popup_reminder)
                .setContentTitle(title == null || title.trim().isEmpty() ? "تذكير من وَذَكِّرْ" : title)
                .setContentText(body == null || body.trim().isEmpty() ? "حان موعد وردك اليومي" : body)
                .setContentIntent(content)
                .setAutoCancel(true)
                .setCategory(Notification.CATEGORY_REMINDER)
                .setPriority(Notification.PRIORITY_HIGH);
            manager.notify(id.hashCode() ^ 0x525A4B, builder.build());
        }

        if (repeat) {
            Calendar next = Calendar.getInstance();
            next.add(Calendar.DAY_OF_YEAR, 1);
            next.set(Calendar.SECOND, 0);
            next.set(Calendar.MILLISECOND, 0);
            MainActivity.scheduleReminder(context, id,
                title == null ? "تذكير من وَذَكِّرْ" : title,
                body == null ? "حان موعد وردك اليومي" : body,
                next.getTimeInMillis(), true);
        } else {
            MainActivity.cancelReminder(context, id);
        }
    }
}
