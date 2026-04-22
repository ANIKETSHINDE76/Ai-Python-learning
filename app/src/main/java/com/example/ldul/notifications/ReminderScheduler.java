package com.example.ldul.notifications;

import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import java.util.Calendar;

public final class ReminderScheduler {

    public static final String CHANNEL_ID = "ldul_daily_channel";
    private static final int REMINDER_REQUEST_CODE = 7001;

    private ReminderScheduler() {
    }

    public static void createNotificationChannel(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager manager = context.getSystemService(NotificationManager.class);
            if (manager == null) return;

            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Daily Practice Reminder",
                    NotificationManager.IMPORTANCE_DEFAULT
            );
            channel.setDescription("Reminds you to practice Python daily in LDUL.");
            manager.createNotificationChannel(channel);
        }
    }

    public static void scheduleDailyReminder(Context context) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) return;

        Intent intent = new Intent(context, DailyReminderReceiver.class);
        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                context,
                REMINDER_REQUEST_CODE,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        Calendar nextReminder = Calendar.getInstance();
        nextReminder.set(Calendar.HOUR_OF_DAY, 20);
        nextReminder.set(Calendar.MINUTE, 0);
        nextReminder.set(Calendar.SECOND, 0);
        nextReminder.set(Calendar.MILLISECOND, 0);

        if (nextReminder.getTimeInMillis() <= System.currentTimeMillis()) {
            nextReminder.add(Calendar.DAY_OF_YEAR, 1);
        }

        alarmManager.setInexactRepeating(
                AlarmManager.RTC_WAKEUP,
                nextReminder.getTimeInMillis(),
                AlarmManager.INTERVAL_DAY,
                pendingIntent
        );
    }
}
