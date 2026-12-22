# Muse Voice Mode Shortcut (v1.11.0, built 2026-12-22)

A one-icon **switch** for Muse voice mode on Jonathan's phone,
built at his direct ask ("Create a Muse Voice Mode Shortcut apk
using the same accessibility trick as Muse for Android Auto"),
then tweaked the same night at his order: **each triggering is a
switch — on, off, on, off.**

- Package `com.jonathancruzate.metamusevoicemodeshortcut`,
  framework-only (no AndroidX), min SDK 29 / target 35.
  (Renamed in v1.5.x from `com.jonathancruzate.musevoice` — see
  the v1.5.0 → v1.5.1 section below. The rename is a reinstall,
  not an in-place upgrade.)
- APK: `Muse-Voice-Mode-Shortcut-1.9.0.apk`, 145,046 B,
  SHA-256 `23f8baad4a9c2c9f8a9fb3b071cd2a61b5d034791b4f5e56aed331ca2178ce1f`.
- Signing cert (own keystore in `keystore/`, password file
  alongside, 0600): SHA-256
  `b07b56806223d7461ad9149522ee9562ee91b689ae1d43750e08bd1f868a4b62`.
  v1.0.0 (SHA-256 `f19833a7…`, start-only) was built minutes
  earlier the same night and superseded by this toggle version
  before any install; v1.1.0 uses the same cert, so any future
  build upgrades in place.
- **Name: Muse Voice Mode Shortcut** (Jonathan's orders, same
  night: renamed from the v1.0.0–v1.1.0 display name "Muse
  Voice"; an intermediate v1.2.0 read "Muse Voice Shortcut" and
  he corrected it to the full **Muse Voice Mode Shortcut**,
  shipped as v1.3.0). App label, accessibility service label,
  setup screen, and both shortcut labels all read Muse Voice
  Mode Shortcut. Project directory is the name slug,
  `~/workspace/muse-voice-mode-shortcut/`. The signing cert is
  unchanged across all versions, and the package was unchanged
  through v1.4.0, so v1.0.0–v1.4.0 all upgraded in place;
  v1.5.x renamed the package (below), so it installs fresh.
  The cert DN still reads `CN=Muse Voice` — it is the
  pre-rename keystore's internal name, kept deliberately:
  changing it would break in-place upgrades.

## v1.11.0 (2026-12-22): optional Shizuku boost

Suite-wide rollout Jonathan approved 2026-12-22; reference:
Muse Device Assistance v1.57.0. Shizuku is an OPTIONAL boost
tier, never a dependency: the switch works fully without it.

Honest capability, from the code: the launch (`ACTION_ASSIST`)
is already ungated and the accessibility service still has to
read the live Muse window to decide start vs end (Shizuku has
no verb for another app's view tree), so accessibility stays
required. The boost covers the fragile act half: with Shizuku
installed, running, and granted to this app, the hunt injects
a real tap at the found voice/end button's bounds center with
shell identity (lands whether or not the node is clickable,
where `ACTION_CLICK` could miss), and the end fallback prefers
injected Back/Home keys over accessibility global actions. Any
boost failure falls back to the exact pre-boost accessibility
path.

- Quiet status on the setup screen (now `SetupActivity`, on
  the long-press "Voice Mode Setup" shortcut; the launcher tap
  still toggles UI-free when configured): one "Boost: off"
  line when Shizuku is absent, no nag, and a one-tap grant
  REQUEST button only when Shizuku is installed and running
  but ungranted. The app never grants itself; the last input
  lane used is named in the status (in-memory only).
- Narrow verbs only (`BoostUserService`: ping, tap one point,
  Back/Home key re-checked in-process). No generic shell
  passthrough, no swipe, no force-stop.
- Vendored official dev.rikka.shizuku 13.1.5
  api/provider/aidl/shared, house pattern (AAR+POM in
  `libs-src/`, extracted jars in `libs/`, both local-only;
  hashes and full record in
  `docs/v1.11.0-shizuku-boost-2026-12-22.md`). No AndroidX;
  build guard fails if any androidx class is defined in the
  dex.
- versionCode 16. APK `Muse-Voice-Mode-Shortcut-1.11.0.apk`,
  177,894 bytes, SHA-256
  `7be33602716245ea768fa3f40fd77bbc35e1543cfa7ef455e233c7e1e9ba8ed7`.
  Same signing cert, upgrades in place.
- Installed on the Fold8 Dec 22, 2026 over ADB under the
  suite device lock: 1.10.1/code 15 to 1.11.0/code 16,
  read back versionCode 16 / versionName 1.11.0,
  lastUpdateTime 2026-12-22 15:54:09. Shizuku grant over ADB
  (`pm grant` API_V23, exit 0), read back `granted=true`,
  `shizuku_server` running as shell, Shizuku app 13.6.0.

## The switch

| What is live at tap time | What happens |
|---|---|
| No voice session | Opens Muse via `ACTION_ASSIST`; the accessibility service sees no session UI and taps Muse's own **voice button** → session starts. Short buzz confirms the tap. |
| A voice session | Opens Muse via `ACTION_ASSIST`; the service sees the session UI, double-buzzes, and taps Muse's **end-call button** (fallback Back → Home) → session ends. |

**No stored state (v1.9.0, Jonathan's order 2026-12-11 — "No
stored state is necessary").** Up to v1.8.2 the direction was
decided by a SharedPreferences flag (`voice_state/session_active`)
written at tap time — a stale copy of a fact the phone already
knows, which diverged whenever a session ended inside Muse,
Muse crashed, or the service was off at tap time (his 2026-12-11
press: stale ON → the OFF path → a "Turning off needs the
accessibility service" toast on a press meant to start a
session). Since v1.9.0 there is exactly one function,
`VoiceLauncher.toggle()`, no separate turn-on / turn-off
functions, and nothing persisted: the toggle opens Muse, the
service reads the live window (session markers
`hatch-voice-end-call-button`, `hatch-voice-call-connected`,
`hatch-floating-call-controls`, the end-call ids, "End voice
call" / "Mute voice call" — the set Muse Device Assistance
v1.5.2 verified live), and that reading decides. The decision
latches in memory for that one hunt only and is never written
anywhere, so the switch cannot desync: there is nothing to
desync. If the accessibility service is not running, toggle()
shows one direction-free toast ("Muse Voice Mode Shortcut needs
its accessibility service enabled") and does nothing else.

Five entry points, all flipping the same switch:

1. **Launcher icon "Muse Voice Mode Shortcut"** (`MainActivity`, translucent):
   with the accessibility service enabled it toggles and finishes
   before any UI draws — no flash. With the service not yet
   enabled, the same tap shows the one-time setup screen instead
   of failing silently.
2. **Long-press app shortcut "Muse Voice Mode Shortcut"**
   (`res/xml/shortcuts.xml` → `ShortcutActivity`, no UI ever).
3. **Pinned home-screen shortcut**: the setup screen's "Add
   home-screen shortcut" button uses
   `ShortcutManager.requestPinShortcut` → same `ShortcutActivity`.
4. **Galaxy S24+ side button, long press** — the mapping
   Jonathan actually uses day to day (his setup, recorded
   2026-11-01; see the next section).
5. **Galaxy Buds touch and hold, "Digital assistant"** (v1.7.0,
   Jonathan's ask 2026-11-03, from his screenshot of the Buds
   chooser): `ShortcutActivity` declares `ACTION_ASSIST` +
   `ACTION_VOICE_COMMAND`, so it appears in the Buds'
   "Complete action using" chooser alongside Bixby, Google,
   Home Assistant, and MacroDroid — see the Buds section below.

## How Jonathan uses it — side button long press (Galaxy S24+)

The shortcut is mapped to the **long press of the side button**
on Jonathan's Galaxy S24+, so voice mode is one hardware press
away, no screen interaction needed:

- **Long press once** → Muse voice session starts (if none is live).
- **Long press again** → session ends.
- Works the same from any app; combined with the buzzes (short =
  start tap landed, double = ending) it is fully eyes-free.

Setup on the S24+ (One UI): **Settings → Advanced features →
Side button → Long press → Open app → Muse Voice Mode
Shortcut**. Notes:

- The accessibility service must be enabled first (one-time
  setup below), or the press lands on the setup screen instead
  of flipping the switch.
- Remapping long press gives up its default (Bixby / power-off
  menu): power off moves to the Quick settings power icon, or
  side button + Volume down together.
- This is an app launch mapping, not the digital-assistant
  slot — Muse keeps no assistant role, and Gemini's own
  triggers are untouched.

## How Jonathan uses it — Galaxy Buds touch and hold (v1.7.0)

Jonathan's ask (2026-11-03, with a screenshot of his Buds
settings): in **Galaxy Wearable → Touch and hold**, the **Left**
bud is set to **Digital assistant**, and tapping it opens the
system chooser **"Complete action using"** — which listed only
Bixby, Google, Home Assistant, and MacroDroid, because those are
the apps on his phone that handle the digital-assistant intents.
This app handled none of them, so it could not be picked.

**The fix (v1.7.0, manifest-only):** `ShortcutActivity` — the
existing no-UI toggle activity — now declares an intent filter
for **`android.intent.action.ASSIST`** and
**`android.intent.action.VOICE_COMMAND`** (category DEFAULT).
That is the documented pattern behind the other names in his
screenshot: Home Assistant ships a `VOICE_COMMAND`
activity-alias to its AssistActivity, and Samsung One UI
additionally requires an `ACTION_ASSIST` filter before an app is
enumerated as a digital assistant at all (online check
2026-11-03: Home Assistant manifest via the Dicio #226 thread;
the One UI ASSIST requirement via the kernel-ai-assistant #987
work; Pixel Buds projects use the same ASSIST + VOICE_COMMAND
pair for earbud long presses). The filters sit on the real
toggle activity, not a `finish()`-only trampoline. The activity
also gained `noHistory` + `excludeFromRecents` so assist
launches never pollute Recents. No code, package, or cert
changes — v1.7.0 upgrades v1.6.0 **in place**, and the
accessibility grant and side-button mapping carry over
untouched.

**Setup on the phone (Jonathan's hands, ~30 seconds):**

1. Install `Muse-Voice-Mode-Shortcut-1.7.0.apk` (in-place
   upgrade — do NOT uninstall the old one first).
2. Galaxy Wearable (or Settings → Buds) → **Touch and hold** →
   **Left** (or Right) → **Digital assistant**.
3. In **"Complete action using"**, tap **Muse Voice Mode
   Shortcut** → **Always**. (If Muse isn't in the list, the
   v1.7.0 upgrade hasn't landed yet — reinstall and reopen the
   Buds setting.)
4. Touch and hold that bud: **hold once = voice ON** (short
   buzz when the tap lands), **hold again = voice OFF** (double
   buzz) — the exact same switch as the side button, fully
   eyes-free, phone in pocket.

Notes:

- **"Always" binds the assistant intent system-wide,** not just
  for the Buds: anything else that fires a bare ASSIST /
  VOICE_COMMAND intent and previously opened his chosen
  assistant will now flip Muse voice instead. That is the
  point of the mapping, but it is a real trade — to undo it:
  Settings → Apps → Muse Voice Mode Shortcut → **Set as
  default → Clear defaults**, then re-pick in the Buds flow.
- The other bud keeps its own mapping (his Right bud stays on
  **Switch noise controls**), so ANC toggling is untouched.
- If a session is already running, a Buds hold ends it (the
  switch is shared with every entry point, and since v1.9.0
  there is no per-surface or stored state at all — each hold
  reads the live session).
- On-device verification is Jonathan's first hold: the chooser
  listing is verifiable from the packaged manifest (done at
  build time — see the v1.7.0 section), but only a real Buds
  hold proves Samsung's Wearable app routes it as expected.

## The accessibility trick (from Muse for Android Auto)

Muse's voice deep link (`hatch://voice`) is TrustedCaller-gated
to Meta-signed apps — the REA verdict from the Muse Drive work —
so no outside app can fire it. Both halves of the switch reuse
Muse Drive's hunts verbatim (same REA-derived candidates):

- **Start** (Drive v2.1): `ACTION_ASSIST` into
  `com.facebook.aura` (explicit `AuraMainActivity`, implicit
  fallback), hunt armed *before* the launch. The service watches
  for the Muse window and taps the voice button: view-ids
  `hatch_voice_button`, `voice_button`, `voice_call_button`,
  `start_voice_button`, then exact labels "Voice call", "Start
  voice call", "Voice mode", "Voice", "Talk". ~9s of retries.
- **End** (Drive v2.0): view-ids `hatch-voice-end-call-button`,
  `end_voice_button`, `end_call_button`, `voice_end_call`, then
  exact labels "End call", "End voice call", "Hang up", "Leave
  call", "End"; after ~9s the fallback chain fires Back → Home.
  Both directions open Muse the same way (`ACTION_ASSIST`), so
  the voice screen is the active window when the hunt reads it.

The service only ever inspects the Muse window
(`com.facebook.aura`), and only while a hunt is armed by a tap.
No volume-key filtering in this app (that's Muse Drive's car
surface, not the switch).

Desync: impossible by construction since v1.9.0 — there is no
stored switch to diverge. (Pre-v1.9.0 edge, retired: ending a
session from inside Muse's own UI didn't flip the stored
switch, so the next tap tried to end an already-ended session.)

## One-time setup (Jonathan's hands)

1. Install the current APK (`Muse-Voice-Mode-Shortcut-1.9.0.apk`).
   Coming from v1.6.0 (or v1.5.1) it upgrades **in place** — same
   package, same cert, accessibility grant and side-button
   mapping preserved; skip straight to the Buds setup in the
   Buds section above if you only want the new mapping. (The
   package changed in the v1.5.1/v1.6.0 rename, so coming from
   v1.5.0 or older it installs as a *separate* app next to the
   old one — both show the same label. Uninstall the old
   **Muse Voice Mode Shortcut** afterwards; the new one is the
   one whose accessibility service and side-button mapping you
   set up below.)
2. Tap **Muse Voice Mode Shortcut** → setup screen → **Enable accessibility
   service** → Settings → Installed apps → **Muse Voice Mode Shortcut** → ON.
3. Tap the icon again — voice session should start with a buzz.
   Tap again — it should end (double buzz, then the end tap).

Parked on-device verification (same status as Muse Drive's):
the voice/end button candidates are REA-derived and unproven
until seen live on the real Muse voice screen.

## Build

`./build.sh` — raw javac/d8/aapt2 flow via the meta-muse-widget
SDK (build-tools 35.0.0, android-35, read-only toolchain use) +
Temurin JDK 21, same as Muse for Android Auto. No Gradle, no
emulator touched. Creates `keystore/musevoice.keystore` on first
run if absent.

## Layout

- `src/com/jonathancruzate/metamusevoicemodeshortcut/VoiceState.java` — persisted
  switch + transient hunt flags
- `src/com/jonathancruzate/metamusevoicemodeshortcut/VoiceLauncher.java` — the
  toggle: `launchVoice` / `endVoice`, `ACTION_ASSIST` + Muse
  foregrounding, buzzes
- `src/com/jonathancruzate/metamusevoicemodeshortcut/VoiceAccessibilityService.java`
  — both button hunts
- `src/com/jonathancruzate/metamusevoicemodeshortcut/MainActivity.java` — launcher
  icon / setup screen / pin-shortcut
- `src/com/jonathancruzate/metamusevoicemodeshortcut/ShortcutActivity.java` —
  no-UI shortcut target
- `res/xml/shortcuts.xml`, `res/xml/voice_accessibility_config.xml`
- `github-export/` — scrubbed source snapshot for the GitHub
  upstream bundle (same pattern as Muse Drive's export)

## v1.4.0 — Muse Widget app icon (2026-11-01, Jonathan's order)

All Muse APKs now carry the same app icon as the Muse Widget
app ("set all muse apks app icons to the same app icon used by
muse widget app"). This app's purple vector mic icon is replaced
by the widget's launcher art — the blue M on transparency, from
his M art — as `res/mipmap-*/ic_launcher.png` +
`ic_launcher_round.png` (mdpi 48px through xxxhdpi 192px), with
manifest `icon`/`roundIcon` and the pinned-shortcut icon pointed
at the mipmaps. Verified: the icon inside the built APK is
byte-identical to the icon inside the Muse Widget's own shipped
APK (`Muse-Widget-4.10.0.apk`, xxhdpi md5 `9ecb2bfe…` — aapt2's
PNG crunch matches on both). Muse for Android Auto got the same
icon the same night (its v2.3.0). No behavior changes; version
code 5, same signing cert, upgrades in place.

## v1.5.0 → v1.5.1 — package renamed to the family scheme (2026-11-01)

Jonathan's orders the same night: **all APKs and package names
match their GitHub project names**, reinstalls accepted — then
refined minutes later: **all his app packages follow one family
scheme, `com.jonathancruzate.metamuse<product>`**, modeled on
Meta's own Muse app taxonomy (their app is
`com.meta.ai` / `com.facebook.aura`). v1.5.0
(`…musevoicemodeshortcut`) was superseded by v1.5.1 before it
was ever released or installed; v1.5.1 is the build that ships.

- Package: `com.jonathancruzate.musevoice` →
  `com.jonathancruzate.musevoicemodeshortcut` (v1.5.0,
  superseded) → **`com.jonathancruzate.metamusevoicemodeshortcut`**
  (v1.5.1, final — the family scheme:
  `com.jonathancruzate.metamuse` + `voicemodeshortcut`). The
  APK filename follows the repo name as before
  (`Muse-Voice-Mode-Shortcut-<version>.apk`) and is unchanged,
  as is the display label, **Muse Voice Mode Shortcut**.
- Renamed everywhere it appears: the manifest `package`
  attribute, all five Java sources (moved to
  `src/com/jonathancruzate/metamusevoicemodeshortcut/`, `package`
  declarations updated), and the launcher-shortcut intent in
  `res/xml/shortcuts.xml` (`targetPackage` / `targetClass`).
  Manifest component names are relative and followed
  automatically; the accessibility config and strings carry no
  package references. The keystore is untouched — same file
  (`keystore/musevoice.keystore`), same alias, same cert
  (SHA-256 `b07b5680…`) — a keystore's filename is not a package
  name, and the cert is what Android checks.
- versionCode 7 / versionName 1.5.1. APK
  `Muse-Voice-Mode-Shortcut-1.5.1.apk`, 124,300 B, SHA-256
  `2c0d186a075b5159a5feb126f6a51c9cd99a933cb047bf8cd610edc77923c9c8`.
  Verified: `apksigner` OK (cert unchanged); badging shows the
  new package, code 7 / 1.5.1, label "Muse Voice Mode
  Shortcut"; the packaged shortcuts.xml points at the new
  package.

**Reinstall required — a package name IS the app's identity
on Android, so this cannot upgrade in place.** Installing
v1.5.1 puts a second, identical-looking "Muse Voice Mode
Shortcut" next to the old one. After installing:

1. **Re-enable the accessibility service** for the NEW app:
   tap the new icon → setup screen → **Enable accessibility
   service** → Settings → Installed apps → **Muse Voice Mode
   Shortcut** → ON. (Accessibility grants are per-package; the
   old app's grant does not carry over. The switch state also
   starts fresh at OFF.)
2. **Re-point the side-button long press** at the new app:
   Settings → Advanced features → Side button → Long press →
   Open app → **Muse Voice Mode Shortcut** (the new one — do
   this after step 1 so the press flips the switch instead of
   opening the setup screen).
3. Uninstall the old app (same label — it's the one whose
   accessibility entry you just replaced; if unsure, the old
   package is `com.jonathancruzate.musevoice` in Settings →
   Apps). Any pinned home-screen shortcut to the old app dies
   with it; re-pin from the new app's setup screen if used.

## v1.6.0 — the family-scheme rename, release version (2026-11-01)

v1.6.0 is the release build of the rename documented in the
v1.5.0 → v1.5.1 section above: the package is
**`com.jonathancruzate.metamusevoicemodeshortcut`** — the family
segment `com.jonathancruzate.metamuse` + `voicemodeshortcut`,
aligned with the taxonomy of Jonathan's other Meta Muse
companion apps (Meta Muse Widget, Meta Muse Android Auto) and
modeled on Meta's own Muse app packages. No code changes from
v1.5.1; v1.6.0 supersedes it purely on versioning
(versionCode **8** — 7 was already consumed by the v1.5.1 build
of this same rename, so 1.6.0 could not reuse it).

- APK `Muse-Voice-Mode-Shortcut-1.6.0.apk`, 124,300 B,
  SHA-256 `332e78ece7d6966bf1b2e5924c45d5232ed992d758a003a6e5427e0ad6b08797`.
  Verified: `apksigner` OK, cert unchanged (SHA-256
  `b07b56806223d7461ad9149522ee9562ee91b689ae1d43750e08bd1f868a4b62`,
  keystore `keystore/musevoice.keystore` untouched); badging
  shows package `com.jonathancruzate.metamusevoicemodeshortcut`,
  code 8 / 1.6.0, label "Muse Voice Mode Shortcut"; the
  packaged `shortcuts.xml` targets the new package.
- **Install:** over v1.5.1 (same package, same cert) it
  upgrades in place. From v1.5.0 or older it is a **reinstall**
  — the package is the app's identity: install the new app,
  **re-enable its accessibility service**, **re-point the
  side-button long press** at the new app, then uninstall the
  old one (full steps in "One-time setup" above).

## v1.7.0 — Galaxy Buds digital-assistant mapping (2026-11-03)

Jonathan's ask, with his screenshot of the Buds "Touch and
hold" screen: the Left bud is set to **Digital assistant**, the
system's "Complete action using" chooser lists Bixby, Google,
Home Assistant, and MacroDroid — and Muse Voice Mode Shortcut
wasn't in it, because the app handled no assistant intent.

- **Change (manifest-only):** `ShortcutActivity` gains a second
  intent filter — `android.intent.action.ASSIST` +
  `android.intent.action.VOICE_COMMAND`, category DEFAULT — plus
  `noHistory` and `excludeFromRecents`. Pattern checked online
  the same day (his standing rule): Home Assistant's
  VOICE_COMMAND activity-alias to its AssistActivity (via the
  Dicio #226 thread), Samsung One UI's additional requirement of
  an ACTION_ASSIST filter for digital-assistant enumeration
  (kernel-ai-assistant #987), and earbud long-press projects
  using the same ASSIST + VOICE_COMMAND pair. No Java behavior
  changes (a doc comment on `ShortcutActivity` aside), no
  VoiceInteractionService: the Buds chooser is an activity
  chooser, and a VIS would additionally hijack the system
  default-assistant role, which this mapping does not need.
- versionCode **9** / versionName **1.7.0**. APK
  `Muse-Voice-Mode-Shortcut-1.7.0.apk`, 124,300 B, SHA-256
  `2974ab84865942c83b34a92bcadc3667eb457d56693036904991ce771e647de5`.
  Verified from the built APK: `apksigner` OK, cert unchanged
  (SHA-256 `b07b56806223d7461ad9149522ee9562ee91b689ae1d43750e08bd1f868a4b62`);
  badging shows the same package, code 9 / 1.7.0, label
  "Muse Voice Mode Shortcut"; `aapt2 dump xmltree` on the
  packaged manifest shows `.ShortcutActivity` carrying both
  `ASSIST` and `VOICE_COMMAND` actions with
  `excludeFromRecents=true` / `noHistory=true`.
- **Install:** over v1.6.0 / v1.5.1 it upgrades **in place**
  (same package + cert) — accessibility grant, switch state,
  and the side-button mapping all carry over. Then map it in
  the Buds flow (full steps in the Buds section above). The one
  remaining verification is on-device: Muse appearing in the
  "Complete action using" list and a real Buds hold flipping
  the switch are Jonathan's first-hold test.

## v1.8.1 (2026-11-21) — unique Muse app icon

Icon-only release (versionCode 11). Launcher icon is now this app's own
from the approved unique Muse app icon set (`~/workspace/muse-app-logos/`):
original Muse blue M on a light tile plus a pink microphone badge,
superseding the 2026-11-01 all-same-icon rule. Legacy mipmaps + round +
adaptive icon (background #F0F2F5, foreground at 76% centred). Verified:
icon extracted from the built APK matches the approved art; apksigner
verify passed. APK: Muse-Voice-Mode-Shortcut-1.8.1.apk, SHA-256 `2d7e3b9872c3896050c0ff3e7ddb14b7ad0e9dc2ecd18a3605048744b204ee68`.
Not installed by this handling; ready to install.

## v1.9.0 (2026-12-11) — stateless toggle, no stored state

Jonathan's orders, 2026-12-11 (this chat): the shortcut does not
need separate turning-on and turning-off functions since either
way it is a toggle, and no stored state is necessary. He then hit
the stored-state bug live: a press meant to start a session took
the OFF path off the stale persisted flag and toasted "Turning
off needs the Muse Voice Mode Shortcut accessibility service
enabled".

What changed:
- `VoiceState` holds no SharedPreferences and no `session_active`
  flag — it is per-trigger in-memory hunt flags only.
- `VoiceLauncher` exposes only `toggle()`; `launchVoice()` /
  `endVoice()` are gone. toggle() checks the accessibility
  service first (absent → one direction-free toast, nothing
  else), defers through the v1.8.0 unlock trampoline when locked
  (which now re-enters toggle()), arms one hunt, and opens Muse.
- `VoiceAccessibilityService` runs that one hunt: first readable
  Muse window decides — session markers present → end tap
  (double buzz, Back → Home fallback), absent → voice-button tap
  (short buzz). Decision latches in memory for the hunt only.
- Setup screen no longer displays a switch state (there is none
  to display); its text explains the live decision.

Verified at build time: full build clean; dex audit shows no
`session_active`, no `voice_state`, no SharedPreferences use, and
no "Turning off" string anywhere in the APK; the new generic
toast and the session-marker ids are present. versionCode 13.
APK: Muse-Voice-Mode-Shortcut-1.9.0.apk, 145,046 B, SHA-256
`23f8baad4a9c2c9f8a9fb3b071cd2a61b5d034791b4f5e56aed331ca2178ce1f`,
same cert as every prior version, so it upgrades in place and
the accessibility grant, side-button mapping, and Buds mapping
carry over. Not installed by this handling; on-device
verification is Jonathan's next press.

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
The launcher tap stays UI-free (translucent theme, no flash); suite styling applies to the one-time setup screen only. v1.10.0 (code 14). v1.10.1 (code 15, Dec 17, 2026): Samsung header row on the setup screen (title left, refresh icon right, scrolling with content), suite fix order; no pill nav in this app.

## Install it with Muse

Just give this prompt to your Muse:

> "Install Muse Voice Mode Shortcut from https://github.com/jonathancruzate/muse-voice-mode-shortcut, read the README, install it, set it up for me, and show me how to use it."

## Updates with Obtainium

Or add this repo in [Obtainium](https://github.com/ImranR98/Obtainium): it tracks the GitHub releases and keeps the app updated automatically. It works really well.
