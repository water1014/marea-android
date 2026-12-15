# MAREA

**Shape your world.**

MAREA is an independent native Android project built with Kotlin and Jetpack Compose.

## Project principles

- Native Android UI. No WebView-based app shell.
- UI appearance is designed to be customizable at runtime.
- A CSS-like style language will be parsed by Kotlin and applied to native Compose components.
- Business logic and visual styling stay separate.

## First prototype

The first prototype establishes:
- An editorial-style navigation drawer inspired by the supplied reference.
- A native Compose chat preview.
- A placeholder MAREA Studio screen for the future style editor.

## Build

Open this repository in Android Studio with JDK 17 and Android SDK 36 installed, then run the `:app` configuration.

Or build a debug APK with Gradle 8.13:

```bash
gradle assembleDebug
```

Package: `com.marea.android`
