package android.os;

/** Test double for the hidden Android class the plugin finds by reflection. */
public final class ServiceManager {
    public static IBinder led;

    public static IBinder getService(String name) { return "led".equals(name) ? led : null; }
}
