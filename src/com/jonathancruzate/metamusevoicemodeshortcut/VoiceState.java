package com.jonathancruzate.metamusevoicemodeshortcut;

/** Transient flags for ONE in-flight toggle trigger. Nothing here
 *  is stored, persisted, or remembered between triggers.
 *
 *  NO STORED STATE (the user's order, 2026-12-11 — "No stored
 *  state is necessary"): up to v1.8.2 the toggle decided its
 *  direction from a SharedPreferences flag (`voice_state/
 *  session_active`) written at tap time. That flag is a second,
 *  stale copy of a fact the phone already knows — whether a Muse
 *  voice session is live — and the two diverged whenever a session
 *  ended inside Muse, Muse crashed, or the accessibility service
 *  was off at tap time. The symptom he hit on 2026-12-11: a press
 *  meant to start a session read the stale ON flag, took the OFF
 *  path, and toasted "Turning off needs the ... accessibility
 *  service enabled". Since v1.9.0 the toggle stores nothing: it
 *  opens Muse, looks at the live Muse window, and decides from
 *  what is actually on screen (session UI present -> end it;
 *  absent -> start it).
 *
 *  What remains is per-trigger working memory only, all in-memory
 *  and all cleared when the hunt resolves:
 *    awaitingToggle — a toggle hunt is armed.
 *    toggleDecided / toggleEnding — the live decision for THIS
 *      hunt, latched on the first readable Muse window so retries
 *      keep pursuing the same direction for this one trigger.
 *  If the process dies mid-hunt the flags die with it, which is
 *  correct: the hunt dies too (the accessibility service is in
 *  this process), and the next trigger decides fresh.
 *
 *  (hatch://voice is TrustedCaller-gated to Meta-signed apps; the
 *  accessibility tap is the only way in — same trick as Muse for
 *  Android Auto.) */
public final class VoiceState {

    public static volatile boolean awaitingToggle = false;
    public static volatile boolean toggleDecided = false;
    public static volatile boolean toggleEnding = false;

    /** Locked-screen gate (v1.8.0, the user 2026-11-12 00:14 EST —
     *  "if my screen is locked it should ... try to unlock the
     *  phone and then lock it again"): a trigger that finds the
     *  keyguard locked defers into UnlockActivity (wake +
     *  requestDismissKeyguard + poll) and continues only once the
     *  phone is actually unlocked; weUnlockedPhone marks that WE
     *  opened it, so the hunt's end re-locks. Mirrors Muse Device
     *  Assistance v1.19 — same mechanism, shared behavior.
     *  In-memory only. */
    public static volatile boolean unlockInFlight = false;
    public static volatile boolean pendingToggle = false;
    public static volatile boolean weUnlockedPhone = false;

    private VoiceState() {}

    /** Clear the per-trigger hunt flags (hunt resolved or aborted). */
    public static void clearHunt() {
        awaitingToggle = false;
        toggleDecided = false;
        toggleEnding = false;
    }
}
