# Typora — Release APK Build Instructions

## 1. Debug APK
```bash
./gradlew :app:assembleDebug
```
Output: `app/build/outputs/apk/debug/app-debug.apk`

## 2. Generate a Release Keystore (one-time)
```bash
keytool -genkey -v -keystore my-upload-key.jks -keyalg RSA -keysize 2048 -validity 10000 -alias upload
```
Keep your keystore file and passwords private and outside Git.

## 3. Build a Signed Release APK
```bash
export KEYSTORE_PATH=/absolute/path/to/my-upload-key.jks
export STORE_PASSWORD="YOUR_STORE_PASSWORD"
export KEY_PASSWORD="YOUR_KEY_PASSWORD"
./gradlew :app:assembleRelease
```
Output: `app/build/outputs/apk/release/app-release.apk`

## 4. Installing & Enabling Typora on Android
1. Install the APK on Android 8.0+ (API 26+ recommended; minSdk 24 supported).
2. Open **Typora** → tap **Open Keyboard Settings** → enable **Typora Liquid Glass**.
3. Tap **Choose Typora Keyboard** → select **Typora Liquid Glass**.
4. Open **Theme Studio** to customize glass blur, transparency, key shapes, gradients, or custom wallpapers.
