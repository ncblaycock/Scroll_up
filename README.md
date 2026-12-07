# Scroll Up

An Android app that brings the iOS "tap the status bar to scroll to top" gesture to Android.

## How it works

- An **accessibility service** places an invisible touch strip over the status bar.
- **Tap** the strip: the service finds the largest vertically scrollable view in the foreground app and scrolls it back to the top.
- **Swipe down** from the strip: it opens the notification shade, so the status bar still works.
- The app's main screen lets you check whether the service is on, show the tap area while testing, toggle haptics, and make the tap area taller.

No data is collected, stored or sent anywhere.

## Install

1. Download the `scrollup-debug-apk` artifact from the latest **Build APK** run under the repository's Actions tab, unzip it and install the APK on your phone.
2. Open **Scroll Up** and tap **Open Accessibility settings**, then turn on **Scroll Up**.
3. On Android 13 and later, sideloaded apps can't turn on accessibility at first. If the switch is greyed out, open *Settings → Apps → Scroll Up*, tap the ⋮ menu, choose **Allow restricted settings**, then try again.

## Build

```
./gradlew assembleDebug
```

Requires JDK 17+ and the Android SDK (compileSdk 35). Minimum Android version is 8.0 (API 26).

## Known limits

- Apps that don't expose their scrolling to accessibility (some games and custom-drawn views) can't be scrolled.
- Long lists scroll a page at a time, so very long feeds take a moment to reach the top.
- The strip stays active in full-screen apps, where the status bar is hidden.
