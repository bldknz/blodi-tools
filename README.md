# Blodi Tools

> **Pre-release (v0.9.0).** Still being built and tested. Some tools may be unfinished or not work on every phone.

A multifunction tools app for modern Android, made by **Blodi** and published under **Blodroid**.

## Tools

- **Sensor Test**: lists every sensor on your phone, shows live values and a detail graph.
- **Temperature**: battery temperature, thermal status and thermal headroom, with a live gauge.
- **Launcher Sim**: a lightweight simulated launcher focused on app open/close animations. It has an iOS 26 style glass look, parallel spring animations, a side-bar and home bar to close apps, and screen pinning so the real Home button can't leave the app.

More tools are planned.

## Styles

Choose in **Settings → Style**: Material You (default), iOS (with a hold-and-slide liquid glass tab bar), Doodle, Minimalistic and Skeuomorphic. Light/dark mode and units are also in Settings.

## Requirements

Android 10 or newer (minSdk 29). Liquid glass blur needs Android 12+, and the lens effect Android 13+.

## Install

Download the APK from the **Releases** page and open it. You may need to allow installing from unknown sources.

## Build

No Gradle. `build.sh` uses `aapt2`, `javac`, `dalvik-exchange`, `zipalign` and `apksigner`, and signs with your own keystore (`release.jks`, not included).

## Credits

Created by Blodi, published by Blodroid.
