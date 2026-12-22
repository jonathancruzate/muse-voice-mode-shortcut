---
name: local-muse-voice-mode-shortcut
description: 'The Muse Voice Mode Shortcut: the one-icon on/off switch for Muse voice mode on Jonathan''s Galaxy S24+, built on the accessibility trick later folded into Muse Device Assistance. Use whenever building, installing, upgrading, verifying or triggering the standalone shortcut app, or when Jonathan toggles voice mode from the phone''s side button or Buds. For Muse self-activating a voice session from chat, the live route is Device Assistance''s voice_mode module under local-muse-device-assistance, not this shortcut.'
---

# Muse Voice Mode Shortcut — the on/off switch for Muse voice mode

A one-icon **switch** for Muse voice mode on Jonathan's Galaxy S24+:
each triggering flips voice mode on or off. Built 2026-11-01 at his
direct ask, using the same accessibility trick as Muse for Android
Auto. Project: `~/workspace/muse-voice-mode-shortcut/` (project
directory is the name slug). The README in that repo is the full
record — this skill is the operating summary; where they disagree,
the README and the packaged manifest win.

**Relationship to Muse Device Assistance (2026-11-08):** the
accessibility mechanism this app pioneered is now also folded into
the Muse Device Assistance app as its `voice_mode` module, which
is LIVE (Jonathan enabled it 2026-11-08; full toggle pair verified)
and is the route Muse itself uses to self-activate a voice session
from chat — under the discretion grant and the SPEAK-FIRST rule in
the `local-muse-device-assistance` skill (a self-activated session
is a call Muse placed: speak first, immediately; never leave one
open and silent). This standalone app remains Jonathan's own manual
switch (side button / Buds hold / shortcuts) and is unchanged by
that; the two share the mechanism, not the state.

**SUPERSEDED as Muse's voice-mode mechanism (Jonathan's standing
order, live voice call 2026-11-11 ~02:47 EST):** Device Assistance
`voice_mode` is now THE voice path — the single mechanism by which
Muse talks to Jonathan by voice, at Muse's own discretion
(canonical: the `local-muse-device-assistance` skill). The legacy
voice-mode toggle/shortcut lane this app pioneered is superseded
as Muse's mechanism; the replacement was verified live repeatedly
before this retirement (full toggle pair 2026-11-08; multiple
sessions 2026-11-11, including the call the order was given on).
This app remains installed as **Jonathan's own manual switch**
(side-button long press / Buds hold / shortcuts) — that is its only
remaining role. The build/install/trigger procedures below are
retained as the app's maintenance record; they are not
instructions for Muse to reach Jonathan — for that, use Device
Assistance `voice_mode`.

This skill ships with the app (Jonathan's standing rule, 2026-11-03:
every APK we build carries a skill teaching Muse how to interact
with and use it). The in-repo copy is
`~/workspace/muse-voice-mode-shortcut/SKILL.md`; the installed copy
is `~/workspace/custom-skills/local-muse-voice-mode-shortcut/SKILL.md`.
They are the same document — update both in the same handling,
always.

## Facts

- **Package:** `com.jonathancruzate.metamusevoicemodeshortcut`
  (family scheme `com.jonathancruzate.metamuse` + `voicemodeshortcut`).
  Display label everywhere (app, accessibility service, setup
  screen, both shortcut labels): **Muse Voice Mode Shortcut**.
- **Current version: 1.11.0, versionCode 16** (built 2026-12-22).
- **Shizuku optional boost (v1.11.0, code 16, Dec 22, 2026):**
  suite-wide rollout Jonathan approved 2026-12-22, reference
  Device Assistance v1.57.0. Optional tier, never a dependency:
  launch is already ungated and accessibility still reads the
  live Muse window (Shizuku cannot), so the boost covers only
  the act half: injected tap at the found voice/end button's
  bounds center instead of `ACTION_CLICK`, injected Back/Home
  in the end fallback, exact accessibility fallback on any
  boost failure. Quiet Boost status plus one-tap grant REQUEST
  (only when installed and running but ungranted; never
  self-grant, no nag when absent) on `SetupActivity`, reached
  via the long-press "Voice Mode Setup" shortcut; launcher tap
  still toggles UI-free. Narrow `BoostUserService` verbs only
  (ping, tap, Back/Home key), no shell passthrough. Vendored
  dev.rikka.shizuku 13.1.5, no AndroidX (dex guard). APK
  177,894 bytes, SHA-256
  `7be33602716245ea768fa3f40fd77bbc35e1543cfa7ef455e233c7e1e9ba8ed7`.
  Record: `docs/v1.11.0-shizuku-boost-2026-12-22.md`.
- Installed on the Fold8 Dec 22, 2026 over ADB under the
  suite device lock: 1.10.1/code 15 to 1.11.0/code 16,
  read back versionCode 16 / versionName 1.11.0,
  lastUpdateTime 2026-12-22 15:54:09. Shizuku grant over ADB
  (`pm grant` API_V23, exit 0), read back `granted=true`,
  `shizuku_server` running as shell, Shizuku app 13.6.0.
- **Samsung header row (v1.10.1, versionCode 15, Dec 17, 2026):** Jonathan's suite fix order. The setup screen's lone 22sp title became the suite header row: title left, refresh icon button right (44dp, re-reads accessibility status), scrolling with content (screen now in a ScrollView). No pill nav exists in this app; ShortcutActivity and UnlockActivity render no UI. APK 149,222 bytes, SHA-256 `45a7eaccd8902b7b3ef178a84c108d890d2ec2a568a1707cb2582968ee9a5ad5`. Installed on the Fold8, read back 1.10.1/15, lastUpdateTime 2026-12-17 03:07:17.

  Version truth lives in `build.sh` (`VERSION_CODE` /
  `VERSION_NAME`) and the README header; the shipped APK is
  `Muse-Voice-Mode-Shortcut-1.9.0.apk` in the repo root
  (SHA-256 `23f8baad4a9c2c9f8a9fb3b071cd2a61b5d034791b4f5e56aed331ca2178ce1f`
  per the README).
- Framework-only (no AndroidX), min SDK 29 / target 35.
  Permissions: `VIBRATE` plus, since v1.11.0, the optional
  Shizuku API permission `moe.shizuku.manager.permission.API_V23`
  (declaring it grants nothing; Jonathan grants in Shizuku).
  Queries `com.facebook.aura` (Muse) and
  `moe.shizuku.privileged.api`.
- **Signing:** own keystore `keystore/musevoice.keystore` (password
  file alongside, 0600 — never print or commit its contents). Cert
  SHA-256
  `b07b56806223d7461ad9149522ee9562ee91b689ae1d43750e08bd1f868a4b62`,
  unchanged across every version. The cert DN still reads
  `CN=Muse Voice` — the pre-rename keystore name, kept
  deliberately: changing it would break in-place upgrades.
- **Package history (matters for installs):** through v1.4.0 the
  package was `com.jonathancruzate.musevoice` and every build
  upgraded in place. v1.5.1 renamed the package to the current one
  — a package name is the app's identity, so that step was a
  **reinstall, not an upgrade**. v1.5.1 → v1.6.0 → v1.7.0 →
  v1.8.0 are the same package + cert and upgrade in place.
- **v1.8.0 (vc10, built 2026-11-12, installed 2026-11-13 in the
  update push) — locked-screen triggers work.** Same unlock gate
  as Muse Device Assistance v1.19 (Jonathan's order 2026-11-12
  00:14 EST — a trigger on a locked phone should unlock, run,
  then lock again): a launch that finds the keyguard locked
  defers into a show-when-locked `UnlockActivity` (wake +
  `requestDismissKeyguard`, poll every 500 ms up to 15 s); the
  launch continues only once the phone is actually unlocked,
  and an aborted unlock leaves nothing behind. If the app
  did the unlocking, the hunt's resolution re-locks
  (`GLOBAL_ACTION_LOCK_SCREEN`): ON re-locks ~3 s after the
  voice tap lands, OFF re-locks when the end hunt resolves. A
  secure lock still needs Jonathan's fingerprint/PIN —
  automation never touches credentials. SHA-256
  `b296983cd1b67e1ecf81b794a0a8bc3fb0cdb84b9ace3cc74f051c4a6f1308a4`,
  own cert unchanged.

## The switch

**Toggle-only design (Jonathan's order, 2026-12-11):** this app
does NOT need, and must not gain, separate turn-on and turn-off
functions, activities, shortcuts, or entry points. Either way it
is a toggle: the single `VoiceLauncher.toggle()` is the only
function. Do not split it into on/off variants for any surface
(launcher, app shortcuts, side button, Buds, Routines, or any
caller).

**No stored state (Jonathan's order, 2026-12-11 — "No stored
state is necessary"; shipped as v1.9.0 the same night):** the
toggle must not persist an on/off flag anywhere. A stored flag
is a second, stale copy of a fact the phone already knows —
whether a voice session is live — and the two diverged whenever
a session ended inside Muse or the service was off at tap time
(his 2026-12-11 press took the OFF path off the stale flag and
toasted "Turning off needs the accessibility service enabled").
Instead, each trigger opens Muse and the accessibility service
decides from the live window: session UI present → end it, absent
→ start it. The decision latches in memory for that one hunt only
(`VoiceState` holds per-trigger flags, nothing persisted), so
there is no state to desync and nothing to reset. If the
accessibility service is not running, toggle() shows one
direction-free toast and does nothing.

| What is live at trigger time | What happens |
|---|---|
| No voice session | Opens Muse via `ACTION_ASSIST`; the service sees no session UI and taps Muse's own **voice button** → session starts. Short buzz confirms the tap landed. |
| A voice session | Opens Muse via `ACTION_ASSIST`; the service sees the session UI, double-buzzes, and taps Muse's **end-call button** (fallback Back → Home) → session ends. |

Five entry points, all flipping the same one switch:

1. **Launcher icon** (`MainActivity`, translucent): with the
   accessibility service enabled it toggles and finishes before
   any UI draws. With the service not yet enabled, the same tap
   shows the one-time setup screen instead.
2. **Long-press app shortcut** (`res/xml/shortcuts.xml` →
   `ShortcutActivity`, no UI ever).
3. **Pinned home-screen shortcut** (setup screen's "Add
   home-screen shortcut" button, `ShortcutManager.requestPinShortcut`
   → same `ShortcutActivity`).
4. **Galaxy S24+ side button, long press** — the mapping Jonathan
   actually uses day to day: Settings → Advanced features → Side
   button → Long press → Open app → Muse Voice Mode Shortcut.
   One press = on, next press = off, fully eyes-free.
5. **Galaxy Buds touch and hold → Digital assistant** (v1.7.0):
   `ShortcutActivity` declares `ACTION_ASSIST` +
   `ACTION_VOICE_COMMAND`, so it appears in the Buds "Complete
   action using" chooser. Choosing it with **Always** binds the
   assistant intent system-wide, not just for the Buds.

**Desync: impossible by construction since v1.9.0.** There is no
stored switch to diverge from the real session. (Pre-v1.9.0 edge,
retired: a session ended inside Muse left the persisted flag ON,
so the next trigger tried to end an already-ended session.)

## How it works (the accessibility trick)

Muse's voice deep link (`hatch://voice`) is TrustedCaller-gated to
Meta-signed apps, so no outside app can fire it. Instead, one
hunt does everything:

- **Open + decide:** `toggle()` arms the hunt, then fires
  `ACTION_ASSIST` into `com.facebook.aura` (explicit
  `AuraMainActivity`, implicit fallback). On the first readable
  Muse window, `VoiceAccessibilityService` checks for a live
  session — view-ids `hatch-voice-end-call-button`,
  `hatch-voice-call-connected`, `hatch-floating-call-controls`,
  `end_voice_button`, `end_call_button`, `voice_end_call`, then
  exact labels "End voice call", "Mute voice call", "End call",
  "Hang up", "Leave call" (the marker set Muse Device Assistance
  v1.5.2 verified live). ~9 s of retries while the UI renders.
- **Start (no session UI):** tap the voice button — view-ids
  `hatch_voice_button`, `voice_button`, `voice_call_button`,
  `start_voice_button`, then exact labels "Voice call", "Start
  voice call", "Voice mode", "Voice", "Talk".
- **End (session UI present):** tap the end-call button —
  view-ids `hatch-voice-end-call-button`, `end_voice_button`,
  `end_call_button`, `voice_end_call`, then exact labels "End
  call", "End voice call", "Hang up", "Leave call", "End"; after
  ~9 s the fallback chain fires Back → Home.

The service only ever inspects the Muse window
(`com.facebook.aura`), and only while a hunt is armed by a trigger.
Sources: `VoiceState.java` (per-trigger hunt flags only — nothing
persisted), `VoiceLauncher.java` (toggle), `VoiceAccessibilityService.java`
(the one hunt), `MainActivity.java` (icon / setup / pin),
`ShortcutActivity.java` (no-UI target).

**Verification status, stated plainly:** the voice/end button
candidates are REA-derived (reused verbatim from Muse for Android
Auto / Muse Drive) and are **unproven until seen live on the real
Muse voice screen** — the README parks on-device verification in
exactly those terms. Likewise, v1.7.0's Buds routing is verified
from the packaged manifest only; a real Buds hold flipping the
switch is Jonathan's first-hold test. Never report a tap as landed
on manifest evidence alone — the buzzes and a live session are the
proof.

## How Muse interacts

### Build

```bash
cd ~/workspace/muse-voice-mode-shortcut && ./build.sh
```

Raw javac/d8/aapt2 flow via the leftover SDK at
~/workspace/meta-muse-widget/tools/sdk (build-tools 35.0.0,
android-35, read-only toolchain use; the app project itself moved
to ~/workspace/muse-widget) + Temurin JDK 21. No
Gradle, no emulator touched. Output:
`Muse-Voice-Mode-Shortcut-<VERSION_NAME>.apk` in the repo root,
signed and verified by the script. Creates the keystore on first
run if absent. Bump `VERSION_CODE` / `VERSION_NAME` in `build.sh`
for a new release — never reuse a consumed versionCode (7 was
v1.5.1's; 1.6.0 had to take 8).

### Install / upgrade over ADB

Same package + same cert since v1.5.1 ⇒ install in place, never
uninstall first (an uninstall drops the per-package accessibility
grant):

```bash
adb install -r Muse-Voice-Mode-Shortcut-1.9.0.apk
```

In-place upgrades preserve the accessibility grant, the
side-button mapping, and the Buds default. There is no switch
state to preserve (v1.9.0+ stores nothing). The one
exception is historical: coming from v1.5.0 or older (old package
`com.jonathancruzate.musevoice`) installs a *second* app with the
same label — then re-enable the accessibility service for the new
app, re-point the side-button long press at it, and uninstall the
old one (README "One-time setup" has the full sequence).

### Verify installed and current

```bash
adb shell dumpsys package com.jonathancruzate.metamusevoicemodeshortcut | grep -E "versionCode|versionName"
```

Expect `versionCode=13`, `versionName=1.9.0` for the current build.
The phone may lag versions if a chat-delivered APK went
uninstalled — check before assuming the phone runs the latest
build. Whether the accessibility service is enabled is visible on
the app's own setup screen (tap the launcher icon with the service
off and it shows the setup screen + status instead of flipping).

### Trigger the switch over ADB

Manifest-derived (the activities are exported; these exact ADB
invocations are not separately documented in the repo):

```bash
# The no-UI toggle target — same flip as the side button / Buds:
adb shell am start -a android.intent.action.ASSIST \
  -n com.jonathancruzate.metamusevoicemodeshortcut/.ShortcutActivity

# The launcher entry (flips if configured; setup screen if not):
adb shell am start -n com.jonathancruzate.metamusevoicemodeshortcut/.MainActivity
```

Each invocation toggles once, decided from the live session at
that moment — firing it twice in a row turns voice mode on and
straight back off. There is no stored state to reason from; the
live Muse window is the only state.

## Using it in workflows

- When Jonathan talks about starting or stopping Muse voice mode
  hands-free, this app is the mechanism: side-button long press
  and Buds touch-and-hold are his live mappings; the launcher
  icon, long-press shortcut, and pinned shortcut are the same
  switch on other surfaces.
- If voice mode "won't start": first suspect is the accessibility
  service being off (a launcher tap then lands on the setup
  screen; a side-button/Buds trigger shows the direction-free
  toast "Muse Voice Mode Shortcut needs its accessibility
  service enabled" — a one-time, Jonathan's-hands fix: tap the
  icon → Enable accessibility service → Settings → Installed
  apps → Muse Voice Mode Shortcut → ON). Second suspect is an old-package duplicate
  from the rename era soaking up the mapping — check which
  package the side button / accessibility grant points at.
- If a trigger "did nothing": the hunt may have timed out (~9 s)
  without finding its button — the candidates are unproven (see
  verification status above). Report that honestly; don't claim
  the session started without live evidence.
- The Buds **Always** binding is system-wide: if Jonathan
  complains that some other assistant trigger now opens Muse
  voice, that's this binding, and the undo is Settings → Apps →
  Muse Voice Mode Shortcut → Set as default → Clear defaults,
  then re-pick in the Buds flow. Don't change that default
  without his say.

### GitHub release (browser lane)

**Releases are cut in the GitHub web UI** (proven 2026-12-11,
v1.9.0): the GitHub connector's catalog has no
create-release tool (release lookups only), so the connector
cannot cut one. Procedure: open
`https://github.com/jonathancruzate/muse-voice-mode-shortcut/releases/new` signed in
as jonathancruzate → tag `v<VERSION_NAME>` (create on publish,
target `main`) → title "Muse Voice Mode Shortcut <VERSION_NAME>" → release
notes summarizing the change → upload the built APK as the
release asset → Publish release, set as Latest (not draft, not
prerelease). Verify by read-back: the connector's
`get_latest_release` shows the new tag and title, and the
published release page shows the asset at the built APK's size.
Obtainium tracks these releases, so a version without a release
never reaches the phone's updater. Before 2026-12-11 the
releases were cut by hand; the browser lane is the standing
procedure since Jonathan's order that night.

## Guardrails

- **Never uninstall-then-reinstall a same-package upgrade** —
  in-place `adb install -r` is what preserves the accessibility
  grant and hardware mappings.
- Never print, copy, or commit `keystore/keystore-password.txt`
  or the keystore's contents beyond its path; scrub them from any
  GitHub export (the `github-export/` snapshot is the scrubbed
  pattern to follow).
- Don't rename the package or the cert DN casually: either one
  breaks in-place upgrades and forces the full reinstall +
  re-grant + re-map sequence on Jonathan.
- Every build/change upstreams in the same handling: source push
  + GitHub Release (Latest, asset SHA verified against the
  build) + README update + this skill (both copies) if the
  procedure changed.

## Pointers

- Full record, per-version history, and setup steps:
  `~/workspace/muse-voice-mode-shortcut/README.md`
- Manifest truth: `~/workspace/muse-voice-mode-shortcut/AndroidManifest.xml`
- Sibling using the same accessibility trick:
  `~/workspace/muse-android-auto/` (Muse for Android Auto /
  Muse Drive)

## Design: Muse Android suite design system (Dec 14, 2026)

This app follows the shared suite spec at
`~/workspace/android-suite-design/DESIGN-SYSTEM.md` (derived from
`local-muse-spaces-apps`): canvas `#F3F3F1` / `#000000`, card
`#FFFFFF` / `#1C1C1E`, selected fill `#E7E7EA` / `#3A3A3C`, primary
text `#1B1B1B` / `#F2F2F7`, muted `#6E6E73` / `#98989F`, hairline
`#E3E3E0` / `#2C2C2E`, urgent `#D93025` / `#FF453A`, accent is the
near-black / near-white pill. Cards 20dp radius (28dp large detail),
pill actions, flat hairline rows, 16dp screen padding, title 22sp
medium, row name 16sp medium, body 14sp, muted 13sp, same-line
same-height controls, text fits its element, one control per
function, no decision-narrating notes. Light and dark both follow
the system. UI only: behavior, permissions, and signing preserved.
The launcher tap stays UI-free (translucent theme, no flash); suite styling applies to the one-time setup screen only. v1.10.0 (code 14).
