# Stubs

Small stand-ins that let the plugin compile and be tested without the Android SDK. They hold only the members the plugin uses and are never packaged: on the frame, Android and Kiosk Satellite provide the real classes.

`me/jxl/kiosk/plugins` mirrors part of the [Kiosk Satellite plugin SDK](https://github.com/jxlarrea/kiosk-satellite-plugins), which is licensed under Apache-2.0. If the plugin starts using another SDK method, add its exact signature here.
