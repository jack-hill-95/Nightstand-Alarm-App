# Google Play Store Listing — Nightstand Alarm Clock

**Application ID:** `com.jack.nightstandalarm`  
**Version:** `1.0` (`versionCode = 1`)  
**App Category:** Tools  
**Suggested Tags:** Alarm clock, Clock, Sleep, White noise

---

## App Name (22 / 30 characters)

Nightstand Alarm Clock

---

## Short Description (77 / 80 characters)

OLED nightstand clock with gentle fade-in alarms and white noise sleep timer.

---

## Full Description (1,829 / 4,000 characters)

Turn your phone into a calm, distraction-free bedside clock. Nightstand Alarm Clock pairs an ultra-dark OLED nightstand display with gentle fade-in alarms and a built-in sleep noise generator—completely offline, with zero ads and zero tracking.

### Calm OLED Nightstand Display
• **Warm amber on pure black** — Easy on your eyes in a pitch-dark room while saving battery on OLED screens.
• **Flexible orientation** — Lock your nightstand clock in an optimized horizontal bedside layout, vertical mode, or follow your phone's rotation. Set your preferred default in Settings or switch anytime with one tap.
• **OLED burn-in protection** — Optional gentle pixel drift slowly repositions the clock throughout the night to help protect your display.
• **Live brightness slider** — Dim the display down to a whisper-soft glow right from the clock screen.
• **Not-charging alert** — Displays a clear warning on the nightstand clock if your phone isn't plugged in, so you never wake up to a dead battery.

### Thoughtful, Reliable Alarms
• **Gentle fade-in wake-up** — Gradually ramps alarm volume over a duration you choose so mornings feel less jarring.
• **PM alarm warning** — Highlights afternoon and evening alarm times while editing so you don't accidentally set 7:00 PM instead of 7:00 AM.
• **Full control** — Repeat schedules, custom labels, adjustable volume, vibration, and flexible snooze intervals.

### Built-In White Noise Sleep Timer
• **Offline procedural sleep sound** — Soothing pink/white noise synthesized directly on your device with no internet connection or audio downloads needed.
• **Flexible sleep timers** — Choose 1h, 2h, 3h, or **Until alarm** to play continuously until your next alarm gently wakes you.

### Made to Fit Your Bedside
• **Adjustable UI scale** — Scale the entire interface from 85% to 125% for effortless late-night readability.
• **100% private & offline** — No accounts, no ads, no analytics, and no internet permission. All alarms and settings stay strictly on your device.

---

## Release Notes — What's New in 1.0 (223 / 500 characters)

Initial release of Nightstand Alarm Clock:
• Warm amber OLED nightstand display with horizontal, vertical, and auto orientation modes
• Burn-in protection drift & not-charging alert
• Gentle fade-in alarms with PM time warning
• Offline white noise sleep timer (1h, 2h, 3h, Until alarm)
• Adjustable UI scaling

---

## Play Console Declarations & App Content Guide

Use these answers when completing the **App content** checklist in Google Play Console:

### 1. Privacy Policy
Host `store/privacy_policy.html` (for example on GitHub Pages) after replacing the placeholder contact email, then paste the public HTTPS URL into **App content → Privacy policy**.

### 2. Data Safety
- **Does your app collect or share any of the required user data types?** → **No**
- Rationale: The app requests no `INTERNET` permission, includes no analytics/ad/crash SDKs, and stores alarms and UI preferences strictly on-device (`Room` + `SharedPreferences`).

### 3. Foreground Service Permissions (`FOREGROUND_SERVICE_MEDIA_PLAYBACK`)
Play Console will ask you to declare why your app uses the `mediaPlayback` foreground service type:
- **Core functionality justification (paste into Play Console):**
  > Nightstand Alarm Clock uses a `mediaPlayback` foreground service to continuously play user-initiated ambient white/pink noise sleep timers (1h, 2h, 3h, or until the next alarm) and gentle fade-in alarm audio while the screen is dimmed or locked overnight. A persistent notification lets the user see playback status and stop the sleep sound or dismiss/snooze the alarm at any time.
- **Demo video checklist (required by Play Console for foreground services):**
  Record a short (~15–20 second) screen recording on your phone showing:
  1. Opening **Nightstand Alarm Clock**.
  2. Starting the **White Noise** sleep timer (e.g., tapping `1h` or tapping the noise icon in Nightstand mode).
  3. Pulling down the notification shade to show the active foreground service notification while audio plays.
  4. Tapping **Stop** to end playback and dismiss the foreground service.

### 4. Exact Alarms & Full-Screen Intents
- `USE_EXACT_ALARM` and `USE_FULL_SCREEN_INTENT` are auto-permitted for core alarm clock apps on Android 14+. If Play Console prompts for a justification, explain that Nightstand Alarm Clock is a primary alarm clock application that requires exact alarm timing and a full-screen wake-up screen when an alarm fires on a locked device.

### 5. Other App Content Sections
- **Ads:** No, my app does not contain ads.
- **App access:** All functionality is available without special access (no login required).
- **Content rating (IARC):** General utility / clock app — expect **Everyone / PEGI 3**.
- **Target audience:** Select **13–15, 16–17, and 18 and over** (or **18 and over** if you prefer) rather than under-13, unless you specifically want to go through Google Play's Families Policy review.
- **News / COVID-19 / Financial / Health / Government apps:** None apply.

---

## Store Graphics Checklist
- [x] **App Icon (512 × 512 PNG):** Ready at `store/play_store_icon_512.png`
- [ ] **Feature Graphic (1024 × 500 PNG/JPG):** Needed for Play Console Store Listing
- [ ] **Phone Screenshots (at least 2, 16:9 or 9:16):** Capture from your Pixel 10 Pro (recommended: Alarm List, Nightstand Horizontal Clock, Nightstand Vertical Clock, Alarm Editor with PM Warning, and Settings Sheet)
