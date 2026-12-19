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

import org.json.JSONObject;

public class AlarmReceiver extends BroadcastReceiver {
    private static final String CHANNEL_ID = "wazkr_schedule";

    @Override public void onReceive(Context context, Intent intent) {
        if (intent != null && Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            MainActivity.rescheduleSavedSchedules(context);
            return;
        }
        if (intent == null) return;

        String id = intent.getStringExtra("schedule_id");
        String text = intent.getStringExtra("post_text");
        String title = intent.getStringExtra("post_title");
        if (id == null || text == null || text.trim().isEmpty()) return;

        showNotification(context, id, text, title);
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
            .setAutoCancel(true)
            .setPriority(Notification.PRIORITY_HIGH);

        manager.notify(id.hashCode(), builder.build());
    }
}