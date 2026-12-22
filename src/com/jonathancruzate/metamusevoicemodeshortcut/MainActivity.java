package com.jonathancruzate.metamusevoicemodeshortcut;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;

/** The launcher icon IS the switch: with the accessibility service
 *  enabled, tapping "Muse Voice Mode Shortcut" toggles voice mode
 *  (this activity fires the toggle and finishes before any UI
 *  draws). The toggle is stateless (v1.9.0): it opens Muse and
 *  decides from the live screen, a live session ends, no session
 *  starts one. With the service not yet enabled, the same tap
 *  opens the setup screen (SetupActivity, also on the long-press
 *  "Voice Mode Setup" shortcut) instead of failing silently. */
public class MainActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (VoiceLauncher.isA11yEnabled(this)) {
            // Configured: the tap is the switch. No UI flash.
            VoiceLauncher.toggle(this);
        } else {
            startActivity(new Intent(this, SetupActivity.class));
        }
        finish();
    }
}
