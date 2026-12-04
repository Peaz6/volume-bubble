# Volume Bubble

A tiny Android app that puts a floating volume button on your screen. I made it because the physical volume buttons on my phone stopped working.

## What it does

- **Tap** the bubble to open the normal Android volume panel (slide it, or expand it for ringtone, alarm and call volume)
- **Hold** the bubble to mute or unmute media
- **Drag** it anywhere on the screen. When you let go it sticks to the nearest edge
- It stays on top of every app and comes back by itself after a reboot
- The app hides itself from the recent apps screen, so "Clear all" doesn't touch it. On phones that kill everything anyway (like Xiaomi), the bubble restarts itself a few seconds later
- The app itself is just one round button. Blue means the bubble is on, grey means off. You can also use "Stop" in the notification

## Install

1. Download `volume-bubble.apk` from the [Releases](../../releases) page on your phone
2. Open it and allow installing from unknown sources if Android asks
3. Open Volume Bubble and tap the round button
4. The first time, Android asks you to allow "Display over other apps". Switch it on, go back and tap the button again

Works on Android 8.0 (API 26) and newer.

## Build it yourself

You don't need Gradle or Android Studio, only a JDK (11 or newer) and the Android SDK with `build-tools;35.0.0` and `platforms;android-35`.

```sh
./build.sh
```

The APK ends up in `build/volume-bubble.apk`. If your SDK isn't in `~/Android/Sdk`, set `ANDROID_HOME`.

To install over USB:

```sh
adb install -r build/volume-bubble.apk
```

## How it works

A foreground service adds a small view using `TYPE_APPLICATION_OVERLAY`. Tapping it calls `AudioManager.adjustStreamVolume` with `FLAG_SHOW_UI`, which brings up the same volume panel the hardware keys would show.
