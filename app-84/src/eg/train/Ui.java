package eg.train;

/* loaded from: classes.dex */
final class Ui {
    static int BANNER_ERR;
    static int BANNER_OK;
    static int BANNER_WARN;
    static int BG;
    static int FILL;
    static int GOLD;
    static int GOLD_BG;
    static int GOLD_LINE;
    static int GREEN;
    static int GREEN_BG;
    static int GREEN_CARD;
    static int GREEN_LINE;
    static int GREEN_SOFT;
    static int GREEN_SOFT2;
    static int HEAD_LINE;
    static int LINE;
    static int MARK_BG;
    static int MUTED;
    static int ON_FILL;
    static int PANEL;
    static int PANEL2;
    static int RED;
    static int RED_BG;
    static int RED_LINE;
    static int TAB_ON;
    static int TEXT;
    static int TICK;
    private static android.graphics.Typeface bold;
    static boolean light;
    private static android.graphics.Typeface med;
    private static android.graphics.Typeface name;
    private static android.graphics.Typeface reg;
    private static android.graphics.Typeface semi;

    static {
        setTheme(false);
    }

    Ui() {
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static android.graphics.drawable.GradientDrawable box(int i2, int i3, int i4, int i5) {
        android.graphics.drawable.GradientDrawable fill = fill(i2, i3);
        if (i4 > 0) {
            fill.setStroke(i4, i5);
        }
        return fill;
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static android.widget.LinearLayout card(android.content.Context context, java.lang.String str, java.lang.String str2, float f2) {
        android.widget.LinearLayout column = column(context);
        column.setBackground(box(PANEL, dp(context, 14.0f), java.lang.Math.max(1, dp(context, 0.6f)), LINE));
        pad(column, context, 15.0f, 12.0f, 15.0f, 12.0f);
        if (str != null) {
            column.addView(tv(context, str, 11.5f, MUTED, 600));
        }
        column.addView(tv(context, str2, f2, TEXT, 700));
        return column;
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static android.widget.LinearLayout column(android.content.Context context) {
        android.widget.LinearLayout linearLayout = new android.widget.LinearLayout(context);
        linearLayout.setOrientation(1);
        linearLayout.setLayoutDirection(1);
        return linearLayout;
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static int dp(android.content.Context context, float f2) {
        return java.lang.Math.round(android.util.TypedValue.applyDimension(1, f2, context.getResources().getDisplayMetrics()));
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static android.graphics.Typeface face(int i2) {
        android.graphics.Typeface typeface = reg;
        return typeface == null ? android.graphics.Typeface.DEFAULT : i2 >= 700 ? bold : i2 >= 600 ? semi : i2 >= 500 ? med : typeface;
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static android.graphics.drawable.GradientDrawable fill(int i2, int i3) {
        android.graphics.drawable.GradientDrawable gradientDrawable = new android.graphics.drawable.GradientDrawable();
        gradientDrawable.setColor(i2);
        gradientDrawable.setCornerRadius(i3);
        return gradientDrawable;
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static void fonts(android.content.Context context) {
        if (reg != null) {
            return;
        }
        try {
            reg = android.graphics.Typeface.createFromAsset(context.getAssets(), "fonts/MiSansArabic-Regular.ttf");
            med = android.graphics.Typeface.createFromAsset(context.getAssets(), "fonts/MiSansArabic-Medium.ttf");
            semi = android.graphics.Typeface.createFromAsset(context.getAssets(), "fonts/MiSansArabic-Semibold.ttf");
            bold = android.graphics.Typeface.createFromAsset(context.getAssets(), "fonts/MiSansArabic-Bold.ttf");
            name = android.graphics.Typeface.createFromAsset(context.getAssets(), "fonts/name.ttf");
        } catch (java.lang.Throwable unused) {
            reg = android.graphics.Typeface.DEFAULT;
            android.graphics.Typeface typeface = android.graphics.Typeface.DEFAULT_BOLD;
            med = typeface;
            semi = typeface;
            bold = typeface;
        }
        if (name == null) {
            name = android.graphics.Typeface.DEFAULT;
        }
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static void loadTheme(android.content.Context context) {
        android.content.SharedPreferences sharedPreferences = context.getSharedPreferences("egt_ui", 0);
        if (sharedPreferences.contains("light")) {
            setTheme(sharedPreferences.getBoolean("light", false));
        } else {
            setTheme((context.getResources().getConfiguration().uiMode & 48) != 32);
        }
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static android.widget.LinearLayout.LayoutParams lp(int i2, int i3) {
        return new android.widget.LinearLayout.LayoutParams(i2, i3);
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static android.widget.LinearLayout.LayoutParams lpm(int i2, int i3, float f2) {
        return new android.widget.LinearLayout.LayoutParams(i2, i3, f2);
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static void margin(android.view.View view, android.content.Context context, float f2, float f3, float f4, float f5) {
        android.view.ViewGroup.LayoutParams layoutParams = view.getLayoutParams();
        if (!(layoutParams instanceof android.widget.LinearLayout.LayoutParams)) {
            layoutParams = new android.widget.LinearLayout.LayoutParams(-1, -2);
            view.setLayoutParams(layoutParams);
        }
        android.widget.LinearLayout.LayoutParams layoutParams2 = (android.widget.LinearLayout.LayoutParams) layoutParams;
        layoutParams2.setMargins(dp(context, f2), dp(context, f3), dp(context, f4), dp(context, f5));
        view.setLayoutParams(layoutParams2);
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static android.graphics.Typeface nameFace() {
        android.graphics.Typeface typeface = name;
        return typeface != null ? typeface : android.graphics.Typeface.DEFAULT;
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static void pad(android.view.View view, android.content.Context context, float f2, float f3, float f4, float f5) {
        view.setPadding(dp(context, f2), dp(context, f3), dp(context, f4), dp(context, f5));
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static android.widget.LinearLayout row(android.content.Context context) {
        android.widget.LinearLayout linearLayout = new android.widget.LinearLayout(context);
        linearLayout.setOrientation(0);
        linearLayout.setLayoutDirection(1);
        linearLayout.setGravity(16);
        return linearLayout;
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static void setTheme(boolean z2) {
        int i2;
        light = z2;
        if (z2) {
            BG = -1116433;
            PANEL = -1;
            PANEL2 = -853773;
            TEXT = -15325156;
            MUTED = -11639979;
            GOLD = -7714030;
            GREEN = -14718150;
            RED = -6079702;
            LINE = 522152762;
            GOLD_BG = 348752427;
            GOLD_LINE = 1305053739;
            GREEN_BG = 337603386;
            GREEN_LINE = 1293904698;
            RED_BG = 346241834;
            RED_LINE = 1386429226;
            TAB_ON = -2626595;
            FILL = -14718150;
            ON_FILL = -1;
            GREEN_CARD = -1379091;
            GREEN_SOFT = -13866166;
            GREEN_SOFT2 = -12954557;
            MARK_BG = -1;
            HEAD_LINE = -2299168;
            BANNER_WARN = -8762866;
            BANNER_OK = -14980283;
            BANNER_ERR = -6079702;
            i2 = -15041986;
        } else {
            BG = -16051680;
            PANEL = -15524821;
            PANEL2 = -14997961;
            TEXT = -1446153;
            MUTED = -7364424;
            GOLD = -871100;
            GREEN = -13254531;
            RED = -1543329;
            LINE = 402653183;
            GOLD_BG = 452113732;
            GOLD_LINE = 1727182148;
            GREEN_BG = 439730301;
            GREEN_LINE = 1295368317;
            RED_BG = 451441503;
            RED_LINE = 1390965599;
            TAB_ON = -14997961;
            FILL = -871100;
            ON_FILL = -14542838;
            GREEN_CARD = -15326177;
            GREEN_SOFT = -6301507;
            GREEN_SOFT2 = -3152166;
            MARK_BG = -15722457;
            HEAD_LINE = 620756991;
            BANNER_WARN = -600166;
            BANNER_OK = -5644090;
            BANNER_ERR = -805977;
            i2 = -15033014;
        }
        TICK = i2;
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static android.widget.TextView tv(android.content.Context context, java.lang.CharSequence charSequence, float f2, int i2, int i3) {
        android.widget.TextView textView = new android.widget.TextView(context);
        textView.setText(charSequence);
        textView.setTextSize(f2);
        textView.setTextColor(i2);
        textView.setTypeface(face(i3));
        textView.setIncludeFontPadding(false);
        textView.setLayoutDirection(1);
        textView.setTextDirection(4);
        return textView;
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static android.widget.TextView tv(android.content.Context context, java.lang.String str, float f2, int i2, int i3) {
        return tv(context, (java.lang.CharSequence) str, f2, i2, i3);
    }
}
