// SPDX-License-Identifier: Apache-2.0
package io.github.lamiskin.lenovosmartframecontrols;

import android.os.IBinder;
import android.os.Parcel;

/** Talks to the "led" system service in Lenovo's firmware, as the stock app does. */
final class ButtonLights {
    private static final String INTERFACE = "android.os.ILedService";
    private static final int SET_ON = 1, SET_OFF = 2;
    private static final int LEVEL = 100; // The level the stock app uses.

    private ButtonLights() {}

    static void set(boolean on) throws Exception {
        IBinder service = (IBinder) Class.forName("android.os.ServiceManager")
            .getMethod("getService", String.class).invoke(null, "led");
        if (service == null) throw new IllegalStateException("the frame's light service was not found");
        Parcel data = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        try {
            data.writeInterfaceToken(INTERFACE);
            if (on) data.writeInt(LEVEL);
            if (!service.transact(on ? SET_ON : SET_OFF, data, reply, 0)) {
                throw new IllegalStateException("the frame's light service does not support this call");
            }
            reply.readException();
        } finally {
            reply.recycle();
            data.recycle();
        }
    }
}
