# Free Motion Studio — Native Vulkan for Android

This is the first native Android milestone: a small Kotlin application with a C++/Vulkan JNI layer. It creates a Vulkan instance, enumerates physical devices, reports the Vulkan API/driver versions, checks graphics/compute/transfer queue availability, and reports device-local heap capacity.

## What it does

- Runs as a native Android APK (not a browser wrapper).
- Uses the Android Vulkan loader and NDK Vulkan headers.
- Queries the actual Vulkan physical-device properties and queue families.
- Shows a readable diagnostic report on-device.

## What it does not do yet

- It does not run AI models, diffusion, video generation, or a compute shader.
- Device-local heap size is a driver-reported memory heap capacity, not guaranteed free VRAM.
- A compute queue is only a prerequisite; it does not prove a model runtime is compatible or fast.
- No GPU benchmark is performed.

## Build

Requirements: JDK 17, Android SDK platform 35, Android NDK, CMake 3.22.1, and Gradle 8.9.

From the repository root:

```sh
gradle -p android/native-vulkan assembleDebug
```

APK output:

```
android/native-vulkan/app/build/outputs/apk/debug/app-debug.apk
```

Install with:

```sh
adb install -r android/native-vulkan/app/build/outputs/apk/debug/app-debug.apk
```

The GitHub Actions workflow `.github/workflows/android-native-vulkan.yml` builds the debug APK and uploads it as an artifact.

## Next engineering gate

After a real device report is collected, implement a minimal Vulkan compute-shader dispatch and verify its output. Only after that should an Android inference runtime be selected and integrated with the Free Motion Studio storyboard/export pipeline.
