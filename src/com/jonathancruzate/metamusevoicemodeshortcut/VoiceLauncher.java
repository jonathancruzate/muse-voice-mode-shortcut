package com.jonathancruzate.metamusevoicemodeshortcut;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.provider.Settings;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.widget.Toast;

/** The toggle — the ONLY entry point (Jonathan's orders,
 *  2026-12-11: no separate turning-on / turning-off functions,
 *  and no stored state). toggle() does not know or remember
 *  whether voice mode is on: it arms one hunt, opens Muse via
 *  ACTION_ASSIST (the ungated surface REA verified for Muse
 *  Drive), and the accessibility service decides from the live
 *  Muse window — session UI present means end it, absent means
 *  start it. See VoiceAccessibilityService. */
public final class VoiceLauncher {

    private VoiceLauncher() {}

    /** True when our accessibility service is enabled (running
     *  instance, or listed in the secure setting). */
    public static boolean isA11yEnabled(Context ctx) {
        if (VoiceAccessibilityService.instance != null) return true;
        try {
            String enabled = Settings.Secure.getString(ctx.getContentResolver(),
                    Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
            if (enabled == null) return false;
            String mine = new ComponentName(ctx,
                    VoiceAccessibilityService.class).flattenToString();
            return enabled.contains(mine);
        } catch (Exception e) {
            return false;
        }
    }

    public static void toggle(Context ctx) {
        // Warm the optional Shizuku boost binder while Muse opens
        // (v1.11.0); a no-op when Shizuku is absent or ungranted.
        ShizukuBoost.ensureBound(ctx);
        VoiceAccessibilityService a11y = VoiceAccessibilityService.instance;
        if (a11y == null) {
            // Without the service there is no hunt and no way to
            // read the live window, so there is nothing to flip.
            // One generic message: naming a direction here would
            // be guessing, because direction is decided on screen,
            // not in advance.
            Toast.makeText(ctx,
                    "Muse Voice Mode Shortcut needs its accessibility service enabled",
                    Toast.LENGTH_LONG).show();
            return;
        }
        // Locked-screen gate (v1.8.0): if the keyguard is locked,
        // defer into the unlock trampoline; its success path
        // re-enters toggle() once the phone is unlocked. Nothing
        // is armed yet at this point, so an aborted unlock leaves
        // nothing behind — there is no state to leave wrong.
        if (!VoiceState.unlockInFlight && UnlockActivity.isLocked(ctx)) {
            VoiceState.unlockInFlight = true;
            VoiceState.pendingToggle = true;
            UnlockActivity.start(ctx.getApplicationContext());
            return;
        }
        // Arm the hunt FIRST: the Muse window can appear before a
        // later arm would land.
        VoiceState.clearHunt();
        VoiceState.awaitingToggle = true;
        startClaudeAssist(ctx);
        // If Muse was already foreground, its window may not emit
        // a fresh event for the re-launch; kick the hunt directly
        // as well. The service's scheduler is single-flight, so
        // the event path and this kick never double-run.
        a11y.beginToggleHunt();
    }

    /** Open Muse via ACTION_ASSIST. Explicit component first,
     *  implicit ACTION_ASSIST as fallback. */
    public static void startClaudeAssist(Context ctx) {
        Intent explicit = new Intent(Intent.ACTION_ASSIST);
        explicit.setClassName("com.facebook.aura", "com.facebook.aura.main.AuraMainActivity");
        explicit.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            ctx.startActivity(explicit);
            return;
        } catch (Exception ignored) {
            // fall through to the implicit assist intent
        }
        Intent implicit = new Intent(Intent.ACTION_ASSIST);
        implicit.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            ctx.startActivity(implicit);
        } catch (Exception ignored) {
            // Muse not installed / not resolvable: undo the arming
            VoiceState.clearHunt();
        }
    }

    public static void buzz(Context ctx, long ms) {
        try {
            Vibrator v = (Vibrator) ctx.getSystemService(Context.VIBRATOR_SERVICE);
            if (v != null) v.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE));
        } catch (Exception ignored) {
        }
    }
}
