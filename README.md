# Starter Snake Game

A small Snake game for Android, written in plain Java with no third-party libraries and no Gradle.

## Features
- Swipe to steer, tap to start, pause, or play again
- The snake speeds up as it grows
- Wrap-around walls
- Best score saved on the device
- Short vibration on game over

## Project layout
- `AndroidManifest.xml`: app manifest (minSdk 21, targetSdk 34)
- `src/com/snake/game/MainActivity.java`: full-screen activity
- `src/com/snake/game/GameView.java`: game loop, drawing, and touch input
- `res/`: app name and vector launcher icon
- `build.sh`: builds and signs `Snake.apk`

## Build
Requirements: JDK 17+, Android SDK `platforms;android-34` and `build-tools;34.0.0`.

```bash
export ANDROID_HOME=/path/to/android-sdk
./build.sh
```

The script creates a local debug keystore if none exists. To use your own, set `KEYSTORE` and `KS_PASS`.
