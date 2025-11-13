package com.eventsplanner.campuseventsplanner;

import android.app.Application;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.os.Build;
import com.eventsplanner.campuseventsplanner.util.EventDataManager;
import com.eventsplanner.campuseventsplanner.util.NotificationHelper;

public class MyApplication extends Application {

    public static final String CHANNEL_ID = "event_reminders";

    @Override
    public void onCreate() {
        super.onCreate();

        // Initialize EventDataManager
        EventDataManager.initialize(this);

        // Create notification channels
        createNotificationChannels();
    }

    private void createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Event Reminders",
                    NotificationManager.IMPORTANCE_HIGH
            );
            channel.setDescription("Notifications for upcoming campus events");
            channel.enableLights(true);
            channel.enableVibration(true);

            NotificationManager notificationManager = getSystemService(NotificationManager.class);
            notificationManager.createNotificationChannel(channel);
        }
    }
}