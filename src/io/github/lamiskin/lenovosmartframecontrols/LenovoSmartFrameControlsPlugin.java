// SPDX-License-Identifier: Apache-2.0
package io.github.lamiskin.lenovosmartframecontrols;

import java.util.Collections;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import me.jxl.kiosk.plugins.KioskPlugin;
import me.jxl.kiosk.plugins.PluginHost;

/** Buttons, button lights and wave gestures of the Lenovo Smart Frame CD-3L501F. */
public final class LenovoSmartFrameControlsPlugin implements KioskPlugin {
    // Linux scan codes reported by the frame's "gesture" and "as9061d_key" input devices.
    // The sensor's "up" and "down" codes appear to be swapped. See docs/hardware.md.
    private static final int VOLUME_DOWN = 114, VOLUME_UP = 115, STAR = 255;
    private static final int WAVE_UP = 250, WAVE_DOWN = 249, WAVE_LEFT = 251, WAVE_RIGHT = 252;
    // One sweep of the hand can report several directions, so waves need a pause between them.
    private static final long WAVE_PAUSE_MS = 800;
    private static final String READY = "Waiting for a touch or wave";

    private PluginHost host;
    private ScheduledExecutorService lights;
    private ScheduledFuture<?> lightsOff;
    private int lightSeconds = 5;
    private boolean lightOnApproach = true;
    private boolean swapWaves;
    private boolean watchingProximity;
    private long lastWave = -WAVE_PAUSE_MS;
    // Kept apart so that working lights do not hide a failed command, or the other way round.
    private String lightError, commandError;
    private String shownStatus;

    @Override public void start(PluginHost host, Map<String, Object> settings) {
        this.host = host;
        lights = Executors.newSingleThreadScheduledExecutor();
        showStatus();
        host.subscribe("device.key");
        configure(settings);
        switchLights(false);
    }

    @Override public void configure(Map<String, Object> settings) {
        Object seconds = settings.get("lightSeconds");
        if (seconds instanceof Number) lightSeconds = Math.max(1, ((Number) seconds).intValue());
        lightOnApproach = !Boolean.FALSE.equals(settings.get("lightOnApproach"));
        swapWaves = Boolean.TRUE.equals(settings.get("swapWaves"));
        if (lightOnApproach != watchingProximity) {
            if (lightOnApproach) host.subscribe("detection.proximity");
            else host.unsubscribe("detection.proximity");
            watchingProximity = lightOnApproach;
        }
    }

    @Override public void execute(String command, Map<String, Object> arguments) {}

    @Override public void onEvent(String event, Map<String, Object> payload) {
        if ("ks.detection.proximity".equals(event)) {
            if (lightOnApproach) flashLights();
            return;
        }
        if (!"ks.device.key".equals(event) || !"down".equals(payload.get("action"))) return;
        Object scan = payload.get("scanCode");
        if (!(scan instanceof Number)) return;
        int code = ((Number) scan).intValue();
        Object repeat = payload.get("repeat");
        boolean firstPress = !(repeat instanceof Number) || ((Number) repeat).intValue() == 0;

        switch (code) {
            case VOLUME_UP:
            case VOLUME_DOWN:
                flashLights(); // Kiosk Satellite changes the volume itself.
                break;
            case STAR:
                flashLights();
                if (firstPress) toggleScreensaver();
                break;
            case WAVE_UP:
            case WAVE_DOWN:
            case WAVE_LEFT:
            case WAVE_RIGHT:
                flashLights();
                if (firstPress) wave(code);
                break;
            default:
                break;
        }
    }

    @Override public void stop() {
        if (lights != null) {
            if (lightsOff != null) lightsOff.cancel(false);
            switchLights(false);
            lights.shutdown(); // Still runs the switch-off queued above.
        }
        lights = null;
        lightsOff = null;
        watchingProximity = false;
        synchronized (this) {
            host = null;
            lightError = commandError = shownStatus = null;
        }
    }

    private void wave(int code) {
        long now = System.nanoTime() / 1000000L;
        if (now - lastWave < WAVE_PAUSE_MS) return;
        lastWave = now;
        if (code == WAVE_UP) { host.fireTrigger("waveUp"); return; }
        if (code == WAVE_DOWN) { host.fireTrigger("waveDown"); return; }
        run((code == WAVE_LEFT) != swapWaves ? "nextScreensaverSlide" : "previousScreensaverSlide");
    }

    private void toggleScreensaver() {
        host.executeCommand("isScreensaverActive", Collections.<String, Object>emptyMap(), new PluginHost.CommandCallback() {
            @Override public void onResult(boolean ok, Object data, String error) {
                if (!ok) setCommandError("isScreensaverActive: " + error);
                else run(Boolean.TRUE.equals(data) ? "stopScreensaver" : "startScreensaver");
            }
        });
    }

    private void run(final String command) {
        PluginHost current = host;
        if (current == null) return;
        current.executeCommand(command, Collections.<String, Object>emptyMap(), new PluginHost.CommandCallback() {
            @Override public void onResult(boolean ok, Object data, String error) {
                setCommandError(ok ? null : command + ": " + error);
            }
        });
    }

    private void flashLights() {
        if (lights == null) return;
        if (lightsOff != null) lightsOff.cancel(false);
        switchLights(true);
        lightsOff = lights.schedule(new Runnable() {
            @Override public void run() { setLights(false); }
        }, lightSeconds, TimeUnit.SECONDS);
    }

    private void switchLights(final boolean on) {
        lights.execute(new Runnable() {
            @Override public void run() { setLights(on); }
        });
    }

    private void setLights(boolean on) {
        try {
            ButtonLights.set(on);
            setLightError(null);
        } catch (Exception error) {
            setLightError("Button lights: " + error);
        }
    }

    private synchronized void setLightError(String error) {
        lightError = error;
        showStatus();
    }

    private synchronized void setCommandError(String error) {
        commandError = error;
        showStatus();
    }

    /** Shows the current error, or the normal status once everything works again. */
    private synchronized void showStatus() {
        if (host == null) return;
        String error = lightError != null ? lightError : commandError;
        String message = error != null ? error : READY;
        if (message.equals(shownStatus)) return;
        shownStatus = message;
        host.status(message, error != null);
    }
}
