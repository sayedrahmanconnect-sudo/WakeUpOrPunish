package com.example.wakeuporpunish;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.app.PendingIntent;
import android.util.Log;

public class AlarmReceiver extends BroadcastReceiver {
    private static final String CHANNEL_ID = "alarm_channel";
    private static final String CHANNEL_NAME = "Alarm Channel";

    @Override
    public void onReceive(Context context, Intent intent) {
        Log.d("AlarmReceiver", "Action received: " + intent.getAction());

        if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            // Check persistence and reschedule if needed
            boolean active = context.getSharedPreferences("WakeUpPrefs", Context.MODE_PRIVATE)
                    .getBoolean("ALARM_ACTIVE", false);
            if (active) {
                // EDGE CASE: REBOOT LOOPHOLE
                // If user reboots between 5:00 AM and 7:00 AM, RESUME RINGING!
                // Don't let them skip today by rebooting.
                java.util.Calendar now = java.util.Calendar.getInstance();
                int hour = now.get(java.util.Calendar.HOUR_OF_DAY);

                if (hour >= 5 && hour < 7) {
                    // Resume Alarm immediately
                    triggerAlarm(context, false);
                } else {
                    // Otherwise, just make sure tomorrow is scheduled
                    MainActivity.scheduleNextAlarm(context, false);
                }
            }
        } else {
            // Normal alarm trigger
            // By default false, but check intent just in case
            boolean isTest = intent.getBooleanExtra("IS_TEST", false);
            triggerAlarm(context, isTest);
        }
    }

    private void triggerAlarm(Context context, boolean isTest) {
        // 1. Start Service for sound and notification (CRITICAL: Do this first/parallel
        // to ensure sound plays)
        Intent serviceIntent = new Intent(context, RingtoneService.class);
        serviceIntent.putExtra("IS_TEST", isTest);
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            context.startForegroundService(serviceIntent);
        } else {
            context.startService(serviceIntent);
        }

        // 2. Attempt to launch Full Screen Activity (UI)
        try {
            Intent fullScreenIntent = new Intent(context, AlarmActivity.class);
            fullScreenIntent.putExtra("IS_TEST", isTest);
            fullScreenIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_NO_USER_ACTION
                    | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            context.startActivity(fullScreenIntent);
        } catch (Exception e) {
            Log.e("AlarmReceiver", "Failed to start Activity from background", e);
            // If we can't show the UI, the Service is already running (step 1), so sound
            // will play.
            // The notification (posted by Service) will allow user to open UI manually.
        }
    }

}
