package com.jonathancruzate.metamusevoicemodeshortcut;

import android.accessibilityservice.AccessibilityService;
import android.os.Handler;
import android.os.Looper;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;

import java.util.List;

/** The accessibility trick, lifted from Muse for Android Auto
 *  (DriveAccessibilityService v2.1/v2.0) — and, since v1.9.0, the
 *  toggle's decision-maker.
 *
 *  STATELESS TOGGLE (the user's orders, 2026-12-11): there is no
 *  stored on/off state anywhere. A trigger arms ONE hunt
 *  (VoiceState.awaitingToggle) and opens Muse. When the Muse
 *  window is readable, the hunt decides from what is live on
 *  screen:
 *    - voice-session UI present (the session markers below, the
 *      same set Muse Device Assistance v1.5.2 verified live)
 *      -> this trigger ENDS the session: tap the end-call button
 *         (fallback Back -> Home).
 *    - no session UI -> this trigger STARTS a session: tap
 *      Muse's own voice button (hatch://voice is
 *      TrustedCaller-gated to Meta-signed apps, so the tap is
 *      the only way in).
 *  The decision latches in memory for this hunt only
 *  (VoiceState.toggleDecided / toggleEnding) so retries pursue
 *  one direction; it is cleared when the hunt resolves and is
 *  never persisted.
 *
 *  Hunt candidates (REA-derived, identical to Muse Drive):
 *    voice: view-ids hatch_voice_button / voice_button /
 *           voice_call_button / start_voice_button, then exact
 *           labels "Voice call" / "Start voice call" / "Voice mode"
 *           / "Voice" / "Talk"
 *    session markers: view-ids hatch-voice-end-call-button /
 *           hatch-voice-call-connected / hatch-floating-call-controls
 *           / end_voice_button / end_call_button / voice_end_call,
 *           then exact labels "End voice call" / "Mute voice call"
 *    end:   the marker view-ids, then exact labels "End call" /
 *           "End voice call" / "Hang up" / "Leave call" / "End"
 *  The hunt retries for ~9s while the UI renders; a short buzz
 *  confirms a start tap landed, a double buzz an end. The service
 *  does nothing at all unless a trigger armed a hunt, and only
 *  ever inspects the Muse window. */
public class VoiceAccessibilityService extends AccessibilityService {

    public static volatile VoiceAccessibilityService instance;

    private final Handler handler = new Handler(Looper.getMainLooper());

    @Override
    protected void onServiceConnected() {
        instance = this;
    }

    @Override
    public void onDestroy() {
        if (instance == this) instance = null;
        super.onDestroy();
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event == null || event.getPackageName() == null
                || !"com.facebook.aura".contentEquals(event.getPackageName())) {
            return;
        }
        if (VoiceState.awaitingToggle) scheduleToggleHunt();
    }

    @Override
    public void onInterrupt() {}

    /** Kick from VoiceLauncher.toggle(): covers the case where
     *  Muse was already foreground and its re-launch emits no
     *  fresh window event. Single-flight with the event path. */
    public void beginToggleHunt() {
        if (VoiceState.awaitingToggle) scheduleToggleHunt();
    }

    // ---- the one hunt ----

    private int huntAttempts = 0;
    private boolean huntRunning = false;
    private final Runnable huntStep = new Runnable() {
        @Override
        public void run() {
            if (!VoiceState.awaitingToggle) {
                huntRunning = false;
                return;
            }
            AccessibilityNodeInfo root = museRoot();
            if (root != null) {
                if (!VoiceState.toggleDecided) {
                    VoiceState.toggleEnding = isVoiceSessionLive(root);
                    VoiceState.toggleDecided = true;
                    if (VoiceState.toggleEnding) {
                        // Double buzz = ending, as before.
                        VoiceLauncher.buzz(VoiceAccessibilityService.this, 120);
                        final Handler h = handler;
                        h.postDelayed(new Runnable() {
                            @Override public void run() {
                                VoiceLauncher.buzz(VoiceAccessibilityService.this, 120);
                            }
                        }, 200);
                    }
                }
                boolean tapped = VoiceState.toggleEnding
                        ? tryTapEndButton(root)
                        : tryTapVoiceButton(root);
                if (tapped) {
                    boolean ending = VoiceState.toggleEnding;
                    VoiceState.clearHunt();
                    huntRunning = false;
                    if (ending) {
                        maybeRelock();
                    } else {
                        VoiceLauncher.buzz(VoiceAccessibilityService.this, 80);
                        // v1.8.0: if we unlocked the phone for this
                        // start, lock it again once the session has
                        // had a moment to settle.
                        if (VoiceState.weUnlockedPhone) {
                            handler.postDelayed(new Runnable() {
                                @Override public void run() { maybeRelock(); }
                            }, 3000);
                        }
                    }
                    return;
                }
            }
            huntAttempts++;
            if (huntAttempts >= 10) { // ~9s of retries, then stop
                boolean ending = VoiceState.toggleDecided && VoiceState.toggleEnding;
                VoiceState.clearHunt();
                huntRunning = false;
                if (ending) {
                    // End fallback chain, as before: Back -> Home.
                    performGlobalAction(GLOBAL_ACTION_BACK);
                    handler.postDelayed(new Runnable() {
                        @Override public void run() {
                            performGlobalAction(GLOBAL_ACTION_HOME);
                            maybeRelock();
                        }
                    }, 600);
                } else {
                    // Start hunt found no voice button (or the Muse
                    // window never became readable): nothing was
                    // tapped and nothing is stored, so the next
                    // trigger decides fresh from the live screen.
                    maybeRelock();
                }
                return;
            }
            handler.postDelayed(this, 900);
        }
    };

    private void scheduleToggleHunt() {
        if (huntRunning) return;
        huntRunning = true;
        huntAttempts = 0;
        handler.postDelayed(huntStep, 400);
    }

    // ---- live-session detection ----

    private static final String[] SESSION_IDS = {
            "com.facebook.aura:id/hatch-voice-end-call-button",
            "com.facebook.aura:id/hatch-voice-call-connected",
            "com.facebook.aura:id/hatch-floating-call-controls",
            "com.facebook.aura:id/end_voice_button",
            "com.facebook.aura:id/end_call_button",
            "com.facebook.aura:id/voice_end_call",
    };
    private static final String[] SESSION_LABELS = {"End voice call", "Mute voice call", "End call", "Hang up", "Leave call"};

    /** True when the Muse window shows a live voice session.
     *  Detection only — this never clicks. */
    private boolean isVoiceSessionLive(AccessibilityNodeInfo root) {
        for (String id : SESSION_IDS) {
            List<AccessibilityNodeInfo> nodes = root.findAccessibilityNodeInfosByViewId(id);
            if (nodes != null && !nodes.isEmpty()) return true;
        }
        for (String label : SESSION_LABELS) {
            if (findByLabel(root, label) != null) return true;
        }
        return false;
    }

    // ---- taps ----

    private boolean tryTapVoiceButton(AccessibilityNodeInfo root) {
        String[] ids = {
                "com.facebook.aura:id/hatch_voice_button",
                "com.facebook.aura:id/voice_button",
                "com.facebook.aura:id/voice_call_button",
                "com.facebook.aura:id/start_voice_button",
        };
        for (String id : ids) {
            List<AccessibilityNodeInfo> nodes = root.findAccessibilityNodeInfosByViewId(id);
            if (nodes != null && !nodes.isEmpty() && clickNode(nodes.get(0))) return true;
        }
        String[] labels = {"Voice call", "Start voice call", "Voice mode", "Voice", "Talk"};
        return tapByLabel(root, labels);
    }

    private static final String[] END_TAP_IDS = {
            "com.facebook.aura:id/hatch-voice-end-call-button",
            "com.facebook.aura:id/end_voice_button",
            "com.facebook.aura:id/end_call_button",
            "com.facebook.aura:id/voice_end_call",
    };

    private boolean tryTapEndButton(AccessibilityNodeInfo root) {
        for (String id : END_TAP_IDS) {
            List<AccessibilityNodeInfo> nodes = root.findAccessibilityNodeInfosByViewId(id);
            if (nodes != null && !nodes.isEmpty() && clickNode(nodes.get(0))) return true;
        }
        String[] labels = {"End call", "End voice call", "Hang up", "Leave call", "End"};
        return tapByLabel(root, labels);
    }

    // ---- shared helpers ----

    /** Re-lock (v1.8.0): only when WE unlocked the phone for this
     *  trigger — restores the locked state the user left it in. */
    private void maybeRelock() {
        if (!VoiceState.weUnlockedPhone) return;
        VoiceState.weUnlockedPhone = false;
        try {
            performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN);
        } catch (Exception ignored) {}
    }

    private AccessibilityNodeInfo museRoot() {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null || root.getPackageName() == null
                || !"com.facebook.aura".contentEquals(root.getPackageName())) {
            return null;
        }
        return root;
    }

    private AccessibilityNodeInfo findByLabel(AccessibilityNodeInfo root, String label) {
        List<AccessibilityNodeInfo> nodes = root.findAccessibilityNodeInfosByText(label);
        if (nodes != null) {
            for (AccessibilityNodeInfo n : nodes) {
                CharSequence t = n.getText();
                CharSequence d = n.getContentDescription();
                if ((t != null && label.equalsIgnoreCase(t.toString()))
                        || (d != null && label.equalsIgnoreCase(d.toString()))) {
                    return n;
                }
            }
        }
        return searchByDescriptionNode(root, label);
    }

    private AccessibilityNodeInfo searchByDescriptionNode(AccessibilityNodeInfo node, String label) {
        if (node == null) return null;
        CharSequence desc = node.getContentDescription();
        if (desc != null && label.equalsIgnoreCase(desc.toString())) {
            return node;
        }
        for (int i = 0; i < node.getChildCount(); i++) {
            AccessibilityNodeInfo found = searchByDescriptionNode(node.getChild(i), label);
            if (found != null) return found;
        }
        return null;
    }

    private boolean tapByLabel(AccessibilityNodeInfo root, String[] labels) {
        for (String label : labels) {
            AccessibilityNodeInfo n = findByLabel(root, label);
            if (n != null && clickNode(n)) return true;
        }
        return false;
    }

    private boolean clickNode(AccessibilityNodeInfo node) {
        AccessibilityNodeInfo n = node;
        while (n != null) {
            if (n.isClickable()) {
                return n.performAction(AccessibilityNodeInfo.ACTION_CLICK);
            }
            n = n.getParent();
        }
        return false;
    }
}
