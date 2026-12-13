# Aimbot Freefire Final AI 🎯

An advanced, AI-powered external aimbot for Free Fire (Android), built using TensorFlow Lite and YOLOv8. This project leverages deep learning to detect enemy heads in real-time and dynamically locks the crosshair, entirely without modifying the game's memory.

## 🚀 Features

- **AI-Powered Head Detection:** Utilizes a custom YOLOv8 Medium model (`v8m-head.tflite`) to accurately detect enemy heads, ignoring bodies, walls, or objects.
- **Real-Time Screen Capture:** Uses Android's native `MediaProjection` API to capture the screen at high frame rates.
- **Instant Snap Aim:** Smooth and instant gesture dispatch via `AccessibilityService` to lock onto the target.
- **Floating Menu Toggle:** A lightweight, movable overlay button to quickly toggle the aimbot ON/OFF during gameplay.
- **No Root Required:** Operates purely on the user level using Android's standard APIs.

## 🏗️ Architecture

The application is divided into several key components:
1. `MainActivity.kt` - Handles permissions (Overlay, Notifications, Screen Capture) and UI.
2. `ScreenCaptureService.kt` - A foreground service that continuously captures the screen using `ImageReader` and passes frames to the AI engine.
3. `YoloV8Tflite.kt` - The core AI engine that loads the `.tflite` model, processes the image, and returns the `(X, Y)` coordinates of the highest-confidence head.
4. `AimbotAccessibilityService.kt` - The "trigger" service that uses `dispatchGesture` to move the crosshair to the detected coordinates.
5. `FloatingButtonService.kt` - The UI overlay that allows the user to toggle the aimbot state.

## 🛠️ Build Instructions (Via GitHub Actions)

This project is designed to be built directly using **GitHub Actions**, allowing development without a local PC.

1. **Fork/Clone** this repository.
2. Ensure the AI Model (`v8m-head.tflite`) is hosted on a public Google Drive link.
3. Update the Google Drive File ID inside `.github/workflows/build.yml`.
4. Go to the **Actions** tab and let the build process finish.
5. Download the `app-debug.zip` artifact, extract it, and install the `.apk` on your Android device.

## 📱 How to Use

1. Open the **Aimbot FF AI** app.
2. Tap **"Tampilkan Kotak AIM"** and allow the "Display over other apps" permission. A green floating box will appear.
3. Tap **"Nyalakan AI"** and allow the Screen Recording permission.
4. Go to **Settings > Accessibility** and enable the **Aimbot FF** service (required for touch injection).
5. Open **Free Fire**, enter Training Mode, and test the aimbot.
6. Tap the floating box to switch between **AIM: ON (Green)** and **AIM: OFF (Red)**.

## ⚠️ Disclaimer

This project was created strictly for **educational purposes** and to demonstrate the capabilities of Machine Learning (TensorFlow Lite) on Android devices. 
- Using this software in multiplayer matches violates the Terms of Service of Garena Free Fire.
- You may face temporary or permanent bans. 
- The developer assumes no responsibility for any account suspensions or bans incurred. **Use at your own risk.**

## 📜 Credits & Libraries
- [TensorFlow Lite](https://www.tensorflow.org/lite) - For on-device machine learning inference.
- [Ultralytics YOLOv8](https://github.com/ultralytics/ultralytics) - The base architecture for the object detection model.
- [Shizuku](https://github.com/RikkaApps/Shizuku) - Integrated for potential advanced API usages.
