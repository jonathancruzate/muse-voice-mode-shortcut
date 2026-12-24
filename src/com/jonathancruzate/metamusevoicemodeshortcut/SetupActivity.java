package com.jonathancruzate.metamusevoicemodeshortcut;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.ShortcutInfo;
import android.content.pm.ShortcutManager;
import android.content.res.Configuration;
import android.graphics.drawable.Icon;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

/** The setup/status screen. The launcher icon itself is the
 *  switch (MainActivity toggles and finishes when configured),
 *  so this screen is reached from the long-press "Voice Mode
 *  Setup" app shortcut, or automatically from MainActivity while
 *  the accessibility service is not yet enabled. It also carries
 *  the quiet Shizuku boost status (v1.11.0): one line when
 *  Shizuku is absent, and a one-tap grant REQUEST button only
 *  when Shizuku is installed and running but has not granted
 *  this app access. The grant itself is Jonathan's tap inside
 *  Shizuku; this app never grants itself. */
public class SetupActivity extends Activity {

    private static final int MEDIUM_MIN_WIDTH_DP = 600;
    private static final int EXPANDED_MIN_WIDTH_DP = 840;
    private static final int LARGE_MIN_WIDTH_DP = 1200;
    private static final int CONTENT_MAX_WIDTH_DP = 720;

    private LinearLayout root;
    private final java.util.List<Button> actionButtons = new java.util.ArrayList<>();
    private TextView status;
    private TextView boostStatus;
    private Button boostGrantButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        root = new LinearLayout(this);
        root.setBackgroundColor(getColor(R.color.canvas));
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(16);
        root.setPadding(pad, pad, pad, pad);

        root.addView(buildHeader("Muse Voice Mode Shortcut"));

        TextView body = new TextView(this);
        body.setText("\nThis icon is a switch for Muse voice mode.\n"
                + "Every tap toggles: if a voice session is live it ends, "
                + "if none is live one starts.\n\n"
                + "How it works: a tap opens Muse and this app's accessibility service "
                + "looks at what is actually on screen: session controls showing means "
                + "tap the end-call button, no session means tap Muse's own voice button. "
                + "Nothing about the last tap is stored or remembered, so the switch can "
                + "never get out of sync with the real session. (Muse's voice deep link is locked "
                + "to Meta's own apps, so the tap is the only way in, same trick "
                + "as Muse for Android Auto.)\n\n"
                + "One-time setup: enable the Muse Voice Mode Shortcut accessibility service. "
                + "It only ever looks at the Muse window, and only right after "
                + "you tap this icon.\n");
        styleText(body, 14, R.color.foreground, false);
        root.addView(body);

        root.addView(hairline());
        root.addView(section("Setup"));
        root.addView(button("Enable accessibility service", new View.OnClickListener() {
            @Override public void onClick(View v) {
                startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
            }
        }));

        status = new TextView(this);
        styleText(status, 13, R.color.muted, false);
        root.addView(status);

        root.addView(button("Add home-screen shortcut", new View.OnClickListener() {
            @Override public void onClick(View v) { pinShortcut(); }
        }));

        root.addView(button("Try the switch now", new View.OnClickListener() {
            @Override public void onClick(View v) {
                VoiceLauncher.toggle(SetupActivity.this);
                refreshStatus();
            }
        }));


        root.addView(hairline());
        root.addView(section("Shizuku boost (optional)"));
        TextView boostBody = new TextView(this);
        boostBody.setText("Optional: with Shizuku running and access granted "
                + "to this app, the switch taps Muse's voice and end-call "
                + "buttons with a real injected tap and prefers injected "
                + "Back/Home keys. Without it, everything works exactly as "
                + "before through the accessibility service.\n");
        styleText(boostBody, 14, R.color.foreground, false);
        root.addView(boostBody);
        boostStatus = new TextView(this);
        styleText(boostStatus, 13, R.color.muted, false);
        root.addView(boostStatus);
        boostGrantButton = button("Request Shizuku access", new View.OnClickListener() {
            @Override public void onClick(View v) {
                String err = ShizukuBoost.requestPermission(SetupActivity.this);
                if (err != null) {
                    Toast.makeText(SetupActivity.this,
                            "Shizuku request not sent: " + err,
                            Toast.LENGTH_LONG).show();
                }
                refreshStatus();
            }
        });
        root.addView(boostGrantButton);

        FrameLayout centerWrap = new FrameLayout(this);
        centerWrap.addView(root, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER_HORIZONTAL));

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(getColor(R.color.canvas));
        scroll.setFillViewport(true);
        scroll.addView(centerWrap);
        applySystemBarInsets(scroll);
        setContentView(scroll);
        applyResponsiveLayout();
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        applyResponsiveLayout();
    }

    private void applyResponsiveLayout() {
        if (root == null) return;
        int wdp = getResources().getConfiguration().screenWidthDp;
        boolean wide = wdp >= MEDIUM_MIN_WIDTH_DP;
        int sidePad = dp(wdp >= LARGE_MIN_WIDTH_DP ? 48
                : wdp >= EXPANDED_MIN_WIDTH_DP ? 32
                : wide ? 24 : 16);
        int vPad = dp(16);
        root.setPadding(sidePad, vPad, sidePad, vPad);

        FrameLayout.LayoutParams rlp = (FrameLayout.LayoutParams) root.getLayoutParams();
        if (rlp != null) {
            rlp.width = wide ? Math.min(dp(CONTENT_MAX_WIDTH_DP),
                    dp(wdp)) : FrameLayout.LayoutParams.MATCH_PARENT;
            rlp.gravity = Gravity.CENTER_HORIZONTAL;
            root.setLayoutParams(rlp);
        }

        for (Button b : actionButtons) {
            LinearLayout.LayoutParams blp = (LinearLayout.LayoutParams) b.getLayoutParams();
            if (blp == null) continue;
            if (wide) {
                blp.width = LinearLayout.LayoutParams.WRAP_CONTENT;
                blp.height = LinearLayout.LayoutParams.WRAP_CONTENT;
                b.setMinWidth(dp(200));
                b.setMinimumWidth(dp(200));
                b.setMaxWidth(dp(360));
                b.setPadding(dp(24), dp(12), dp(24), dp(12));
            } else {
                blp.width = LinearLayout.LayoutParams.MATCH_PARENT;
                blp.height = dp(48);
                b.setMinWidth(0);
                b.setMinimumWidth(0);
                b.setMaxWidth(Integer.MAX_VALUE);
                b.setPadding(dp(16), 0, dp(16), 0);
            }
            b.setLayoutParams(blp);
        }
    }

    private void applySystemBarInsets(View target) {
        target.setOnApplyWindowInsetsListener((v, insets) -> {
            int l = 0, t = 0, r = 0, b = 0;
            if (Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets sys = insets.getInsets(
                        WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                l = sys.left; t = sys.top; r = sys.right; b = sys.bottom;
            } else {
                l = insets.getSystemWindowInsetLeft();
                t = insets.getSystemWindowInsetTop();
                r = insets.getSystemWindowInsetRight();
                b = insets.getSystemWindowInsetBottom();
            }
            v.setPadding(l, t, r, b);
            return insets;
        });
        target.requestApplyInsets();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshStatus();
    }

    private void refreshStatus() {
        if (status != null) {
            status.setText("\nStatus: accessibility " + (isA11yEnabled() ? "ON" : "OFF")
                    + ", the switch stores no state; each tap decides from the live Muse screen.");
        }
        if (boostStatus != null) {
            boostStatus.setText(ShizukuBoost.uiState(this));
        }
        if (boostGrantButton != null) {
            ShizukuBoost.State bs = ShizukuBoost.state(this);
            // One-tap grant request only when it can do something:
            // installed + running + not yet granted. Absent or
            // stopped Shizuku gets no button and no nag.
            boostGrantButton.setVisibility(
                    (bs.installed && bs.running && !bs.granted)
                            ? View.VISIBLE : View.GONE);
        }
        ShizukuBoost.ensureBound(this);
    }

    private boolean isA11yEnabled() {
        return VoiceLauncher.isA11yEnabled(this);
    }

    private void pinShortcut() {
        if (Build.VERSION.SDK_INT < 26) {
            Toast.makeText(this, "Pinned shortcuts need Android 8+", Toast.LENGTH_LONG).show();
            return;
        }
        try {
            ShortcutManager sm = getSystemService(ShortcutManager.class);
            if (sm == null || !sm.isRequestPinShortcutSupported()) {
                Toast.makeText(this, "This launcher doesn't support pinned shortcuts, long-press the icon instead", Toast.LENGTH_LONG).show();
                return;
            }
            Intent intent = new Intent(this, ShortcutActivity.class);
            intent.setAction(Intent.ACTION_VIEW);
            ShortcutInfo info = new ShortcutInfo.Builder(this, "muse-voice-mode")
                    .setShortLabel("Muse Voice Mode Shortcut")
                    .setLongLabel("Muse Voice Mode Shortcut")
                    .setIcon(Icon.createWithResource(this, R.mipmap.ic_launcher))
                    .setIntent(intent)
                    .build();
            sm.requestPinShortcut(info, null);
        } catch (Exception e) {
            Toast.makeText(this, "Couldn't pin the shortcut on this launcher", Toast.LENGTH_LONG).show();
        }
    }

    /** Header row (suite spec, Samsung form, Jonathan's correction
     *  2026-12-16): title left at 22sp medium, real action icons
     *  right on the same line, 44dp, scrolling with content. The
     *  spaces no-title rule does not carry to native apps, which
     *  have no Muse app bar. Refresh re-reads live status. */
    private View buildHeader(String titleText) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(android.view.Gravity.CENTER_VERTICAL);
        TextView title = new TextView(this);
        title.setText(titleText);
        styleText(title, 22, R.color.foreground, true);
        row.addView(title, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        android.widget.ImageButton refreshBtn =
                new android.widget.ImageButton(this);
        android.graphics.drawable.Drawable icon = getDrawable(
                R.drawable.ic_header_refresh);
        if (icon != null) {
            icon = icon.mutate();
            icon.setTint(getColor(R.color.foreground));
            refreshBtn.setImageDrawable(icon);
        }
        refreshBtn.setBackgroundColor(android.graphics.Color.TRANSPARENT);
        refreshBtn.setContentDescription("Refresh status");
        int s = dp(44);
        refreshBtn.setLayoutParams(new LinearLayout.LayoutParams(s, s));
        refreshBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { refreshStatus(); }
        });
        row.addView(refreshBtn);
        return row;
    }

    private Button button(String label, View.OnClickListener onClick) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextSize(14);
        b.setTextColor(getColor(R.color.foreground));
        android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
        bg.setColor(getColor(R.color.selected));
        bg.setCornerRadius(dp(100));
        b.setBackground(bg);
        b.setMinHeight(dp(48));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(48));
        lp.topMargin = dp(8);
        b.setLayoutParams(lp);
        b.setOnClickListener(onClick);
        actionButtons.add(b);
        return b;
    }
    // Muse Android suite design system (Dec 14, 2026): canvas, card,
    // selected pill actions, hairline rows, 22sp title, 14sp body.
    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density + 0.5f); }
    private void styleText(TextView t, int sp, int colorRes, boolean medium) {
        t.setTextSize(sp);
        t.setTextColor(getColor(colorRes));
        if (medium) t.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL));
    }
    private android.view.View hairline() {
        android.view.View v = new android.view.View(this);
        v.setBackgroundColor(getColor(R.color.hairline));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Math.max(1, dp(1)));
        lp.topMargin = dp(16); lp.bottomMargin = dp(16);
        v.setLayoutParams(lp);
        return v;
    }
    private TextView section(String label) {
        TextView t = new TextView(this);
        t.setText(label);
        styleText(t, 13, R.color.muted, true);
        t.setPadding(0, dp(8), 0, dp(8));
        return t;
    }

}
