package com.example.wakeuporpunish;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.Calendar;

public class MainActivity extends AppCompatActivity {

    private AlarmManager alarmManager;
    private PendingIntent pendingIntent;
    private TextView statusText;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        statusText = findViewById(R.id.statusText);
        Button enableButton = findViewById(R.id.enableButton);

        Button testButton = findViewById(R.id.testButton);

        alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);

        // Check for permission to schedule exact alarms (Android 12+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (!alarmManager.canScheduleExactAlarms()) {
                Intent intent = new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM);
                startActivity(intent);
            }
        }

        // Check for permission to post notifications (Android 13+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(
                    android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[] { android.Manifest.permission.POST_NOTIFICATIONS }, 101);
            }
        }

        // REQUEST IGNORE BATTERY OPTIMIZATIONS (Critical for Alarm Reliability)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            android.os.PowerManager pm = (android.os.PowerManager) getSystemService(Context.POWER_SERVICE);
            if (pm != null && !pm.isIgnoringBatteryOptimizations(getPackageName())) {
                Intent intent = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS);
                intent.setData(android.net.Uri.parse("package:" + getPackageName()));
                startActivity(intent);
            }
        }

        enableButton.setOnClickListener(v -> scheduleNextAlarm(this, false)); // Force schedule for next 5 AM
        testButton.setOnClickListener(v -> setTestAlarm(this));

        updateStatus("Inactive");

        // CHECK PERSISTENCE: Restore previous state
        boolean isAlarmActive = getSharedPreferences("WakeUpPrefs", MODE_PRIVATE)
                .getBoolean("ALARM_ACTIVE", false);

        if (isAlarmActive) {
            updateStatus("ALARM SET FOR 5:00 AM\nNO ESCAPE.");
        }
    }

    // Helper for TEST MODE (Immediate)
    private void setTestAlarm(Context context) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        Intent intent = new Intent(context, AlarmReceiver.class);
        intent.putExtra("IS_TEST", true);
        PendingIntent pendingIntent = PendingIntent.getBroadcast(context, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        long triggerTime = System.currentTimeMillis() + 10000; // 10 seconds
        updateStatus("TESTING IN 10 SECONDS...");
        Toast.makeText(context, "Get ready...", Toast.LENGTH_SHORT).show();

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerTime, pendingIntent);
        } else {
            alarmManager.setExact(AlarmManager.RTC_WAKEUP, triggerTime, pendingIntent);
        }
    }

    // PUBLIC HELPER for Real Alarm (Daily 5 AM)
    public static void scheduleNextAlarm(Context context, boolean forceNextDay) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        Intent intent = new Intent(context, AlarmReceiver.class);
        intent.putExtra("IS_TEST", false); // Not a test
        PendingIntent pendingIntent = PendingIntent.getBroadcast(context, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Calendar calendar = Calendar.getInstance();
        calendar.setTimeInMillis(System.currentTimeMillis());
        calendar.set(Calendar.HOUR_OF_DAY, 5);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);

        // If it's already past 5 AM, set for tomorrow
        if (forceNextDay || calendar.getTimeInMillis() <= System.currentTimeMillis()) {
            calendar.add(Calendar.DAY_OF_YEAR, 1);
        }
        long triggerTime = calendar.getTimeInMillis();

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerTime, pendingIntent);
        } else {
            alarmManager.setExact(AlarmManager.RTC_WAKEUP, triggerTime, pendingIntent);
        }

        // PERSISTENCE: Save alarm state
        context.getSharedPreferences("WakeUpPrefs", MODE_PRIVATE)
                .edit()
                .putBoolean("ALARM_ACTIVE", true)
                .apply();

        Toast.makeText(context, "Alarm set for 5:00 AM (Recurring)", Toast.LENGTH_SHORT).show();

        // Update UI if we are in MainActivity context (Optional/Hack)
        // Ignoring UI update from static context for simplicity, assuming user will see
        // Toast.
    }

    // Deprecated private method replaced by static helper
    private void setAlarm(boolean isTest) {
        // ... removed ...
    }

    private void updateStatus(String status) {
        statusText.setText("STATUS: " + status);
    }
}
