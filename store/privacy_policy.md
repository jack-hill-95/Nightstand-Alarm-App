# Privacy Policy for Nightstand Alarm Clock

**Effective Date:** December 28, 2026  
**Developer:** Jack  
**Application ID:** `com.jack.nightstandalarm`  
**Contact:** `[Hill.Jack.C@gmail.com]`

## Overview

Nightstand Alarm Clock is designed to be completely private and offline. **We do not collect, store, transmit, or share any personal information or usage data.**

## Data Collection and Sharing

- **No Personal Data Collected:** Nightstand Alarm Clock does not ask for your name, email address, location, contacts, or any account credentials.
- **No Analytics, Advertising, or Third-Party SDKs:** The app contains no ads, no analytics trackers, and no third-party telemetry libraries.
- **No Internet Access:** Nightstand Alarm Clock does not request the Android `INTERNET` permission and never sends data off your device.

## Local Data Stored on Your Device

To work as an alarm clock and bedside display, the app stores only your own app configuration locally on your device:

- **Alarms** (time, repeat days, label, volume, fade-in duration, snooze settings, and sleep timer options), stored in a local on-device SQLite (Room) database.
- **Display preferences** (UI scale, default nightstand clock orientation, and OLED burn-in protection toggle), stored in local Android `SharedPreferences`.

This data never leaves your device unless you have Android's built-in system backup enabled in your device settings, which is controlled entirely by you and Google/Android. Uninstalling the app removes its local storage from your device.

## Permissions Used

Nightstand Alarm Clock requests only the minimum Android permissions needed for alarm and sleep-sound functionality:

- **Exact Alarms (`USE_EXACT_ALARM` / `SCHEDULE_EXACT_ALARM` on Android 12 and below):** Ensures alarms ring at the exact time you set.
- **Notifications (`POST_NOTIFICATIONS`) & Full-Screen Intent (`USE_FULL_SCREEN_INTENT`):** Displays the ringing alarm screen over the lock screen and shows active sleep-timer controls.
- **Foreground Service (`FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK`):** Keeps user-initiated white/pink noise sleep timers and gentle fade-in alarm audio playing reliably while the screen is dimmed or locked.
- **Wake Lock (`WAKE_LOCK`) & Vibration (`VIBRATE`):** Wakes the device when an alarm triggers and vibrates if enabled.
- **Run at Startup (`RECEIVE_BOOT_COMPLETED`):** Automatically reschedules your saved alarms after your phone restarts.

The app also reads your device's charging status and battery level locally in real time (no special permission required) solely to display the optional "Not charging" alert while Nightstand mode is open. This information is never logged or stored.

## Children's Privacy

Because Nightstand Alarm Clock collects no personal information from anyone, it does not knowingly collect personal information from children under 13 (or the applicable age in your jurisdiction).

## Changes to This Policy

If the app's privacy practices ever change in a future update, this Privacy Policy will be updated with a new effective date before the update is published.

## Contact

If you have any questions about this Privacy Policy, please contact:  
**Email:** `[REPLACE_WITH_YOUR_EMAIL@example.com]`
