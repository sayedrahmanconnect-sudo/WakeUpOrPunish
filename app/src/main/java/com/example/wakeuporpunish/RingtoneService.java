package com.example.wakeuporpunish;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;

public class RingtoneService extends Service {
    private MediaPlayer mediaPlayer;
    private static final String CHANNEL_ID = "alarm_channel";
    private static final String CHANNEL_NAME = "Alarm Channel";
    private Handler volumeHandler = new Handler(Looper.getMainLooper());
    private Runnable volumeEnforcer;
    private AudioManager audioManager;

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        boolean isTest = false;
        if (intent != null) {
            isTest = intent.getBooleanExtra("IS_TEST", false);
        }

        // 1. Create Notification Channel
        createNotificationChannel();

        // 2. Create Full Screen Intent
        Intent fullScreenIntent = new Intent(this, AlarmActivity.class);
        fullScreenIntent.putExtra("IS_TEST", isTest);
        fullScreenIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_NO_USER_ACTION);
        PendingIntent fullScreenPendingIntent = PendingIntent.getActivity(this, 0,
                fullScreenIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        // 3. Build Notification
        Notification notification = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle("WAKE UP")
                .setContentText("SOLVE MATH OR SUFFER")
                .setContentIntent(fullScreenPendingIntent) // Allow tapping notification to return
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setFullScreenIntent(fullScreenPendingIntent, true)
                .setOngoing(true)
                .build();

        // 4. Start Foreground
        startForeground(1, notification);

        // 5. Start Audio
        startAlarmAudio();

        // 6. Start Volume Enforcement
        audioManager = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
        startVolumeEnforcement();

        return START_STICKY;
    }

    private void startAlarmAudio() {
        Uri alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
        if (alarmUri == null) {
            alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
        }

        mediaPlayer = new MediaPlayer();
        try {
            mediaPlayer.setDataSource(this, alarmUri);
            mediaPlayer.setAudioAttributes(
                    new AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build());
            mediaPlayer.setLooping(true);
            mediaPlayer.prepare();
            mediaPlayer.start();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void startVolumeEnforcement() {
        volumeEnforcer = new Runnable() {
            @Override
            public void run() {
                if (audioManager != null) {
                    int maxVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM);
                    audioManager.setStreamVolume(AudioManager.STREAM_ALARM, maxVolume, 0);

                    // Also force Music stream just in case
                    int maxMusic = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
                    audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, maxMusic, 0);
                }
                volumeHandler.postDelayed(this, 1000); // Check every second
            }
        };
        volumeHandler.post(volumeEnforcer);
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID, CHANNEL_NAME, NotificationManager.IMPORTANCE_HIGH);
            channel.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);

            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }

    @Override
    public void onTaskRemoved(Intent rootIntent) {
        // If the user swipes the app away from Recents, this is called.
        // WE MUST RESURRECT THE ALARM IMMEDIATELY.

        // 1. Try to restart the Activity directly (might fail on some Android versions)
        Intent restartIntent = new Intent(getApplicationContext(), AlarmActivity.class);
        // Warning: We lost the IS_TEST flag here!
        // If you swipe during a test, it becomes a REAL ALARM (Infinite).
        // Considering the app name is "WakeUpOrPunish", this is acceptable.
        // Punishment for trying to cheat a test?
        restartIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
        startActivity(restartIntent);

        // 2. Schedule a high-priority AlarmManager event to re-trigger the
        // BroadcastReceiver
        // This is the "Nuclear Option" to force the system to wake up and restart us.
        android.app.AlarmManager alarmManager = (android.app.AlarmManager) getSystemService(Context.ALARM_SERVICE);
        Intent broadcastIntent = new Intent(this, AlarmReceiver.class);
        broadcastIntent.setAction("ALARM_RESURRECTION");
        PendingIntent pendingIntent = PendingIntent.getBroadcast(this, 12345,
                broadcastIntent, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

        if (alarmManager != null) {
            long triggerTime = System.currentTimeMillis() + 1000; // 1 second later (give time to kill)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(android.app.AlarmManager.RTC_WAKEUP, triggerTime, pendingIntent);
            } else {
                alarmManager.setExact(android.app.AlarmManager.RTC_WAKEUP, triggerTime, pendingIntent);
            }
        }

        // Ensure service keeps running or restarts if system kills it
        super.onTaskRemoved(rootIntent);
    }

    @Override
    public void onDestroy() {
        if (volumeHandler != null && volumeEnforcer != null) {
            volumeHandler.removeCallbacks(volumeEnforcer);
        }
        if (mediaPlayer != null) {
            if (mediaPlayer.isPlaying()) {
                mediaPlayer.stop();
            }
            mediaPlayer.release();
        }
        super.onDestroy();
    }
}
