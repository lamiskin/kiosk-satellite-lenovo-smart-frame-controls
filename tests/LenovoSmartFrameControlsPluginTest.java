// SPDX-License-Identifier: Apache-2.0
import android.os.IBinder;
import android.os.Parcel;
import android.os.ServiceManager;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import io.github.lamiskin.lenovosmartframecontrols.LenovoSmartFrameControlsPlugin;
import me.jxl.kiosk.plugins.PluginHost;

/** Runs the plugin against a fake host and a fake light service. */
public final class LenovoSmartFrameControlsPluginTest {
    static final int WAVE_DOWN = 249, WAVE_UP = 250, WAVE_LEFT = 251, WAVE_RIGHT = 252, STAR = 255, VOLUME_UP = 115;

    static final class FakeHost implements PluginHost {
        final List<String> commands = new ArrayList<>(), triggers = new ArrayList<>(), events = new ArrayList<>(), errors = new CopyOnWriteArrayList<>();
        boolean screensaver, failCommands;
        volatile String status;

        @Override public void executeCommand(String command, Map<String, Object> arguments, CommandCallback callback) {
            if (command.equals("isScreensaverActive")) { callback.onResult(true, screensaver, null); return; }
            commands.add(command);
            if (failCommands) callback.onResult(false, null, "failed");
            else callback.onResult(true, true, null);
        }
        @Override public void subscribe(String event) { events.add(event); }
        @Override public void unsubscribe(String event) { events.remove(event); }
        @Override public void fireTrigger(String id) { triggers.add(id); }
        @Override public void status(String message, boolean error) { status = message; if (error) errors.add(message); }
    }

    static final List<String> lights = new CopyOnWriteArrayList<>();
    static FakeHost host;
    static LenovoSmartFrameControlsPlugin plugin;

    public static void main(String[] args) throws Exception {
        wavesChangePhotos();
        swappedWavesChangePhotosTheOtherWay();
        oneSweepCountsOnce();
        verticalWavesFireTriggers();
        starTogglesTheScreensaver();
        heldStarTogglesOnce();
        volumeOnlyLightsTheButtons();
        releasesAndOtherKeysAreIgnored();
        lightsGoOutAfterTheSetTime();
        anotherTouchKeepsTheLightsOn();
        proximityFollowsItsSetting();
        stopTurnsTheLightsOff();
        missingLightServiceIsReported();
        unsupportedLightCallIsReported();
        commandErrorClearsOnSuccess();
        workingLightsKeepACommandError();
        System.out.println("All tests passed");
    }

    static void wavesChangePhotos() throws Exception {
        start(Collections.<String, Object>emptyMap());
        press(WAVE_LEFT);
        Thread.sleep(850);
        press(WAVE_RIGHT);
        check(host.commands, "nextScreensaverSlide", "previousScreensaverSlide");
        finish();
    }

    static void swappedWavesChangePhotosTheOtherWay() throws Exception {
        start(Collections.<String, Object>singletonMap("swapWaves", true));
        press(WAVE_LEFT);
        check(host.commands, "previousScreensaverSlide");
        finish();
    }

    static void oneSweepCountsOnce() throws Exception {
        start(Collections.<String, Object>emptyMap());
        press(WAVE_LEFT);
        press(WAVE_UP);
        press(WAVE_RIGHT);
        check(host.commands, "nextScreensaverSlide");
        check(host.triggers);
        finish();
    }

    static void verticalWavesFireTriggers() throws Exception {
        start(Collections.<String, Object>emptyMap());
        press(WAVE_UP);
        Thread.sleep(850);
        press(WAVE_DOWN);
        check(host.triggers, "waveUp", "waveDown");
        check(host.commands);
        finish();
    }

    static void starTogglesTheScreensaver() throws Exception {
        start(Collections.<String, Object>emptyMap());
        press(STAR);
        host.screensaver = true;
        press(STAR);
        check(host.commands, "startScreensaver", "stopScreensaver");
        finish();
    }

    static void heldStarTogglesOnce() throws Exception {
        start(Collections.<String, Object>emptyMap());
        key(STAR, "down", 0);
        key(STAR, "down", 1);
        key(STAR, "down", 2);
        check(host.commands, "startScreensaver");
        finish();
    }

    static void volumeOnlyLightsTheButtons() throws Exception {
        start(Collections.<String, Object>emptyMap());
        press(VOLUME_UP);
        Thread.sleep(100);
        check(host.commands);
        check(lights, "off", "on 100");
        finish();
    }

    static void releasesAndOtherKeysAreIgnored() throws Exception {
        start(Collections.<String, Object>emptyMap());
        key(STAR, "up", 0);
        press(30);
        Thread.sleep(100);
        check(host.commands);
        check(lights, "off");
        finish();
    }

    static void lightsGoOutAfterTheSetTime() throws Exception {
        start(Collections.<String, Object>singletonMap("lightSeconds", 1));
        press(STAR);
        Thread.sleep(500);
        check(lights, "off", "on 100");
        Thread.sleep(800);
        check(lights, "off", "on 100", "off");
        finish();
    }

    static void anotherTouchKeepsTheLightsOn() throws Exception {
        start(Collections.<String, Object>singletonMap("lightSeconds", 1));
        press(VOLUME_UP);
        Thread.sleep(600);
        press(VOLUME_UP);
        Thread.sleep(600);
        check(lights, "off", "on 100", "on 100");
        finish();
    }

    static void proximityFollowsItsSetting() throws Exception {
        start(Collections.<String, Object>emptyMap());
        check(host.events, "device.key", "detection.proximity");
        plugin.onEvent("ks.detection.proximity", Collections.<String, Object>singletonMap("held", false));
        Thread.sleep(100);
        check(lights, "off", "on 100");
        plugin.configure(Collections.<String, Object>singletonMap("lightOnApproach", false));
        check(host.events, "device.key");
        finish();
    }

    static void stopTurnsTheLightsOff() throws Exception {
        start(Collections.<String, Object>emptyMap());
        press(STAR);
        plugin.stop();
        Thread.sleep(100);
        check(lights, "off", "on 100", "off");
    }

    static void missingLightServiceIsReported() throws Exception {
        start(Collections.<String, Object>emptyMap());
        ServiceManager.led = null;
        press(STAR);
        Thread.sleep(100);
        if (host.errors.size() != 1) throw new AssertionError("Expected one error, got " + host.errors);
        check(host.commands, "startScreensaver");
        ServiceManager.led = ledService(true);
        press(STAR);
        Thread.sleep(100);
        checkStatus("Waiting for a touch or wave");
        plugin.stop();
    }

    static void unsupportedLightCallIsReported() throws Exception {
        start(Collections.<String, Object>emptyMap());
        ServiceManager.led = ledService(false);
        press(VOLUME_UP);
        Thread.sleep(100);
        if (!host.status.startsWith("Button lights: ")) throw new AssertionError("Unsupported call not reported: " + host.status);
        plugin.stop();
    }

    static void commandErrorClearsOnSuccess() throws Exception {
        start(Collections.<String, Object>emptyMap());
        host.failCommands = true;
        press(STAR);
        checkStatus("startScreensaver: failed");
        host.failCommands = false;
        press(STAR);
        checkStatus("Waiting for a touch or wave");
        plugin.stop();
    }

    static void workingLightsKeepACommandError() throws Exception {
        start(Collections.<String, Object>emptyMap());
        host.failCommands = true;
        press(STAR);
        press(VOLUME_UP);
        Thread.sleep(100);
        checkStatus("startScreensaver: failed");
        plugin.stop();
    }

    static void start(Map<String, Object> settings) throws Exception {
        lights.clear();
        ServiceManager.led = ledService(true);
        host = new FakeHost();
        plugin = new LenovoSmartFrameControlsPlugin();
        plugin.start(host, settings);
        Thread.sleep(50);
    }

    static IBinder ledService(final boolean supported) {
        return new IBinder() {
            @Override public boolean transact(int code, Parcel data, Parcel reply, int flags) {
                if (!"android.os.ILedService".equals(data.written.get(0))) throw new AssertionError("Wrong interface");
                if (supported) lights.add(code == 1 ? "on " + data.written.get(1) : "off");
                return supported;
            }
        };
    }

    static void checkStatus(String expected) {
        if (!expected.equals(host.status)) throw new AssertionError("Expected status " + expected + ", got " + host.status);
    }

    static void finish() throws Exception {
        plugin.stop();
        Thread.sleep(50);
        if (!host.errors.isEmpty()) throw new AssertionError("Unexpected errors: " + host.errors);
    }

    static void press(int scanCode) throws Exception {
        key(scanCode, "down", 0);
        key(scanCode, "up", 0);
    }

    static void key(int scanCode, String action, int repeat) throws Exception {
        Map<String, Object> payload = new HashMap<>();
        payload.put("scanCode", scanCode);
        payload.put("action", action);
        payload.put("repeat", repeat);
        plugin.onEvent("ks.device.key", payload);
    }

    static void check(List<String> actual, String... expected) {
        if (!actual.equals(Arrays.asList(expected))) throw new AssertionError("Expected " + Arrays.toString(expected) + ", got " + actual);
    }
}
