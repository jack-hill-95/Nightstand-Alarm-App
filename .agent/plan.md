# Project Plan

An alarm app featuring: 1. Volume fade-in where the alarm starts quiet and gradually gets louder. 2. White noise playback for a configurable duration while nightstand mode / sleep timer / alarm is active. 3. A minimalist horizontal nightstand clock display mode.

## Project Brief

# Project Brief: Minimalist Alarm & Nightstand App

## Features
1. **Alarm Management & Gradual Volume Fade-in**: Set and manage alarms with a customizable volume ramp-up feature where the alarm sound starts quiet and progressively reaches the target volume.
2. **White Noise Sleep Timer**: Play soothing white noise or ambient sounds for a user-configurable duration to aid sleep before automatically stopping.
3. **Minimalist Nightstand Clock**: A clean, horizontal digital clock display optimized for low-brightness, distraction-free bedside viewing.
4. **Alarm Trigger & Dismissal**: Full-screen alarm alert UI with clear snooze and dismiss controls integrated with background audio lifecycle management.

## High-Level Tech Stack
- **Language**: Kotlin
- **UI Framework**: Jetpack Compose
- **Navigation**: Jetpack Navigation 3 (state-driven navigation)
- **Adaptive Strategy**: Compose Material Adaptive library
- **Asynchronous Programming**: Kotlin Coroutines & Flow
- **Audio & System Scheduling**: Android `AlarmManager` and Jetpack `Media3` (ExoPlayer) for audio playback and volume fade-in animation

## Implementation Steps

### Task_1_CoreAlarmAndAudioEngine: Implement core data models, persistent storage, Android AlarmManager scheduler, and Media3 audio service supporting gradual volume fade-in and white noise timer.
- **Status:** IN_PROGRESS
- **Acceptance Criteria:**
  - Alarm scheduling with AlarmManager functions correctly
  - Media3 audio playback implements smooth gradual volume ramp-up
  - White noise generator service plays audio for set duration
- **StartTime:** 2026-12-28 10:04:50 MST

### Task_2_AlarmManagementAndNightstandUI: Develop Jetpack Compose UI for Alarm List & Creation, Horizontal Nightstand Clock display, and White Noise Timer control panel.
- **Status:** PENDING
- **Acceptance Criteria:**
  - Alarm list screen supports creating, enabling, disabling, and editing alarms
  - Nightstand clock screen displays horizontal distraction-free digital time
  - White noise control screen allows selecting sounds and duration

### Task_3_AlarmTriggerUIAndDismissalFlow: Build full-screen alarm alert UI with high-priority notification, snooze/dismiss actions, and background audio lifecycle management.
- **Status:** PENDING
- **Acceptance Criteria:**
  - Full-screen alarm UI triggers reliably when alarm fires
  - Snooze and dismiss actions stop audio and update alarm status
  - Background audio lifecycle works seamlessly without memory leaks

### Task_4_RunAndVerify: Verify complete application stability, test alarm triggering, volume ramp-up, white noise timing, and horizontal clock view. Instruct critic_agent to verify app stability and report issues.
- **Status:** PENDING
- **Acceptance Criteria:**
  - make sure all existing tests pass
  - build pass
  - app does not crash
  - Application is fully functional, stable, and meets all minimalist alarm & nightstand app requirements

