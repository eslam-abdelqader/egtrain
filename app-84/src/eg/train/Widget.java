package eg.train;

/* loaded from: classes.dex */
public abstract class Widget extends android.appwidget.AppWidgetProvider {
    static final java.lang.String PREFS = "egt_widget";
    static final java.lang.Class[] SIZES = {eg.train.WidgetSmall.class, eg.train.WidgetMedium.class, eg.train.WidgetLarge.class};

    /* JADX INFO: Access modifiers changed from: private */
    public static void apply(android.content.Context context, android.appwidget.AppWidgetManager appWidgetManager, int i2, int i3, int i4, java.lang.String str, java.lang.String str2, java.lang.String str3, java.lang.String str4, java.lang.String[][] strArr) {
        android.widget.RemoteViews remoteViews = new android.widget.RemoteViews(context.getPackageName(), i3);
        remoteViews.setTextViewText(eg.train.R.id.w_title, str);
        remoteViews.setTextViewText(eg.train.R.id.w_date, str2);
        remoteViews.setTextViewText(eg.train.R.id.w_next_time, str3);
        remoteViews.setTextViewText(eg.train.R.id.w_next_sub, str4);
        int[] iArr = {eg.train.R.id.w_row1, eg.train.R.id.w_row2, eg.train.R.id.w_row3, eg.train.R.id.w_row4};
        int[] iArr2 = {eg.train.R.id.w_div1, eg.train.R.id.w_div2, eg.train.R.id.w_div3, eg.train.R.id.w_div4};
        int[] iArr3 = {eg.train.R.id.w_n1, eg.train.R.id.w_n2, eg.train.R.id.w_n3, eg.train.R.id.w_n4};
        int[] iArr4 = {eg.train.R.id.w_t1, eg.train.R.id.w_t2, eg.train.R.id.w_t3, eg.train.R.id.w_t4};
        int[] iArr5 = {eg.train.R.id.w_d1, eg.train.R.id.w_d2, eg.train.R.id.w_d3, eg.train.R.id.w_d4};
        int i5 = 0;
        while (i5 < i4) {
            boolean z2 = i5 < strArr.length && strArr[i5] != null;
            remoteViews.setViewVisibility(iArr2[i5], (i5 != 0 || z2) ? 0 : 8);
            remoteViews.setViewVisibility(iArr[i5], z2 ? 0 : 8);
            if (z2) {
                remoteViews.setTextViewText(iArr3[i5], strArr[i5][0]);
                remoteViews.setTextViewText(iArr4[i5], strArr[i5][1]);
                remoteViews.setTextViewText(iArr5[i5], strArr[i5][2]);
            }
            i5++;
        }
        android.content.Intent intent = new android.content.Intent(context, (java.lang.Class<?>) eg.train.MainActivity.class);
        intent.putExtra("search", true);
        intent.putExtra("from", from(context, i2));
        intent.putExtra("to", to(context, i2));
        intent.addFlags(335544320);
        android.app.PendingIntent activity = android.app.PendingIntent.getActivity(context, i2, intent, (android.os.Build.VERSION.SDK_INT >= 31 ? 67108864 : 0) | 134217728);
        remoteViews.setOnClickPendingIntent(eg.train.R.id.w_title, activity);
        remoteViews.setOnClickPendingIntent(eg.train.R.id.w_next_time, activity);
        remoteViews.setOnClickPendingIntent(eg.train.R.id.w_next_sub, activity);
        for (int i6 = 0; i6 < i4; i6++) {
            remoteViews.setOnClickPendingIntent(iArr[i6], activity);
        }
        appWidgetManager.updateAppWidget(i2, remoteViews);
    }

    static java.lang.String dur(java.lang.String str, java.lang.String str2) {
        int mins = eg.train.Fmt.mins(str2) - eg.train.Fmt.mins(str);
        if (mins < 0) {
            mins += 1440;
        }
        return (mins / 60) + " س " + eg.train.Fmt.pad(mins % 60) + " د";
    }

    static int extraFor(int i2, int i3, int i4) {
        return eg.train.WidgetRows.extraFor(i2, i3, i4);
    }

    static java.lang.String from(android.content.Context context, int i2) {
        return prefs(context).getString("f" + i2, "");
    }

    private static int heightDp(android.appwidget.AppWidgetManager appWidgetManager, int i2) {
        try {
            android.os.Bundle appWidgetOptions = appWidgetManager.getAppWidgetOptions(i2);
            int i3 = appWidgetOptions.getInt("appWidgetMinHeight", 0);
            if (i3 <= 0) {
                i3 = appWidgetOptions.getInt("appWidgetMaxHeight", 0);
            }
            if (i3 > 0) {
                return i3;
            }
            return 180;
        } catch (java.lang.Throwable unused) {
            return 180;
        }
    }

    private static void paint(final android.content.Context context, final android.appwidget.AppWidgetManager appWidgetManager, final int i2, final int i3, final int i4) {
        final java.lang.String from = from(context, i2);
        final java.lang.String str = to(context, i2);
        if (from.length() == 0 || str.length() == 0) {
            apply(context, appWidgetManager, i2, i4, i3, "اختار المحطة", "", "", "دوس واختار المحطتين", new java.lang.String[0][]);
        } else {
            new java.lang.Thread(new java.lang.Runnable() { // from class: eg.train.Widget.1
                @Override // java.lang.Runnable
                public void run() {
                    java.util.Calendar calendar = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("Africa/Cairo"));
                    int i5 = calendar.get(7) - 1;
                    final java.lang.String str7 = eg.train.Fmt.disp(from) + " ← " + eg.train.Fmt.disp(str);
                    final java.lang.String str8 = eg.train.Fmt.WEEK[i5] + " · " + eg.train.Fmt.pad(calendar.get(5)) + "/" + eg.train.Fmt.pad(calendar.get(2) + 1);
                    java.lang.String title = "";
                    java.lang.String footer = "";
                    java.lang.String[][] rows = new java.lang.String[0][];
                    try {
                        eg.train.Store store = new eg.train.Store(context);
                        store.load();
                        java.util.List<eg.train.Planner.Timed> direct = eg.train.Planner.direct(store.lines, from, str, i5, store.dataStamp());
                        if (direct.isEmpty()) {
                            footer = eg.train.Planner.untimedCount(store.lines, from, str, store.dataStamp()) > 0 ? "مفيش رحلة مباشرة في البيانات المحفوظة" : "مفيش رحلات النهاردة";
                        } else {
                            eg.train.Planner.Timed timed = direct.get(0);
                            title = eg.train.Fmt.iso(eg.train.Fmt.ar(timed.dep));
                            footer = "قطار " + eg.train.Fmt.iso(timed.n) + " · يوصل " + eg.train.Fmt.iso(eg.train.Fmt.ar(timed.arr));
                            if (i3 > 0) {
                                footer = footer + " · " + eg.train.Widget.dur(timed.dep, timed.arr);
                            }
                            int min = java.lang.Math.min(i3, direct.size() - 1);
                            rows = new java.lang.String[java.lang.Math.max(min, 0)][];
                            int i6 = 0;
                            while (i6 < min) {
                                eg.train.Planner.Timed timed2 = direct.get(i6 + 1);
                                java.lang.String[] strArr2 = new java.lang.String[3];
                                strArr2[0] = eg.train.Fmt.iso(timed2.n);
                                strArr2[1] = eg.train.Fmt.iso(eg.train.Fmt.ar(timed2.dep)) + " ← " + eg.train.Fmt.iso(eg.train.Fmt.ar(timed2.arr));
                                strArr2[2] = eg.train.Widget.dur(timed2.dep, timed2.arr);
                                rows[i6] = strArr2;
                                i6 = i6 + 1;
                            }
                        }
                    } catch (java.lang.Throwable unused) {
                        title = "";
                        footer = "";
                    }
                    final java.lang.String str102 = title;
                    final java.lang.String str112 = footer;
                    final java.lang.String[][] strArr32 = rows;
                    new android.os.Handler(android.os.Looper.getMainLooper()).post(new java.lang.Runnable() { // from class: eg.train.Widget.1.1
                        @Override // java.lang.Runnable
                        public void run() {
                            eg.train.Widget.apply(context, appWidgetManager, i2, i4, i3, str7, str8, str102, str112.length() > 0 ? str112 : "", strArr32);
                        }
                    });
                }
            }).start();
        }
    }

    static android.content.SharedPreferences prefs(android.content.Context context) {
        return context.getSharedPreferences(PREFS, 0);
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static void refreshAll(android.content.Context context) {
        try {
            android.appwidget.AppWidgetManager appWidgetManager = android.appwidget.AppWidgetManager.getInstance(context);
            int[] iArr = {0, 1, 2};
            int[] iArr2 = {0, 2, 4};
            int[] iArr3 = {eg.train.R.layout.widget_small, eg.train.R.layout.widget_medium, eg.train.R.layout.widget_large};
            int i2 = 0;
            while (true) {
                java.lang.Class[] clsArr = SIZES;
                if (i2 >= clsArr.length) {
                    return;
                }
                for (int i3 : appWidgetManager.getAppWidgetIds(new android.content.ComponentName(context, (java.lang.Class<?>) clsArr[i2]))) {
                    paint(context, appWidgetManager, i3, extraFor(heightDp(appWidgetManager, i3), iArr[i2], iArr2[i2]), iArr3[i2]);
                }
                i2++;
            }
        } catch (java.lang.Throwable unused) {
        }
    }

    static java.lang.String to(android.content.Context context, int i2) {
        return prefs(context).getString("t" + i2, "");
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static void trip(android.content.Context context, int i2, java.lang.String str, java.lang.String str2) {
        android.content.SharedPreferences.Editor edit = prefs(context).edit();
        java.lang.String b2 = "f" + i2;
        if (str == null) {
            str = "";
        }
        android.content.SharedPreferences.Editor putString = edit.putString(b2, str);
        java.lang.String b3 = "t" + i2;
        if (str2 == null) {
            str2 = "";
        }
        putString.putString(b3, str2).apply();
    }

    abstract int layoutId();

    abstract int maxExtraRows();

    abstract int minExtraRows();

    @Override // android.appwidget.AppWidgetProvider
    public void onAppWidgetOptionsChanged(android.content.Context context, android.appwidget.AppWidgetManager appWidgetManager, int i2, android.os.Bundle bundle) {
        paint(context, appWidgetManager, i2, extraFor(heightDp(appWidgetManager, i2), minExtraRows(), maxExtraRows()), layoutId());
    }

    @Override // android.appwidget.AppWidgetProvider
    public void onDeleted(android.content.Context context, int[] iArr) {
        android.content.SharedPreferences.Editor edit = prefs(context).edit();
        for (int i2 : iArr) {
            edit.remove("f" + i2);
            edit.remove("t" + i2);
        }
        edit.apply();
    }

    @Override // android.appwidget.AppWidgetProvider
    public void onUpdate(android.content.Context context, android.appwidget.AppWidgetManager appWidgetManager, int[] iArr) {
        for (int i2 : iArr) {
            paint(context, appWidgetManager, i2, extraFor(heightDp(appWidgetManager, i2), minExtraRows(), maxExtraRows()), layoutId());
        }
    }
}
