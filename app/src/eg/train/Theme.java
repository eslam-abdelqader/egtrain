package eg.train;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Colours, fonts and the small view factory the whole UI is built from.
 *
 * Dark is the default; light is the calm green theme the owner picked. The palette lives in
 * two static tables, so switching a theme is one call and every screen is rebuilt from it.
 */
final class Theme {

    static final int BG = 0;
    static final int PANEL = 1;
    static final int PANEL2 = 2;
    static final int TEXT = 3;
    static final int MUTED = 4;
    static final int GOLD = 5;
    static final int GREEN = 6;
    static final int RED = 7;
    static final int LINE = 8;
    static final int GOLD_BG = 9;
    static final int GOLD_LINE = 10;
    static final int GREEN_BG = 11;
    static final int GREEN_LINE = 12;
    static final int RED_BG = 13;
    static final int RED_LINE = 14;
    static final int TAB_ON = 15;
    static final int FILL = 16;
    static final int ON_FILL = 17;
    static final int GREEN_CARD = 18;
    static final int GREEN_SOFT = 19;
    static final int GREEN_SOFT2 = 20;
    static final int MARK_BG = 21;
    static final int HEAD_LINE = 22;
    static final int BANNER_WARN = 23;
    static final int BANNER_OK = 24;
    static final int BANNER_ERR = 25;
    static final int TICK = 26;

    /** Dark palette (default). */
    private static final int[] DARK = {
            0xFF0B1220, 0xFF131C2B, 0xFF1B2637, 0xFFE9EEF7, 0xFF8FA0B8,
            0xFFF2B544, 0xFF35C07D, 0xFFE8735F, 0x17FFFFFF,
            0x1AF2B544, 0x66F2B544, 0x1A35C07D, 0x4D35C07D, 0x1AE8735F, 0x52E8735F,
            0xFF1B2637, 0xFFF2B544, 0xFF22180A, 0xFF16241F, 0xFF9FD8BD, 0xFFCFE6DA,
            0xFF101827, 0x24FFFFFF, 0xFFF6D79A, 0xFFA9E0C6, 0xFFF3B3A7, 0xFF1A9D4A,
    };

    /** Light "calm green" palette. */
    private static final int[] LIGHT = {
            0xFFEEF6EF, 0xFFFFFFFF, 0xFFF2F8F3, 0xFF16281C, 0xFF4E6355,
            0xFF8A4B12, 0xFF1F6B3A, 0xFFA33B2A, 0x1F1F6B3A,
            0x14C98A2B, 0x4DC98A2B, 0x141F6B3A, 0x4D1F6B3A, 0x14A33B2A, 0x52A33B2A,
            0xFFD7EBDD, 0xFF1F6B3A, 0xFFFFFFFF, 0xFFEAF4ED, 0xFF2C6B4A, 0xFF3A5443,
            0xFFFFFFFF, 0xFFDCEAE0, 0xFF7A4A0E, 0xFF1B6B45, 0xFFA33B2A, 0xFF1A7A3E,
    };

    private static int[] palette = DARK;
    static boolean light;

    private static Typeface regular;
    private static Typeface medium;
    private static Typeface semibold;
    private static Typeface bold;
    private static Typeface appName;

    private Theme() {
    }

    static int color(int slot) {
        return palette[slot];
    }

    // ------------------------------------------------------------------ theme switching

    static void setTheme(boolean useLight) {
        light = useLight;
        palette = useLight ? LIGHT : DARK;
    }

    /** Reads the saved choice, or follows the phone when the user never chose. */
    static void loadTheme(Context context) {
        SharedPreferences prefs = context.getSharedPreferences("egt_ui", 0);
        if (prefs.contains("light")) {
            setTheme(prefs.getBoolean("light", false));
        } else {
            setTheme((context.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                    != Configuration.UI_MODE_NIGHT_YES);
        }
    }

    /** Loads MiSans (body) and Outfit (app name) from assets; falls back to the system font. */
    static void fonts(Context context) {
        if (regular != null) return;
        try {
            regular = Typeface.createFromAsset(context.getAssets(), "fonts/MiSansArabic-Regular.ttf");
            medium = Typeface.createFromAsset(context.getAssets(), "fonts/MiSansArabic-Medium.ttf");
            semibold = Typeface.createFromAsset(context.getAssets(), "fonts/MiSansArabic-Semibold.ttf");
            bold = Typeface.createFromAsset(context.getAssets(), "fonts/MiSansArabic-Bold.ttf");
            appName = Typeface.createFromAsset(context.getAssets(), "fonts/name.ttf");
        } catch (Throwable ignored) {
            regular = Typeface.DEFAULT;
            medium = Typeface.DEFAULT_BOLD;
            semibold = Typeface.DEFAULT_BOLD;
            bold = Typeface.DEFAULT_BOLD;
        }
        if (appName == null) appName = Typeface.DEFAULT;
    }

    static Typeface face(int weight) {
        if (regular == null) return Typeface.DEFAULT;
        if (weight >= 700) return bold;
        if (weight >= 600) return semibold;
        if (weight >= 500) return medium;
        return regular;
    }

    static Typeface nameFace() {
        return appName != null ? appName : Typeface.DEFAULT;
    }

    // ------------------------------------------------------------------ view factory

    static LinearLayout column(Context context) {
        LinearLayout view = new LinearLayout(context);
        view.setOrientation(LinearLayout.VERTICAL);
        view.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        return view;
    }

    static LinearLayout row(Context context) {
        LinearLayout view = new LinearLayout(context);
        view.setOrientation(LinearLayout.HORIZONTAL);
        view.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        view.setGravity(android.view.Gravity.CENTER_VERTICAL);
        return view;
    }

    static TextView tv(Context context, CharSequence text, float sp, int colorSlot, int weight) {
        TextView view = new TextView(context);
        view.setText(text);
        view.setTextSize(sp);
        view.setTextColor(palette[colorSlot]);
        view.setTypeface(face(weight));
        view.setIncludeFontPadding(false);
        view.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        view.setTextDirection(View.TEXT_DIRECTION_RTL);
        return view;
    }

    static TextView tv(Context context, String text, float sp, int colorSlot, int weight) {
        return tv(context, (CharSequence) text, sp, colorSlot, weight);
    }

    /** A titled card: small muted caption over a bold value. */
    static LinearLayout card(Context context, String caption, String value, float valueSp) {
        LinearLayout box = column(context);
        box.setBackground(box(color(PANEL), dp(context, 14f), Math.max(1, dp(context, 0.6f)), color(LINE)));
        pad(box, context, 15f, 12f, 15f, 12f);
        if (caption != null) box.addView(tv(context, caption, 11.5f, MUTED, 600));
        box.addView(tv(context, value, valueSp, TEXT, 700));
        return box;
    }

    static GradientDrawable fill(int color, int radiusPx) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(radiusPx);
        return drawable;
    }

    static GradientDrawable box(int color, int radiusPx, int strokePx, int strokeColor) {
        GradientDrawable drawable = fill(color, radiusPx);
        if (strokePx > 0) drawable.setStroke(strokePx, strokeColor);
        return drawable;
    }

    static int dp(Context context, float value) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value,
                context.getResources().getDisplayMetrics()));
    }

    static LinearLayout.LayoutParams lp(int width, int height) {
        return new LinearLayout.LayoutParams(width, height);
    }

    static LinearLayout.LayoutParams lpm(int width, int height, float weight) {
        return new LinearLayout.LayoutParams(width, height, weight);
    }

    static void pad(View view, Context context, float left, float top, float right, float bottom) {
        view.setPadding(dp(context, left), dp(context, top), dp(context, right), dp(context, bottom));
    }

    static void margin(View view, Context context, float left, float top, float right, float bottom) {
        ViewGroup.LayoutParams raw = view.getLayoutParams();
        if (!(raw instanceof LinearLayout.LayoutParams)) {
            raw = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
        }
        LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) raw;
        lp.setMargins(dp(context, left), dp(context, top), dp(context, right), dp(context, bottom));
        view.setLayoutParams(lp);
    }
}
