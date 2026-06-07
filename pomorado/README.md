# Pomorado - Wear OS Pomodoro Timer

A simple, standalone Pomodoro timer for Wear OS watches. It works entirely on the watch, using internal storage to keep track of tasks and focus sessions.

## Features
- **5 Customizable Tasks:** Default names are Work, Study, Task 3, Task 4, and Task 5.
- **Pomodoro Cycles:** 25-minute focus and 5-minute break.
- **Pause/Resume:** Ability to pause your session and resume later.
- **Haptic Feedback:** The watch vibrates briefly when a session is completed.
- **Weekly Stats:** View your total focus hours for each day of the week.
- **Standalone:** No phone connection required once installed.

## Installation Instructions (Sideloading to Wear OS)

To install this app on your Galaxy Watch or other Wear OS devices, follow these steps:

### 1. Enable Developer Options on Watch
1. Go to **Settings > About watch > Software info**.
2. Tap **Software version** 7 times until you see "Developer mode turned on".
3. Go back to **Settings**, and enter **Developer options**.

### 2. Enable Wireless Debugging
1. In **Developer options**, turn on **ADB debugging**.
2. Turn on **Wireless debugging** (ensure your watch and computer are on the same Wi-Fi).
3. Tap **Wireless debugging** to see your **IP address and Port** (e.g., `192.168.1.15:5555`).

### 3. Connect via ADB
Open your terminal and run:
```bash
# Replace with your watch's IP and port
adb connect 192.168.1.15:5555
```
*If it's your first time, you may need to use `adb pair` with the pairing code shown under "Pair new device" in the Wireless Debugging menu.*

### 4. Build and Install
1. Open this project in **Android Studio**.
2. Select your watch in the device dropdown menu.
3. Click the **Run** (green Play button).
4. Once installed, find **Pomorado** in your watch's app drawer.

### 5. Post-Installation
Turn off **Wireless debugging** in the watch settings to save battery.

## Technical Details
- **UI:** Jetpack Compose for Wear OS
- **Database:** Room
- **Architecture:** MVVM
- **Language:** Kotlin
