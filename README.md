# DataWatch – watch-only Samsung routine trigger

This revision removes the AccessibilityService, screen scraping, `WRITE_SECURE_SETTINGS`, notification permission, and bundled signing key. The watch uses Wear OS RemoteActivityHelper to ask the paired phone to launch Samsung Modes & Routines' shortcut activity with the routine UUID.

## Important limitations

- This relies on an undocumented Samsung component and may stop working after a Samsung update.
- It does not install a companion app or run a permanent service on the phone.
- The watch UI stores the last requested state locally. It cannot independently verify the phone's actual mobile-data state. If the routine is triggered elsewhere, the displayed state can become out of sync.
- The Samsung routine shortcut activity may briefly create a task or show UI on some firmware builds. Test before relying on it.
- The routine must be configured so that invoking the same shortcut again has the desired stop/toggle behavior. This is not guaranteed by Samsung's public API.

## One-time setup

1. Keep the existing Samsung routine named `Data aan` on the S24 Ultra.
2. Obtain its numeric routine UUID using a shortcut-intent capture method on the phone. On One UI 8.5, users have reported that Tasker > App action > Shortcut > Modes and Routines can expose the shortcut intent. Tasker is only needed temporarily for extraction; it is not used by this watch app.
3. The intent format reported for One UI 8.5 is component `com.samsung.android.app.routines/.ui.shortcut.ShortcutLaunchActivity` with long extra `EXTRA_KEY_ROUTINE_UUID` and optional string extra `EXTRA_KEY_ROUTINE_NAME`.
4. Install the APK on the watch, open DataWatch, enter the numeric UUID and save it.
5. Tap the button to send the routine shortcut to the phone.

## Build

GitHub Actions builds `app-debug.apk` on push or manual workflow dispatch. No signing key is committed; GitHub produces a debug-signed APK.
