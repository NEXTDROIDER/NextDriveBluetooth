# NextDriveBluetooth

Android Bluetooth Classic controller for Arduino RC cars using HC-06 / HC-05 SPP modules.

## Current protocol
- `F` forward
- `B` backward
- `L` left
- `R` right
- `S` stop
- `+` speed up
- `-` speed down

## Tech
- Kotlin Android UI
- Java Bluetooth SPP controller
- Android SDK 35, min SDK 26
- Gradle 8.9 / JDK 17
- No third-party Bluetooth libraries

## Connect
1. Pair your HC-06 in Android Bluetooth settings (PIN commonly 1234 or 0000; use the module's configured PIN).
2. Open NextDriveBluetooth.
3. Tap CONNECT HC-06 and select the paired module.
4. Press and hold a direction button; release to send STOP.

## Build
```bash
gradle assembleDebug
```

APK output: `app/build/outputs/apk/debug/app-debug.apk`.

GitHub Actions builds APKs on pushes and pull requests. Tag a commit `v1.0.0` to create a GitHub Release.

## Safety
Use the controller only with the car in a clear area. Keep the vehicle away from people, roads, pets, and obstacles. Test at low speed first.
