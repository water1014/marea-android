# MAREA

**Shape your world.**

MAREA is an independent native Android project built with Kotlin and Jetpack Compose.

## Principles

- Native Android UI. No WebView-based app shell.
- Runtime appearance customization, without recompiling the APK.
- A Kotlin CSS-like parser maps style rules onto native Compose components.
- Business logic and visual styling stay separate.

## Current prototype

- Editorial navigation drawer inspired by the supplied RETURN TIDE reference.
- Native Compose chat preview.
- MAREA Studio with an editable style source and live native preview.
- Initial style parser for `.message-user` and `.message-assistant`.

### Supported style declarations

```css
.message-user {
    background: #DCEAF0;
    color: #263D4A;
    border-radius: 24px;
    padding: 14px 18px;
}
```

Supported properties in this prototype: `background`, `color`, `border-radius`, and `padding`.

The style language is CSS-like, not a browser CSS engine. Rules are parsed in Kotlin and applied to Compose UI elements.

## Build

Open the repository in Android Studio with JDK 17 and Android SDK 36 installed, then run the `:app` configuration.

The GitHub Actions workflow builds a debug APK and uploads it as the `marea-debug-apk` artifact when the build succeeds.

Package: `com.marea.android`
