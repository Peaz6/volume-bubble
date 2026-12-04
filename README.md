# Volume Bubble

A tiny Android app that puts a floating volume button on your screen. I made it because the physical volume buttons on my phone stopped working.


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
