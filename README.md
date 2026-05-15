# DOOM for Android

A fully playable port of the original DOOM (1993) shareware for Android, built on the [doomgeneric](https://github.com/ozkl/doomgeneric) engine abstraction by ozkl.

## Features

- 🎮 Full DOOM shareware Episode 1 (9 levels)
- 📱 On-screen touch controls — D-pad, fire, use, run, strafe, weapon switch, automap, menu
- 🖼️ Native 320×200 DOOM rendering via ANativeWindow, hardware-scaled to full screen
- 📥 Automatic WAD download — fetches the free shareware `doom1.wad` on first launch
- 🔇 Silent audio (sound effect wiring is a future enhancement)
- Supports **Android 5.0+ (API 21)**, arm64, armeabi-v7a, x86, x86_64

## Controls

| Control | Action |
|---------|--------|
| Left D-Pad | Move forward / backward / turn |
| FIRE | Shoot current weapon |
| USE | Open doors, activate switches |
| RUN | Move faster (hold) |
| STR | Strafe mode |
| W+ / W− | Next / previous weapon |
| MAP | Toggle automap |
| MENU | Open in-game menu (also: Back button) |
| Right-side drag | Turn / look (touch joystick) |

## Building

### Prerequisites

- Android Studio Hedgehog (2023.1) or later, **or** Android NDK r25c+ with CMake 3.22.1+
- JDK 11+
- NDK installed (SDK Manager → SDK Tools → NDK (Side by side))

### Steps

```bash
git clone https://github.com/usernamewd/EmptyRepo.git DoomAndroid
cd DoomAndroid
./gradlew assembleDebug
```

The APK will be at `app/build/outputs/apk/debug/app-debug.apk`.

To install directly:
```bash
adb install app/build/outputs/apk/debug/app-debug.apk
```

### First Launch

On first run the app will download `doom1.wad` (~4MB, freely distributable shareware) from the Internet Archive. Ensure you have an internet connection.

After download, the game launches immediately. The WAD is cached in the app's private storage — subsequent launches are instant.

## Project Structure

```
app/src/main/
├── AndroidManifest.xml
├── cpp/
│   ├── CMakeLists.txt              ← NDK build script
│   ├── doom_jni.c                  ← JNI bridge (Java ↔ C)
│   ├── doomgeneric_android.c       ← Android platform layer
│   └── doomgeneric/
│       ├── doomgeneric.c           ← doomgeneric glue (ozkl)
│       ├── doomgeneric.h
│       └── doom/                   ← DOOM engine source (GPL-2.0)
│           ├── d_main.c, g_game.c, … (82 files)
│           └── i_sound.c, i_video.c, … (Android stubs)
├── java/com/doom/android/
│   ├── DoomEngine.kt               ← JNI wrapper (Kotlin object)
│   ├── WadManager.kt               ← WAD download manager
│   ├── SplashActivity.kt           ← Launch / download screen
│   ├── GameActivity.kt             ← Game host activity
│   ├── DoomSurfaceView.kt          ← SurfaceView for rendering
│   └── TouchControlsView.kt        ← Touch D-pad + buttons overlay
└── res/
    ├── layout/activity_splash.xml
    ├── layout/activity_game.xml
    └── values/themes.xml, strings.xml
```

## Architecture

```
Kotlin UI Thread                   Native Pthread (DOOM loop)
────────────────                   ─────────────────────────
SplashActivity                     doom_thread_func()
  └─ WadManager.downloadWad()        └─ doomgeneric_Create()
       (downloads doom1.wad)               └─ D_DoomMain()  ← DOOM engine
GameActivity                                    (game loop)
  ├─ DoomSurfaceView                              │
  │    └─ nativeSurfaceChanged() ──────────────► android_set_surface()
  └─ TouchControlsView                            │
       └─ nativeKeyEvent() ─────────────────────► android_push_key()
                                                  │
                                      DG_DrawFrame() → ANativeWindow_lock()
                                      DG_GetKey()   → key ring buffer
                                      DG_GetTicksMs() → clock_gettime()
```

## License

- **DOOM engine source**: GPL-2.0 (id Software)
- **doomgeneric**: GPL-2.0 (ozkl)
- **Android wrapper code**: GPL-2.0

The DOOM shareware WAD (`doom1.wad`) is freely distributable freeware, but the copyright is retained by id Software LLC / Bethesda Softworks.
