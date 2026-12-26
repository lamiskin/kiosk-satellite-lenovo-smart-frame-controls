# Lenovo Smart Frame Controls

A [Kiosk Satellite](https://kiosksatellite.com) plugin that makes the front buttons, button lights and wave gestures of the **Lenovo Smart Frame CD-3L501F** work again after Lenovo's own app is replaced.

> **This project is AI-generated.** An AI assistant wrote the code, tests and documentation, directed by a person who tried the plugin on one real frame. Nobody has independently reviewed the code. Read it before you rely on it, and use it at your own risk.

## What it does

| Input | Action |
| --- | --- |
| Wave left | Next photo in the screensaver |
| Wave right | Previous photo in the screensaver |
| Wave up or down | Whatever you assign in Kiosk Satellite (nothing by default) |
| **★** | Start or stop the screensaver |
| **+** and **−** | Volume, handled by Kiosk Satellite and Android as usual |
| Any of these | Lights the buttons for 5 seconds |

The button lights are otherwise off. Without this plugin they stay dark once Lenovo's app is disabled, because that app is what switches them on.

## Requirements

- A Lenovo Smart Frame **CD-3L501F** (codename Walnut) on its stock Android 10 firmware. Root is not needed.
- **Kiosk Satellite 2026.12.36** or newer. Older releases have not been tried.
- Kiosk Satellite in front with the screen on. Android sends it no button presses or waves otherwise.
- No other app catching the buttons. See [Troubleshooting](#troubleshooting).

If your frame still runs Lenovo's app, start with [Setting up the frame](docs/frame-setup.md).

## Installation

### Community Plugins (Recommended)

Lenovo Smart Frame Controls is listed in [Community Plugins](https://kiosksatellite.com/plugins/). Use the button below to open it in your Kiosk Satellite and install it.

[![Install in Kiosk Satellite](https://kiosksatellite.com/img/badges/plugin-add.svg)](https://kiosksatellite.com/redirect/plugin/?repository=lamiskin/kiosk-satellite-lenovo-smart-frame-controls)

First turn on **Settings > Plugin Manager > Enable Plugins** in Kiosk Satellite. The button then opens the plugin there. Review it, choose **Trust and install**, then turn it on in the list. New plugins start switched off.

Or search for `Lenovo Smart Frame Controls` in **Settings > Plugin Manager > Browse plugins** in Kiosk Satellite.

### Manual

1. Open **Settings > Plugin Manager** in Kiosk Satellite and turn on **Enable Plugins**.
2. Choose **Add plugin**, paste `https://github.com/lamiskin/kiosk-satellite-lenovo-smart-frame-controls` and choose **Preview**.
3. Review the plugin and choose **Trust and install**.
4. Turn the plugin on in the list.

### From a ZIP

1. Download `lenovo-smart-frame-controls-<version>.zip` from the releases page, or [build it](#build).
2. Open Kiosk Satellite's remote admin page and go to **Plugin Manager > Developer Tools > Install from ZIP**.
3. Choose **Trust and install**, then turn the plugin on.

A ZIP cannot replace a copy installed from GitHub. Uninstall that copy first, which also deletes its settings.

## Settings

| Setting | Default | Meaning |
| --- | --- | --- |
| Button light time | 5 s | How long the lights stay on after a touch or wave (1 to 30 s) |
| Light up when a hand is near | On | Also lights the buttons when Kiosk Satellite's proximity detection notices something. Does nothing while that detection is off |
| Swap left and right waves | Off | Turn on if waves change photos in the wrong direction |

To use up and down waves, open **Gestures** in Kiosk Satellite, add a gesture of type **Plugin trigger**, and pick **Wave up** or **Wave down**.

**Waving:** sweep a flat hand across the front of the frame in one smooth movement, then pause for about a second. One sweep can register as several directions, so the plugin acts on the first and ignores the rest for 0.8 seconds.

## What has been tested

Tried on one frame, with firmware `LenovoCD-3L501F_ROW_220127` and Kiosk Satellite 2026.12.36:

| Feature | Status |
| --- | --- |
| Waves in all four directions, ★, + and − | Works |
| Lights on, and off again after 5 seconds | Works |
| Starting by itself after a restart | Works |
| Swapping left and right | Automated test only |
| Lighting up when a hand is near | Automated test only |
| Other firmware versions or frame models | Not tested |

## Troubleshooting

**Nothing happens at all.** Another app may be catching the buttons first. Key mapping apps with an accessibility service, such as Key Mapper, can do this. Pause or remove their mappings, then try again.

**The lights work but photos don't change.** Waves only change photos while a photo screensaver is showing.

**Waves go the wrong way.** Turn on **Swap left and right waves**.

**The plugin page shows a "Button lights" error.** The frame's firmware may not have the light service this plugin uses, or may have a different version of it. The error clears once the lights work again. Waves and buttons should still work. Please open an issue with your firmware version.

To check whether the frame notices your hand at all, connect it by USB with USB debugging on, run this, and then wave or press a button:

```sh
adb shell getevent -lt
```

If lines such as `KEY_GESTURE_DIR_LEFT` or `KEY_FAVORITE` appear, the hardware is working.

## Build

You need Python 3 and JDK 21, the version the release workflow uses. Other versions from 17 up also work, but the compiled code can differ from the released plugin. The Android SDK is not needed.

```sh
python3 tools/test.py
python3 tools/build.py
```

The first build downloads Google's R8 compiler (about 18 MB) and checks it against a pinned SHA-256. The plugin ends up in `dist/`.

To publish a version, see [Releasing](CONTRIBUTING.md#releasing).

## Privacy and permissions

The plugin makes no network connections, collects nothing and stores nothing beyond its settings. It asks Kiosk Satellite for two capabilities:

- `host.read`, to receive button presses and proximity events and to check whether the screensaver is on.
- `host.control`, to change photos and to start or stop the screensaver.

It also calls the frame's own `led` system service directly to switch the button lights. Kiosk Satellite's plugin documentation does not cover this kind of access, so a future update to the app could break it. [Hardware notes](docs/hardware.md) explains how it works.

## Documentation

- [Setting up the frame](docs/frame-setup.md): replace Lenovo's app with Kiosk Satellite, and undo it
- [Hardware notes](docs/hardware.md): button codes, wave sensor and light service
- [Contributing](CONTRIBUTING.md)
- [Changelog](CHANGELOG.md)

## License and trademarks

Licensed under [Apache-2.0](LICENSE). The interfaces in `stubs/me/jxl/kiosk/plugins` come from the [Kiosk Satellite plugin SDK](https://github.com/jxlarrea/kiosk-satellite-plugins), also Apache-2.0.

This is an unofficial project. It is not affiliated with or endorsed by Lenovo or Kiosk Satellite, and their names belong to their owners.
