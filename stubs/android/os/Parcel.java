package android.os;

import java.util.ArrayList;
import java.util.List;

/** Compile-time stand-in for Android's Parcel. It records writes so the tests can check them. */
public final class Parcel {
    public final List<Object> written = new ArrayList<>();

    public static Parcel obtain() { return new Parcel(); }
    public final void recycle() {}
    public final void writeInterfaceToken(String name) { written.add(name); }
    public final void writeInt(int value) { written.add(value); }
    public final void readException() {}
}
