package com.jonathancruzate.metamusevoicemodeshortcut;

import android.app.Activity;
import android.app.KeyguardManager;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

/**
 * UnlockActivity — the locked-screen trampoline (v1.8.0,
 * the user 2026-11-12 00:14 EST: a trigger on a locked phone
 * should "try to unlock the phone and then lock it again").
 * Twin of Muse Device Assistance v1.19's UnlockActivity —
 * same mechanism in this app's own package.
 *
 * Declared show-when-locked + turn-screen-on, so starting it
 * wakes the display and shows over the keyguard. It asks the
 * system to dismiss the keyguard (instant for swipe locks and
 * Extend Unlock trusted states; a secure lock raises the
 * credential prompt, which the user can clear with a
 * fingerprint — automation never touches credentials). A poll
 * decides: unlocked within 15 s → the deferred launch
 * continues and VoiceState.weUnlockedPhone is set (the hunt's
 * end re-locks); still locked → the trigger aborts quietly
 * with the switch untouched, instead of hunting a locked
 * screen.
 */
public class UnlockActivity extends Activity {

    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean done = false;
    private int polls = 0;
    private static final int MAX_POLLS = 30; // 30 x 500 ms = 15 s

    public static boolean isLocked(Context ctx) {
        try {
            KeyguardManager km = (KeyguardManager)
                    ctx.getSystemService(Context.KEYGUARD_SERVICE);
            return km != null && km.isKeyguardLocked();
        } catch (Exception ignored) {
            return false;
        }
    }

    public static void start(Context ctx) {
        Intent i = new Intent(ctx, UnlockActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        ctx.startActivity(i);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!isLocked(this)) {
            succeed();
            return;
        }
        try {
            KeyguardManager km = (KeyguardManager)
                    getSystemService(Context.KEYGUARD_SERVICE);
            if (km != null) {
                km.requestDismissKeyguard(this,
                        new KeyguardManager.KeyguardDismissCallback() {
                            @Override
                            public void onDismissSucceeded() {
                                succeed();
                            }
                            @Override
                            public void onDismissError() {}
                            @Override
                            public void onDismissCancelled() {}
                        });
            }
        } catch (Exception ignored) {
            // fall through to the poll
        }
        handler.postDelayed(poll, 500);
    }

    private final Runnable poll = new Runnable() {
        @Override
        public void run() {
            if (done) return;
            if (!isLocked(UnlockActivity.this)) {
                succeed();
                return;
            }
            if (++polls >= MAX_POLLS) {
                fail();
                return;
            }
            handler.postDelayed(this, 500);
        }
    };

    private void succeed() {
        if (done) return;
        done = true;
        VoiceState.weUnlockedPhone = true;
        VoiceState.unlockInFlight = false;
        if (VoiceState.pendingToggle) {
            VoiceState.pendingToggle = false;
            VoiceLauncher.toggle(getApplicationContext());
        }
        finish();
    }

    private void fail() {
        if (done) return;
        done = true;
        VoiceState.unlockInFlight = false;
        VoiceState.pendingToggle = false;
        // Nothing to leave untouched: toggle() arms nothing before
        // the unlock gate, and there is no stored state — an aborted
        // trigger simply never happened, and the next trigger
        // decides fresh from the live screen.
        finish();
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacks(poll);
        super.onDestroy();
    }
}
