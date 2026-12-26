# Hardware notes

What the plugin relies on, found by inspecting one CD-3L501F with firmware `LenovoCD-3L501F_ROW_220127`.

## Buttons and waves

The frame reports both as ordinary Linux input events, with or without Lenovo's app:

| Input | Device | Scan code | Linux name | Android key code |
| --- | --- | --- | --- | --- |
| + | `as9061d_key` | 115 | `KEY_VOLUMEUP` | 24 |
| − | `as9061d_key` | 114 | `KEY_VOLUMEDOWN` | 25 |
| ★ | `as9061d_key` | 255 | `KEY_FAVORITE` | 295 |
| Wave left | `gesture` | 251 | `KEY_GESTURE_DIR_LEFT` | not recorded |
| Wave right | `gesture` | 252 | `KEY_GESTURE_DIR_RIGHT` | not recorded |
| Wave up | `gesture` | 250 | `KEY_GESTURE_DIR_DOWN` | not recorded |
| Wave down | `gesture` | 249 | `KEY_GESTURE_DIR_UP` | not recorded |

The sensor's up and down appear to be swapped, so the plugin reverses them. That comes from an existing key mapping on the test frame. If yours behaves the other way round, please open an issue.

Kiosk Satellite passes these on as `device.key` events. The plugin matches **scan codes**, because the wave and ★ key codes are not standard Android ones. `KEY_GESTURE_DIR_FORWARD` (253) and `KEY_GESTURE_DIR_BACK` (254) also exist but are not used.

One sweep of the hand often produces two or more directions within a second, hence the 0.8 second pause between waves.

## Button lights

The lights belong to a system service in Lenovo's firmware, registered as `led` with the interface `android.os.ILedService`:

| Transaction | Method | Argument |
| --- | --- | --- |
| 1 | `setOn(int)` | Level. Lenovo's app uses 100 |
| 2 | `setOff()` | None |

The firmware's security policy lets ordinary apps use this service, so neither root nor special permissions are needed. The plugin gets the service through the hidden `android.os.ServiceManager` class.

You can try it over USB:

```sh
adb shell service call led 1 i32 100   # on
adb shell service call led 2           # off
```

The service writes to the system log under the tags `LedService` and `LedStub`:

```sh
adb logcat -s LedService LedStub
```

## Why the plugin may receive nothing

Android offers key presses to accessibility services that filter keys before it passes them to the app in front. If such a service consumes a press, Kiosk Satellite never sees it, although `getevent` still shows it.
