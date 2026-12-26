// SPDX-License-Identifier: Apache-2.0
package me.jxl.kiosk.plugins;
import java.util.Map;
public interface PluginHost {
    interface CommandCallback { void onResult(boolean ok, Object data, String error); }
    void executeCommand(String command, Map<String, Object> arguments, CommandCallback callback);
    void subscribe(String event);
    void unsubscribe(String event);
    void fireTrigger(String id);
    void status(String message, boolean error);
}
