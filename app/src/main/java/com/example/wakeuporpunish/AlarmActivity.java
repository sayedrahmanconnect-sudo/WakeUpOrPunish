package com.example.wakeuporpunish;

import android.app.KeyguardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.media.AudioManager;
import android.os.Build;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.os.Handler;
import android.os.Looper;
import android.view.KeyEvent;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class AlarmActivity extends AppCompatActivity {

    private MathUtil.MathProblem currentProblem;
    private EditText answerInput;
    private TextView problemText, timerText, progressText;
    private ProgressBar progressBar;

    private int currentScore = 0;
    private int TARGET_SCORE = 20; // Default start

    private CountDownTimer timer;
    private AudioManager audioManager;
    private Handler volumeHandler = new Handler(Looper.getMainLooper());
    // private Runnable volumeEnforcer; // Moved to Service

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Load difficulty
        SharedPreferences prefs = getSharedPreferences("WakeUpPrefs", MODE_PRIVATE);
        TARGET_SCORE = prefs.getInt("CURRENT_TARGET", 20);

        // Turn screen on and show over lock screen
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true);
            setTurnScreenOn(true);
            KeyguardManager keyguardManager = (KeyguardManager) getSystemService(Context.KEYGUARD_SERVICE);
            if (keyguardManager != null) {
                keyguardManager.requestDismissKeyguard(this, null);
            }
        } else {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
                    | WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD
                    | WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
                    | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON);
        }

        setContentView(R.layout.activity_alarm);

        // TEST MODE CHECK
        boolean isTest = getIntent().getBooleanExtra("IS_TEST", false);
        if (isTest) {
            Toast.makeText(this, "TEST MODE: Auto-stop in 60s", Toast.LENGTH_LONG).show();
            new Handler(Looper.getMainLooper()).postDelayed(() -> {
                if (!isFinishing()) {
                    Toast.makeText(this, "TEST FINISHED", Toast.LENGTH_SHORT).show();
                    win();
                }
            }, 60000); // 1 minute
        }

        problemText = findViewById(R.id.problemText);
        answerInput = findViewById(R.id.answerInput);
        timerText = findViewById(R.id.timerText);
        progressText = findViewById(R.id.progressText);
        progressBar = findViewById(R.id.progressBar);
        progressBar.setMax(TARGET_SCORE);

        Button submitButton = findViewById(R.id.submitButton);
        submitButton.setOnClickListener(v -> checkAnswer());

        audioManager = (AudioManager) getSystemService(Context.AUDIO_SERVICE);

        // Kiosk Mode Removed
        // Volume Enforcement moved to Service

        generateNewProblem();

        // BACKDOOR: Tap problem text 10 times to bypass
        problemText.setOnClickListener(v -> {
            long currentTime = System.currentTimeMillis();
            if (currentTime - lastBackdoorClickTime > 500) {
                backdoorClicks = 0;
            }
            lastBackdoorClickTime = currentTime;
            backdoorClicks++;

            if (backdoorClicks >= 10) {
                Toast.makeText(this, "DEV OVERRIDE ACTIVATED", Toast.LENGTH_SHORT).show();
                win();
            }
        });
    }

    private int backdoorClicks = 0;
    private long lastBackdoorClickTime = 0;

    @Override
    protected void onResume() {
        super.onResume();
        // Re-force pinning if somehow lost - REMOVED
        // startLockTask();
    }

    private void generateNewProblem() {
        startTimer();
        currentProblem = MathUtil.generateProblem();
        problemText.setText(currentProblem.question);
        answerInput.setText("");
        updateProgress();
    }

    private void startTimer() {
        if (timer != null)
            timer.cancel();

        timer = new CountDownTimer(15000, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                timerText.setText(String.valueOf(millisUntilFinished / 1000));
            }

            @Override
            public void onFinish() {
                punish("TOO SLOW! PROGRESS RESET!");
            }
        }.start();
    }

    private void punish(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
        currentScore = 0;
        // Optionally play error sound here
        generateNewProblem();
    }

    private void checkAnswer() {
        String answerStr = answerInput.getText().toString();
        if (answerStr.isEmpty())
            return;

        try {
            int answer = Integer.parseInt(answerStr);
            if (answer == currentProblem.answer) {
                // Correct!
                currentScore++;
                if (currentScore >= TARGET_SCORE) {
                    win();
                } else {
                    generateNewProblem();
                }
            } else {
                punish("WRONG! BACK TO ZERO!");
            }
        } catch (NumberFormatException e) {
            Toast.makeText(this, "Invalid number", Toast.LENGTH_SHORT).show();
        }
    }

    private void updateProgress() {
        progressBar.setProgress(currentScore);
        progressText.setText(currentScore + " / " + TARGET_SCORE);
    }

    private void win() {
        if (timer != null)
            timer.cancel();
        // Volume enforcement is in service now, stopped via stopService below
        // stopVolumeEnforcement();
        // stopLockTask(); // REMOVED

        // Increment Difficulty for Next Time (ONLY IF NOT TEST)
        boolean isTest = getIntent().getBooleanExtra("IS_TEST", false);
        if (!isTest) {
            SharedPreferences prefs = getSharedPreferences("WakeUpPrefs", MODE_PRIVATE);
            TARGET_SCORE++;
            prefs.edit()
                    .putInt("CURRENT_TARGET", TARGET_SCORE)
                    // .putBoolean("ALARM_ACTIVE", false) // DO NOT DISABLE!
                    .apply();

            // RE-SCHEDULE FOR TOMORROW
            MainActivity.scheduleNextAlarm(this, true); // forceNextDay = true (since we just woke up)

        } else {
            // Just clear active flag for test cleanup
            getSharedPreferences("WakeUpPrefs", MODE_PRIVATE)
                    .edit()
                    .putBoolean("ALARM_ACTIVE", false)
                    .apply();
        }

        Intent serviceIntent = new Intent(this, RingtoneService.class);
        stopService(serviceIntent);

        Toast.makeText(this, "YOU SURVIVED. Next Target: " + TARGET_SCORE, Toast.LENGTH_LONG).show();
        finish();
    }

    @Override
    public void onBackPressed() {
        // Allow minimizing, but don't close activity
        moveTaskToBack(true);
        Toast.makeText(this, "YOU CAN RUN, BUT YOU CAN'T HIDE.", Toast.LENGTH_SHORT).show();
    }

    // VOLUME CONTROL BLOCKER

    // Volume Enforcement moved to Service

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        int action = event.getAction();
        int keyCode = event.getKeyCode();

        if (keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) {
            // Block volume keys
            return true;
        }
        return super.dispatchKeyEvent(event);
    }
}
