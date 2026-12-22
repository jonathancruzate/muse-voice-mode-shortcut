package com.jonathancruzate.metamusevoicemodeshortcut;

import android.content.Context;
import android.os.Binder;
import android.os.IBinder;
import android.os.Parcel;
import android.os.RemoteException;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.MotionEvent;

import java.lang.reflect.Method;

import rikka.shizuku.SystemServiceHelper;

/**
 * BoostUserService, v1.11.0: the Shizuku UserService half of the
 * OPTIONAL boost tier (suite pattern: Muse Device Assistance
 * v1.57.0, docs/v1.57.0-shizuku-boost-2026-12-22.md there).
 *
 * Shizuku instantiates this class in a shell-identity process
 * (uid 2000 when Shizuku was started over wireless debugging) and
 * hands its binder to ShizukuBoost in the app process. The surface
 * is deliberately NARROW and sized to what this app actually
 * does: three fixed verbs (ping, tap one point, key). The key
 * verb accepts only KEYCODE_BACK and KEYCODE_HOME, the two keys
 * the end-of-session fallback chain uses, re-checked here so
 * this process never trusts the caller. There is no shell verb,
 * no argv, no swipe, no force-stop, and no reflection-by-name
 * verb: a caller holding this binder can tap a point and press
 * Back or Home, nothing more.
 *
 * Hand-written Binder stub (the raw build has no AIDL step): the
 * descriptor + transaction codes below are the whole contract,
 * shared with ShizukuBoost through these constants.
 */
public class BoostUserService extends Binder {

    public static final String DESCRIPTOR =
            "com.jonathancruzate.metamusevoicemodeshortcut.IBoostService";
    public static final int TX_PING = IBinder.FIRST_CALL_TRANSACTION;
    public static final int TX_TAP = IBinder.FIRST_CALL_TRANSACTION + 1;
    public static final int TX_KEY = IBinder.FIRST_CALL_TRANSACTION + 2;
    /** Shizuku's reserved UserService destroy transaction. */
    private static final int TX_DESTROY = 16777114;

    @SuppressWarnings("unused")
    private final Context context;

    /** Shizuku instantiates with a Context constructor. */
    public BoostUserService(Context context) {
        this.context = context;
        attachInterface(null, DESCRIPTOR);
    }

    /** Called by Shizuku when the service is unbound for good. */
    public void destroy() {
        System.exit(0);
    }

    @Override
    protected boolean onTransact(int code, Parcel data, Parcel reply,
                                 int flags) throws RemoteException {
        if (code == TX_DESTROY) {
            destroy();
            return true;
        }
        if (code < TX_PING || code > TX_KEY) {
            return super.onTransact(code, data, reply, flags);
        }
        data.enforceInterface(DESCRIPTOR);
        String detail;
        boolean ok;
        try {
            switch (code) {
                case TX_PING:
                    detail = "uid=" + android.os.Process.myUid()
                            + " pid=" + android.os.Process.myPid();
                    ok = true;
                    break;
                case TX_TAP: {
                    int x = data.readInt(), y = data.readInt();
                    detail = tap(x, y);
                    ok = detail == null;
                    if (ok) detail = "injected tap " + x + "," + y;
                    break;
                }
                case TX_KEY: {
                    int keyCode = data.readInt();
                    detail = key(keyCode);
                    ok = detail == null;
                    if (ok) detail = "injected key " + keyCode;
                    break;
                }
                default:
                    detail = "unknown verb";
                    ok = false;
            }
        } catch (Exception e) {
            ok = false;
            detail = e.getClass().getSimpleName() + ": " + e.getMessage();
        }
        if (reply != null) {
            reply.writeNoException();
            reply.writeInt(ok ? 1 : 0);
            reply.writeString(detail == null ? "" : detail);
        }
        return true;
    }

    // ---- input injection (shell identity holds INJECT_EVENTS) ----

    private Object inputManager;
    private Method injectMethod;

    private synchronized boolean ensureInput() {
        if (injectMethod != null) return true;
        // Route A: IInputManager system service binder.
        try {
            IBinder b = SystemServiceHelper.getSystemService("input");
            Class<?> stub = Class.forName("android.hardware.input.IInputManager$Stub");
            Method asInterface = stub.getMethod("asInterface", IBinder.class);
            Object mgr = asInterface.invoke(null, b);
            Method m = mgr.getClass().getMethod("injectInputEvent",
                    android.view.InputEvent.class, int.class);
            m.setAccessible(true);
            inputManager = mgr;
            injectMethod = m;
            return true;
        } catch (Exception ignored) {}
        // Route B: InputManager.getInstance() (hidden static).
        try {
            Class<?> cls = Class.forName("android.hardware.input.InputManager");
            Method getInstance = cls.getDeclaredMethod("getInstance");
            getInstance.setAccessible(true);
            Object mgr = getInstance.invoke(null);
            Method m = cls.getDeclaredMethod("injectInputEvent",
                    android.view.InputEvent.class, int.class);
            m.setAccessible(true);
            inputManager = mgr;
            injectMethod = m;
            return true;
        } catch (Exception ignored) {}
        return false;
    }

    private boolean inject(android.view.InputEvent ev, int mode) {
        if (!ensureInput()) return false;
        try {
            Object r = injectMethod.invoke(inputManager, ev, mode);
            return !(r instanceof Boolean) || (Boolean) r;
        } catch (Exception e) {
            return false;
        }
    }

    private static MotionEvent motion(long down, long at, int action, float x, float y) {
        MotionEvent ev = MotionEvent.obtain(down, at, action, x, y, 0);
        ev.setSource(InputDevice.SOURCE_TOUCHSCREEN);
        return ev;
    }

    /** Null on success, typed reason otherwise. */
    private String tap(int x, int y) {
        if (x < 0 || y < 0 || x > 10000 || y > 10000) {
            return "tap_out_of_range";
        }
        long now = android.os.SystemClock.uptimeMillis();
        // Mode 1 = INJECT_INPUT_EVENT_MODE_WAIT_FOR_RESULT.
        boolean down = inject(motion(now, now, MotionEvent.ACTION_DOWN, x, y), 1);
        boolean up = inject(motion(now, now + 60, MotionEvent.ACTION_UP, x, y), 1);
        return (down && up) ? null : "inject_refused";
    }

    /** Back and Home only, re-checked here. Null on success. */
    private String key(int keyCode) {
        if (keyCode != KeyEvent.KEYCODE_BACK
                && keyCode != KeyEvent.KEYCODE_HOME) {
            return "key_not_allowlisted";
        }
        long now = android.os.SystemClock.uptimeMillis();
        boolean down = inject(new KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0), 1);
        boolean up = inject(new KeyEvent(now, now + 40, KeyEvent.ACTION_UP, keyCode, 0), 1);
        return (down && up) ? null : "inject_refused";
    }
}
