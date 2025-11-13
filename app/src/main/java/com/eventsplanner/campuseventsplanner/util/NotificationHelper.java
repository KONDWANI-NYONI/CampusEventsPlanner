package com.eventsplanner.campuseventsplanner.util;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Parcelable;

import androidx.core.app.NotificationCompat;
import com.eventsplanner.campuseventsplanner.R;
import com.eventsplanner.campuseventsplanner.activity.EventDetailsActivity;
import com.eventsplanner.campuseventsplanner.model.Event;

public class NotificationHelper {

    private static final String CHANNEL_ID = "event_reminders";
    private static final String CHANNEL_NAME = "Event Reminders";

    public static void createNotificationChannel(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_HIGH
            );
            channel.setDescription("Notifications for upcoming campus events");

            NotificationManager notificationManager =
                    context.getSystemService(NotificationManager.class);
            notificationManager.createNotificationChannel(channel);
        }
    }

    public static void setEventReminder(Context context, Event event) {
        createNotificationChannel(context);

        // Create intent for notification tap
        Intent intent = new Intent(context, EventDetailsActivity.class);
        intent.putExtra("event", (Parcelable) event);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                context,
                event.getId().hashCode(),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        // Build notification
        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_event)
                .setContentTitle("Upcoming Event: " + event.getTitle())
                .setContentText(event.getLocation() + " • " + DateUtils.formatTime(event.getTime()))
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_HIGH);

        // Show notification
        NotificationManager notificationManager =
                (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        notificationManager.notify(event.getId().hashCode(), builder.build());
    }
}