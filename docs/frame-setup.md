# Setting up the frame

How to make a Lenovo Smart Frame CD-3L501F start Kiosk Satellite instead of Lenovo's app. These steps were carried out on one frame with stock Android 10 firmware. They need no root and do not unlock the bootloader.

> [!WARNING]
> You are changing which app the frame starts. Follow the order below: disabling Lenovo's app before another home app is in place can leave the frame with nothing to show. Lenovo's own photo features stop working until you [undo it](#undo).
>
> **The undo commands have not been tried on a real frame.** Only continue if you accept that getting Lenovo's app back might take a factory reset.

## Before you start

- A computer with `adb` (Android platform-tools) and a USB cable that carries data.
- A Bluetooth mouse, because the frame has no touchscreen.
- Kiosk Satellite installed on the frame, with its remote admin page turned on.
- USB debugging turned on: in Android's settings, tap **Build number** seven times, then turn on **USB debugging** in **Developer options**.

Leave USB debugging on afterwards. It is your way back in if the kiosk ever fails to start.

## 1. Connect

```sh
adb devices -l
```

If the frame shows as `unauthorized`, accept the prompt on its screen with the mouse and tick **Always allow from this computer**. If it is missing, for example after a restart, try another USB port.

## 2. Check that it is the right device

```sh
adb shell getprop ro.product.model
adb shell pm list packages | grep -E "walnut|kiosk_satellite"
```

Expect `Lenovo CD-3L501F`, `com.walnut.bluetooth` and `me.jxl.kiosk_satellite`. Despite its name, `com.walnut.bluetooth` is Lenovo's photo frame app and home screen. Stop here if anything differs.

## 3. Make Kiosk Satellite the home app

In Kiosk Satellite, turn on **Home Launcher > Act as the home screen** and accept the prompt on the frame. Then check it:

```sh
adb shell dumpsys role | grep -A3 android.app.role.HOME
```

Only continue if the holder is `me.jxl.kiosk_satellite`.

This is not enough by itself. Lenovo's app declares a higher priority, so it still opens first until it is disabled.

## 4. Disable Lenovo's app

```sh
adb shell am force-stop com.walnut.bluetooth
adb shell pm disable-user --user 0 com.walnut.bluetooth
adb shell cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME
```

The last command must show `me.jxl.kiosk_satellite/.HomeAlias`. If it doesn't, [undo it](#undo) and do not restart the frame.

Use `disable-user`, not `pm uninstall`, so that Lenovo's app stays on the frame.

## 5. Restart and test

```sh
adb reboot
```

Kiosk Satellite should appear by itself. Then test a real power cut: unplug **both** the power and the USB cable, because USB alone can keep the frame running. Wait 10 seconds and plug the power back in.

The button lights stay dark at this point. [Install the plugin](../README.md#installation) to bring them back.

## Optional: updates without a prompt

On Android 10, every Kiosk Satellite update normally has to be confirmed on the frame, which needs a mouse. Making Kiosk Satellite the *device owner* removes that prompt.

> [!CAUTION]
> **Only a full factory reset undoes this.** While it is device owner, Kiosk Satellite cannot be uninstalled. Only do it on a frame you want to keep as a kiosk. No accounts may be signed in on the frame.

```sh
adb shell dpm set-device-owner me.jxl.kiosk_satellite/.KioskAdminReceiver
```

Updates can then be installed from the remote admin page. See [Kiosk Satellite's update documentation](https://kiosksatellite.com/docs/updates/) for the alternatives.

## Undo

These commands should bring Lenovo's app back, but they have not been tried on a real frame:

```sh
adb shell pm enable --user 0 com.walnut.bluetooth
adb shell cmd package set-home-activity com.walnut.bluetooth/com.smart_frame.SplashActivity
adb shell am start -n com.walnut.bluetooth/com.smart_frame.SplashActivity
```

Also turn off **Act as the home screen** in Kiosk Satellite. These commands do not remove device owner.
