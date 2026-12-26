# Contributing

Issues and pull requests are welcome, especially results from other frames and firmware versions.

## Reporting a problem

Please include:

- Your firmware version: `adb shell getprop ro.build.fingerprint`
- Your Kiosk Satellite and plugin versions
- What `adb shell getevent -lt` prints when you press or wave
- The message on the plugin's page in Plugin Manager, if there is one

Check logs before you post them, and remove serial numbers, network addresses and access tokens.

## Making a change

| Path | Contents |
| --- | --- |
| `src/io/github/lamiskin/lenovosmartframecontrols/LenovoSmartFrameControlsPlugin.java` | Buttons, waves, settings and light timing |
| `src/io/github/lamiskin/lenovosmartframecontrols/ButtonLights.java` | Calls to the frame's light service |
| `kiosk-satellite-plugin.json` | Name, version, settings and capabilities |
| `assets/` | Plugin icon: `icon.png` is packaged, `icon.svg` is its source |
| `stubs/` | Stand-ins for Android and SDK classes, for compiling and testing |
| `tests/` | Tests that run without a frame |
| `tools/` | Build and test scripts |

Run the tests before opening a pull request:

```sh
python3 tools/test.py
python3 tools/build.py
```

The tests use a fake frame, so please say whether you also tried the change on a real one.

This project was generated with AI. AI-assisted contributions are fine if you say so and have checked them yourself.

Keep the plugin ID `lenovo-smart-frame-controls` unchanged. Kiosk Satellite ties saved settings and gestures to it.

## Releasing

1. Update `CHANGELOG.md` and the version in `kiosk-satellite-plugin.json`.
2. On GitHub, publish a release with a tag such as `v1.0.0`.
3. The **Release** workflow tests and builds the plugin, then attaches the files to the release.

Let the workflow attach the files. Kiosk Satellite refuses release files that were uploaded by hand.
