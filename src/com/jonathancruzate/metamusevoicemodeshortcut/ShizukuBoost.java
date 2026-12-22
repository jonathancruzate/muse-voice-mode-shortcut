package com.jonathancruzate.metamusevoicemodeshortcut;

import android.content.ComponentName;
import android.content.Context;
import android.content.ServiceConnection;
import android.content.pm.PackageManager;
import android.os.IBinder;
import android.os.Parcel;
import android.view.KeyEvent;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import rikka.shizuku.Shizuku;

/**
 * ShizukuBoost, v1.11.0: the OPTIONAL Shizuku boost tier (suite
 * pattern: Muse Device Assistance v1.57.0; Jonathan approved the
 * suite-wide rollout 2026-12-22).
 *
 * What the boost honestly buys THIS app, from its code: the
 * toggle still needs the accessibility service to READ the live
 * Muse window (session markers, button bounds); Shizuku cannot
 * replace that read, and the ACTION_ASSIST launch already works
 * ungated from a foreground activity. The fragile half is the
 * ACT: AccessibilityNodeInfo.ACTION_CLICK only lands when the
 * found node (or an ancestor) is clickable and honors the action.
 * With the boost on (Shizuku installed + running + granted to
 * this app), the hunt instead injects a real tap at the found
 * button's on-screen bounds center with shell identity, which
 * lands whether or not the node is clickable, and the
 * end-of-session Back then Home fallback prefers injected keys
 * over accessibility global actions. Any boost failure falls
 * back to the exact pre-boost accessibility path, so the switch
 * works fully without Shizuku.
 *
 * Guardrails: narrow UserService verbs only (BoostUserService:
 * ping, tap, Back/Home key), no generic shell passthrough ever,
 * the app never grants itself Shizuku access (Jonathan grants it
 * in Shizuku; the setup button only REQUESTS, and only shows
 * when Shizuku is installed and running but ungranted), no nag
 * when absent, and the last lane used is named in the setup
 * status. Nothing is persisted: last-lane is in-memory only,
 * like every other flag in this app.
 */
public final class ShizukuBoost {
    private ShizukuBoost() {}

    public static final String SHIZUKU_PKG = "moe.shizuku.privileged.api";

    // ---- detection ----------------------------------------------------

    public static final class State {
        public boolean installed;
        public boolean running;
        public boolean granted;
        public String shizukuVersion = "";
        public int serverVersion = -1;
        public int uid = -1;
        public boolean boostOn() { return installed && running && granted; }
    }

    /** Live detection; never throws, never prompts. */
    public static State state(Context ctx) {
        State s = new State();
        try {
            s.shizukuVersion = ctx.getPackageManager()
                    .getPackageInfo(SHIZUKU_PKG, 0).versionName;
            s.installed = true;
        } catch (PackageManager.NameNotFoundException e) {
            return s;
        } catch (Exception ignored) {
            return s;
        }
        try {
            s.running = Shizuku.pingBinder();
        } catch (Exception ignored) {
            s.running = false;
        }
        if (s.running) {
            try { s.granted = Shizuku.checkSelfPermission()
                    == PackageManager.PERMISSION_GRANTED; }
            catch (Exception ignored) {}
            try { s.serverVersion = Shizuku.getVersion(); }
            catch (Exception ignored) {}
            try { s.uid = Shizuku.getUid(); }
            catch (Exception ignored) {}
        }
        return s;
    }

    public static boolean boostOn(Context ctx) {
        return state(ctx).boostOn();
    }

    private static volatile String lastLane = "";
    private static volatile String lastVerb = "";

    /** Quiet setup-screen text. One line when absent, no nag. */
    public static String uiState(Context ctx) {
        State s = state(ctx);
        StringBuilder sb = new StringBuilder();
        if (!s.installed) {
            sb.append("Boost: off (Shizuku not installed, optional, "
                    + "everything works without it)");
            return sb.toString();
        }
        sb.append("Shizuku: installed ").append(s.shizukuVersion).append('\n');
        sb.append("Server: ").append(s.running ? "RUNNING" : "not running")
          .append('\n');
        sb.append("Access for this app: ")
          .append(s.granted ? "GRANTED" : "not granted").append('\n');
        sb.append("Boost: ").append(s.boostOn()
                ? "ON (taps and Back/Home prefer Shizuku injection, "
                        + "accessibility stays the fallback)"
                : "off");
        if (s.running) {
            sb.append('\n').append("Server version: ").append(s.serverVersion)
              .append(", uid: ").append(s.uid);
        }
        if (!lastLane.isEmpty()) {
            sb.append('\n').append("Last input lane: ").append(lastLane)
              .append(" (").append(lastVerb).append(')');
        }
        return sb.toString();
    }

    /**
     * One-tap grant REQUEST (the setup button). This only asks;
     * Jonathan approves in Shizuku. The app never grants itself.
     * Returns a typed reason when a request cannot be made.
     */
    public static String requestPermission(Context ctx) {
        State s = state(ctx);
        if (!s.installed) return "shizuku_not_installed";
        if (!s.running) return "shizuku_not_running";
        if (s.granted) return "already_granted";
        try {
            Shizuku.requestPermission(11101);
            return null;
        } catch (Exception e) {
            return "request_failed:" + e.getClass().getSimpleName();
        }
    }

    // ---- UserService binding -------------------------------------------

    private static volatile IBinder serviceBinder;
    private static volatile boolean binding;
    private static volatile CountDownLatch bindLatch;
    private static volatile boolean listenerRegistered;
    private static volatile Context appContext;

    private static final ServiceConnection CONNECTION = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder service) {
            serviceBinder = service;
            binding = false;
            CountDownLatch l = bindLatch;
            if (l != null) l.countDown();
        }

        @Override
        public void onServiceDisconnected(ComponentName name) {
            serviceBinder = null;
            binding = false;
        }
    };

    private static Shizuku.UserServiceArgs args(Context ctx) {
        return new Shizuku.UserServiceArgs(new ComponentName(
                ctx.getPackageName(), BoostUserService.class.getName()))
                .daemon(false)
                .tag("voice-boost")
                .version(1)
                .processNameSuffix("boost");
    }

    /**
     * Start binding the UserService if the boost is on. Safe on
     * the main thread: detection plus an async bind request only.
     * Called when the accessibility service connects, at every
     * toggle (so the binder is warm while Muse opens), and from
     * the setup screen. A sticky binder-received listener rebinds
     * if the Shizuku server (re)starts later.
     */
    public static void ensureBound(Context ctx) {
        try {
            appContext = ctx.getApplicationContext();
            if (!listenerRegistered) {
                listenerRegistered = true;
                Shizuku.addBinderReceivedListenerSticky(
                        new Shizuku.OnBinderReceivedListener() {
                            @Override public void onBinderReceived() {
                                Context c = appContext;
                                if (c != null) ensureBound(c);
                            }
                        });
            }
            IBinder b = serviceBinder;
            if (b != null && b.isBinderAlive()) return;
            serviceBinder = null;
            if (!boostOn(ctx)) return;
            synchronized (ShizukuBoost.class) {
                b = serviceBinder;
                if (b != null && b.isBinderAlive()) return;
                if (binding) return;
                binding = true;
                bindLatch = new CountDownLatch(1);
                try {
                    Shizuku.bindUserService(args(ctx), CONNECTION);
                } catch (Exception e) {
                    binding = false;
                }
            }
        } catch (Exception ignored) {}
    }

    /** Bound UserService binder, waiting briefly for an in-flight
     *  bind. BACKGROUND THREAD ONLY (the hunt's tap/key worker).
     *  Null when the boost is off or binding fails/times out. */
    private static IBinder service(Context ctx) {
        ensureBound(ctx);
        IBinder b = serviceBinder;
        if (b != null && b.isBinderAlive()) return b;
        try {
            CountDownLatch l = bindLatch;
            if (l != null) l.await(2, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        b = serviceBinder;
        return (b != null && b.isBinderAlive()) ? b : null;
    }

    /** One narrow verb over the UserService binder. Returns the
     *  service detail string; ok[0] carries success. Null return =
     *  boost unavailable (caller falls back to accessibility). */
    private static String call(Context ctx, int tx, int[] ints, boolean[] ok) {
        IBinder b = service(ctx);
        if (b == null) return null;
        Parcel data = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        try {
            data.writeInterfaceToken(BoostUserService.DESCRIPTOR);
            if (ints != null) for (int v : ints) data.writeInt(v);
            if (!b.transact(tx, data, reply, 0)) return null;
            reply.readException();
            ok[0] = reply.readInt() == 1;
            return reply.readString();
        } catch (Exception e) {
            serviceBinder = null;
            ok[0] = false;
            return "boost_call_failed:" + e.getClass().getSimpleName();
        } finally {
            data.recycle();
            reply.recycle();
        }
    }

    // ---- boosted input (prefer boost, fall back accessibility) ---------

    /** Tap in PIXELS via Shizuku injection. Null on success; a
     *  reason string when the boost cannot run it (caller falls
     *  back to the accessibility click). Background thread only. */
    public static String tapPx(Context ctx, int x, int y) {
        boolean[] ok = {false};
        String detail = call(ctx, BoostUserService.TX_TAP,
                new int[]{x, y}, ok);
        if (detail == null) return "shizuku_unavailable";
        if (ok[0]) {
            lastLane = "shizuku";
            lastVerb = "tap";
            return null;
        }
        return detail;
    }

    /** Boosted Back/Home key. Other names stay accessibility.
     *  Background thread only. */
    public static String key(Context ctx, String name) {
        int code;
        if ("back".equals(name)) code = KeyEvent.KEYCODE_BACK;
        else if ("home".equals(name)) code = KeyEvent.KEYCODE_HOME;
        else return "shizuku_key_unsupported";
        boolean[] ok = {false};
        String detail = call(ctx, BoostUserService.TX_KEY,
                new int[]{code}, ok);
        if (detail == null) return "shizuku_unavailable";
        if (ok[0]) {
            lastLane = "shizuku";
            lastVerb = "key:" + name;
            return null;
        }
        return detail;
    }

    /** Record that the accessibility lane carried an input. */
    public static void recordAccessibilityLane(String verb) {
        lastLane = "accessibility";
        lastVerb = verb;
    }
}
