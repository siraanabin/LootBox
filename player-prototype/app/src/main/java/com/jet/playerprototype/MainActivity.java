package com.jet.playerprototype;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

/**
 * JET video player UI prototype, from the user's hand sketch.
 * Pure framework Views, no libraries. Dark video area + controls,
 * empty margin border on all sides (nothing touches the edge).
 */
public class MainActivity extends Activity {

    private static final int ORANGE = 0xFFF57C00;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean playing = false;
    private boolean locked = false;
    private int positionSec = 19;
    private final int durationSec = 11 * 60 + 30;
    private SeekBar seek;
    private TextView curTime;
    private TextView playBtn;
    private LinearLayout controls;

    private final Runnable ticker = new Runnable() {
        @Override public void run() {
            if (playing && positionSec < durationSec) {
                positionSec++;
                seek.setProgress(positionSec);
                curTime.setText(fmt(positionSec));
            }
            handler.postDelayed(this, 1000);
        }
    };

    private String fmt(int s) {
        return String.format("%02d:%02d", s / 60, s % 60);
    }

    private int dp(float v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private TextView btn(String label, final String toast) {
        TextView t = new TextView(this);
        t.setText(label);
        t.setTextColor(Color.WHITE);
        t.setTextSize(17);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(10), dp(6), dp(10), dp(6));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0x55000000);
        bg.setCornerRadius(dp(10));
        t.setBackground(bg);
        t.setOnClickListener(v -> {
            if (toast != null) Toast.makeText(this, toast, Toast.LENGTH_SHORT).show();
        });
        return t;
    }

    private TextView label(String s, float size, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextColor(color);
        t.setTextSize(size);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    private LinearLayout row() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    private void spacer(LinearLayout parent, int wDp) {
        View v = new View(this);
        parent.addView(v, new LinearLayout.LayoutParams(dp(wDp), 1));
    }

    /** Vertical slider made by rotating a SeekBar. */
    private FrameLayout verticalBar(int value, String topLabel, String bottomGlyph, String name) {
        FrameLayout box = new FrameLayout(this);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        TextView pct = label(topLabel, 13, Color.WHITE);
        pct.setGravity(Gravity.CENTER);
        col.addView(pct);
        SeekBar bar = new SeekBar(this);
        bar.setMax(100);
        bar.setProgress(value);
        bar.setRotation(-90);
        FrameLayout holder = new FrameLayout(this);
        holder.addView(bar, new FrameLayout.LayoutParams(dp(150), dp(40), Gravity.CENTER));
        col.addView(holder, new LinearLayout.LayoutParams(dp(48), dp(150)));
        TextView glyph = label(bottomGlyph, 18, Color.WHITE);
        glyph.setGravity(Gravity.CENTER);
        col.addView(glyph);
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar sb, int p, boolean fromUser) {
                pct.setText(p + "%");
            }
            @Override public void onStartTrackingTouch(SeekBar sb) {}
            @Override public void onStopTrackingTouch(SeekBar sb) {
                Toast.makeText(MainActivity.this, name + " " + sb.getProgress() + "%",
                        Toast.LENGTH_SHORT).show();
            }
        });
        box.addView(col);
        return box;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        hideSystemUi();

        FrameLayout root = new FrameLayout(this);
        GradientDrawable videoBg = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{0xFF1A1A22, 0xFF050507});
        root.setBackground(videoBg);

        // Empty margin border: controls inset from every edge.
        controls = new LinearLayout(this);
        controls.setOrientation(LinearLayout.VERTICAL);
        int sidePad = dp(28);
        controls.setPadding(sidePad, dp(16), sidePad, dp(14));
        root.addView(controls, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));

        // Top row: back, moving title, music, CC, HW+, menu
        LinearLayout top = row();
        top.addView(btn("\u2190", "Back"));
        spacer(top, 12);
        TextView title = label("Dukkho Bilash (\u09A6\u09C1\u0983\u0996 \u09AC\u09BF\u09B2\u09BE\u09B6) _ ARTCELL - Bangla Band Song (Official Video)", 17, Color.WHITE);
        title.setSingleLine(true);
        title.setEllipsize(TextUtils.TruncateAt.MARQUEE);
        title.setMarqueeRepeatLimit(-1);
        title.setSelected(true);
        top.addView(title, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        spacer(top, 12);
        top.addView(btn("\u266A", "Audio"));
        spacer(top, 8);
        top.addView(btn("CC", "Subtitles"));
        spacer(top, 8);
        top.addView(btn("HW+", "Decoder: HW+"));
        spacer(top, 8);
        top.addView(btn("\u22EE", "Menu"));
        controls.addView(top);

        // Second row (left): equalizer, 2x, screenshot, headphones, rotate
        LinearLayout second = row();
        second.setPadding(0, dp(10), 0, 0);
        second.addView(btn("\u2630\u2630", "Equalizer"));
        spacer(second, 8);
        final TextView speed = btn("2x", null);
        speed.setOnClickListener(v -> {
            String s = speed.getText().toString();
            String next = s.equals("2x") ? "1x" : s.equals("1x") ? "1.5x" : "2x";
            speed.setText(next);
            Toast.makeText(this, "Speed " + next, Toast.LENGTH_SHORT).show();
        });
        second.addView(speed);
        spacer(second, 8);
        second.addView(btn("\u25A3", "Screenshot"));
        spacer(second, 8);
        second.addView(btn("\uD83C\uDFA7", "Background audio"));
        spacer(second, 8);
        second.addView(btn("\u21BB", "Rotate"));
        controls.addView(second);

        // Middle: volume left, brightness right
        FrameLayout middle = new FrameLayout(this);
        FrameLayout vol = verticalBar(88, "88%", "\uD83D\uDD0A", "Volume");
        middle.addView(vol, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.START | Gravity.CENTER_VERTICAL));
        FrameLayout bri = verticalBar(57, "57%", "\u2600", "Brightness");
        middle.addView(bri, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.END | Gravity.CENTER_VERTICAL));
        controls.addView(middle, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        // Times row
        LinearLayout times = row();
        curTime = label(fmt(positionSec), 15, Color.WHITE);
        times.addView(curTime);
        View flex = new View(this);
        times.addView(flex, new LinearLayout.LayoutParams(0, 1, 1f));
        times.addView(label(fmt(durationSec), 15, Color.WHITE));
        controls.addView(times);

        // Seek bar full width
        seek = new SeekBar(this);
        seek.setMax(durationSec);
        seek.setProgress(positionSec);
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar sb, int p, boolean fromUser) {
                if (fromUser) {
                    positionSec = p;
                    curTime.setText(fmt(p));
                }
            }
            @Override public void onStartTrackingTouch(SeekBar sb) {}
            @Override public void onStopTrackingTouch(SeekBar sb) {}
        });
        controls.addView(seek);

        // Bottom row: lock, prev, play, next, PiP, playlist
        LinearLayout bottom = row();
        bottom.setPadding(0, dp(6), 0, 0);
        final TextView lock = btn("\uD83D\uDD12", null);
        lock.setOnClickListener(v -> {
            locked = !locked;
            setControlsVisible(!locked);
            Toast.makeText(this, locked ? "Locked" : "Unlocked", Toast.LENGTH_SHORT).show();
        });
        bottom.addView(lock);
        View f1 = new View(this);
        bottom.addView(f1, new LinearLayout.LayoutParams(0, 1, 1f));
        TextView prev = btn("\u23EE", null);
        prev.setTextSize(22);
        prev.setOnClickListener(v -> jump(-10));
        bottom.addView(prev);
        spacer(bottom, 36);
        playBtn = btn("\u25B6", null);
        playBtn.setTextSize(26);
        playBtn.setTextColor(ORANGE);
        playBtn.setOnClickListener(v -> {
            playing = !playing;
            playBtn.setText(playing ? "\u23F8" : "\u25B6");
        });
        bottom.addView(playBtn);
        spacer(bottom, 36);
        TextView next = btn("\u23ED", null);
        next.setTextSize(22);
        next.setOnClickListener(v -> jump(10));
        bottom.addView(next);
        View f2 = new View(this);
        bottom.addView(f2, new LinearLayout.LayoutParams(0, 1, 1f));
        bottom.addView(btn("\u25A3", "Picture in picture"));
        spacer(bottom, 8);
        bottom.addView(btn("\u2630", "Playlist"));
        controls.addView(bottom);

        // Unlock button shown only while locked
        final TextView unlock = btn("\uD83D\uDD13", null);
        unlock.setVisibility(View.GONE);
        unlock.setTag("unlock");
        FrameLayout.LayoutParams ulp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.START | Gravity.BOTTOM);
        ulp.setMargins(dp(28), 0, 0, dp(20));
        root.addView(unlock, ulp);
        unlock.setOnClickListener(v -> {
            locked = false;
            setControlsVisible(true);
            unlock.setVisibility(View.GONE);
        });
        lock.setOnClickListener(v -> {
            locked = true;
            setControlsVisible(false);
            unlock.setVisibility(View.VISIBLE);
            Toast.makeText(this, "Locked", Toast.LENGTH_SHORT).show();
        });

        setContentView(root);
        handler.post(ticker);
    }

    private void jump(int delta) {
        positionSec = Math.max(0, Math.min(durationSec, positionSec + delta));
        seek.setProgress(positionSec);
        curTime.setText(fmt(positionSec));
        Toast.makeText(this, (delta > 0 ? "+" : "") + delta + "s", Toast.LENGTH_SHORT).show();
    }

    private void setControlsVisible(boolean visible) {
        controls.setVisibility(visible ? View.VISIBLE : View.INVISIBLE);
    }

    private void hideSystemUi() {
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
    }

    @Override
    protected void onResume() {
        super.onResume();
        hideSystemUi();
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacks(ticker);
        super.onDestroy();
    }
}
