# WakeUpOrPunish

**WakeUpOrPunish** is an uncompromising Android alarm application designed to enforce a strict wake-up routine. It utilizes high-priority alarm scheduling, boot persistence, and wakelocks to ensure the alarm rings at 5:00 AM daily, with no easy way to escape or bypass it.

## Features

*   **Unavoidable 5:00 AM Alarm**: Automatically schedules a daily alarm at 5 AM.
*   **High Priority Execution**: Uses `AlarmManager.setExactAndAllowWhileIdle` to fire even in Doze mode.
*   **Boot Persistence**: The alarm automatically re-schedules itself after a device reboot.
*   **Battery Optimization Bypass**: Requests permission to ignore battery optimizations to prevent the OS from killing the alarm process.
*   **Full Screen Intrusion**: Launches a full-screen activity over the lock screen to demand attention.
*   **Persistence**: Saves alarm state to local storage to resume ensuring the alarm is set even after app restarts.
*   **Test Mode**: Includes a functionality to test the alarm mechanism with a 10-second delay.

## Technical Details

The application is built using native Android development tools:

*   **Language**: Java
*   **Min SDK**: 26 (Android 8.0 Oreo) - *Estimated based on standard practices, adjust if needed from build.gradle*
*   **Architecture**: MVC (MainActivity, AlarmReceiver, RingtoneService)

### Key Permissions Used
*   `SCHEDULE_EXACT_ALARM` & `USE_EXACT_ALARM`: For precise timing.
*   `WAKE_LOCK`: To keep the CPU running and screen on.
*   `RECEIVE_BOOT_COMPLETED`: To survive restarts.
*   `FOREGROUND_SERVICE`: To play ringtones reliably.
*   `SYSTEM_ALERT_WINDOW` / `USE_FULL_SCREEN_INTENT`: To interrupt the user.
*   `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`: To avoid being killed by the system.

## Installation

1.  Clone this repository.
2.  Open the project in **Android Studio**.
3.  Sync the project with Gradle files.
4.  Build and Run on your Android device.

> **Note**: This app requires significant permissions. On first run, you will be prompted to grant permissions for Notifications, Exact Alarms, and Battery Optimization ignoring. You must grant these for the app to function as intended.

## Disclaimer

This app is designed to be intrusive and persistent to help heavy sleepers. It uses aggressive wakelocks and overrides standard system behaviors. Use at your own risk.
