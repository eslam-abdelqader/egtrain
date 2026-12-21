package eg.train;

/* JADX INFO: Access modifiers changed from: package-private */
/* loaded from: classes.dex */
public final class TripScreen extends android.widget.LinearLayout {

    /* renamed from: a, reason: collision with root package name */
    private final eg.train.MainActivity a;
    private eg.train.TripScreen.Opt chosen;
    private int destIdx;
    private android.widget.TextView locate;
    private boolean locating;
    private android.widget.TextView msg;
    private double nearDist;
    private java.lang.String nearName;
    private java.util.List<eg.train.TripScreen.Opt> options;
    private java.lang.Runnable poll;
    private android.widget.LinearLayout runBox;
    private android.widget.LinearLayout setup;
    private android.widget.LinearLayout steps;
    private final eg.train.Store store;
    private final android.os.Handler ui;

    /* JADX INFO: Access modifiers changed from: package-private */
    /* loaded from: classes.dex */
    public final class Opt {
        int[] days;
        int idx;
        eg.train.Model.Line line;
        boolean nf;
        java.util.List seq;

        private Opt() {
        }
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public TripScreen(eg.train.MainActivity mainActivity, eg.train.Store store) {
        super(mainActivity);
        this.ui = new android.os.Handler(android.os.Looper.getMainLooper());
        this.options = new java.util.ArrayList();
        this.destIdx = -1;
        this.a = mainActivity;
        this.store = store;
        setOrientation(1);
        setLayoutDirection(1);
        build();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean active() {
        return prefs().getBoolean("active", false);
    }

    private void addCheck(android.widget.LinearLayout linearLayout, java.lang.String str, boolean z2, final java.lang.String str2) {
        android.widget.TextView tv;
        eg.train.MainActivity mainActivity = this.a;
        android.widget.LinearLayout row = eg.train.Ui.row(mainActivity);
        eg.train.Ui.pad(row, mainActivity, 0.0f, 10.0f, 0.0f, 10.0f);
        row.addView(eg.train.Ui.tv((android.content.Context) mainActivity, str, 14.0f, eg.train.Ui.TEXT, 600), eg.train.Ui.lpm(0, -2, 1.0f));
        if (z2) {
            tv = eg.train.Ui.tv((android.content.Context) mainActivity, "✓", 16.0f, eg.train.Ui.TICK, 700);
        } else {
            tv = eg.train.Ui.tv((android.content.Context) mainActivity, "فعّل", 13.0f, eg.train.Ui.ON_FILL, 700);
            tv.setGravity(17);
            tv.setBackground(eg.train.Ui.fill(eg.train.Ui.FILL, eg.train.Ui.dp(mainActivity, 10.0f)));
            eg.train.Ui.pad(tv, mainActivity, 16.0f, 8.0f, 16.0f, 8.0f);
            tv.setOnClickListener(new android.view.View.OnClickListener() { // from class: eg.train.TripScreen.2
                @Override // android.view.View.OnClickListener
                public void onClick(android.view.View view) {
                    eg.train.TripScreen.this.a.fixSetting(str2);
                }
            });
        }
        row.addView(tv);
        if (linearLayout.getChildCount() > 0) {
            android.view.View view = new android.view.View(mainActivity);
            view.setBackgroundColor(eg.train.Ui.LINE);
            linearLayout.addView(view, eg.train.Ui.lp(-1, java.lang.Math.max(1, eg.train.Ui.dp(mainActivity, 0.6f))));
        }
        linearLayout.addView(row);
    }

    private void addRow(android.widget.LinearLayout linearLayout, android.view.View view) {
        if (linearLayout.getChildCount() > 0) {
            android.view.View view2 = new android.view.View(this.a);
            view2.setBackgroundColor(eg.train.Ui.LINE);
            linearLayout.addView(view2, eg.train.Ui.lp(-1, java.lang.Math.max(1, eg.train.Ui.dp(this.a, 0.6f))));
        }
        linearLayout.addView(view);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void begin() {
        if (this.chosen == null || this.destIdx < 0) {
            return;
        }
        org.json.JSONArray jSONArray = new org.json.JSONArray();
        try {
            for (int i2 = this.chosen.idx; i2 <= this.destIdx; i2++) {
                java.lang.String str = (java.lang.String) this.chosen.seq.get(i2);
                double[] coord = this.store.coord(str);
                if (coord != null) {
                    org.json.JSONObject jSONObject = new org.json.JSONObject();
                    jSONObject.put("n", eg.train.Fmt.disp(str));
                    jSONObject.put("lat", coord[0]);
                    jSONObject.put("lon", coord[1]);
                    jSONObject.put("a", (int) coord[2]);
                    jSONArray.put(jSONObject);
                }
            }
            if (jSONArray.length() < 2) {
                this.msg.setText("مش قادر أجهز الرحلة دي.");
                return;
            }
            org.json.JSONObject jSONObject2 = new org.json.JSONObject();
            jSONObject2.put("dest", eg.train.Fmt.disp((java.lang.String) this.chosen.seq.get(this.destIdx)));
            jSONObject2.put("stops", jSONArray);
            this.a.startTrip(jSONObject2.toString());
            this.msg.setText("");
            this.ui.postDelayed(new java.lang.Runnable() { // from class: eg.train.TripScreen.8
                @Override // java.lang.Runnable
                public void run() {
                    eg.train.TripScreen.this.refresh();
                }
            }, 700L);
        } catch (java.lang.Throwable unused) {
            this.msg.setText("التنبيه ماقدرش يبدأ.");
        }
    }

    private void build() {
        eg.train.MainActivity mainActivity = this.a;
        android.widget.TextView tv = eg.train.Ui.tv((android.content.Context) mainActivity, "اركب القطر وخلي التطبيق يتابع الـGPS. هنبهك قبل محطتك بمحطة، وأول ما توصل.", 12.5f, eg.train.Ui.MUTED, 400);
        tv.setLineSpacing(eg.train.Ui.dp(mainActivity, 3.0f), 1.0f);
        eg.train.Ui.margin(tv, mainActivity, 2.0f, 2.0f, 2.0f, 0.0f);
        addView(tv);
        android.widget.LinearLayout column = eg.train.Ui.column(mainActivity);
        this.setup = column;
        addView(column);
        android.widget.TextView tv2 = eg.train.Ui.tv((android.content.Context) mainActivity, "حدد موقعي", 15.5f, eg.train.Ui.ON_FILL, 700);
        this.locate = tv2;
        tv2.setGravity(17);
        this.locate.setBackground(eg.train.Ui.fill(eg.train.Ui.FILL, eg.train.Ui.dp(mainActivity, 14.0f)));
        eg.train.Ui.pad(this.locate, mainActivity, 15.0f, 15.0f, 15.0f, 15.0f);
        eg.train.Ui.margin(this.locate, mainActivity, 0.0f, 12.0f, 0.0f, 12.0f);
        this.locate.setOnClickListener(new android.view.View.OnClickListener() { // from class: eg.train.TripScreen.1
            @Override // android.view.View.OnClickListener
            public void onClick(android.view.View view) {
                eg.train.TripScreen.this.startLocate();
            }
        });
        addView(this.locate);
        android.widget.TextView tv3 = eg.train.Ui.tv((android.content.Context) mainActivity, "", 12.5f, eg.train.Ui.MUTED, 500);
        this.msg = tv3;
        tv3.setLineSpacing(eg.train.Ui.dp(mainActivity, 3.0f), 1.0f);
        eg.train.Ui.margin(this.msg, mainActivity, 2.0f, 0.0f, 2.0f, 8.0f);
        addView(this.msg);
        android.widget.LinearLayout column2 = eg.train.Ui.column(mainActivity);
        this.steps = column2;
        addView(column2);
        android.widget.LinearLayout column3 = eg.train.Ui.column(mainActivity);
        this.runBox = column3;
        column3.setVisibility(8);
        addView(this.runBox);
    }

    private static double hav(double d2, double d3, double d4, double d5) {
        double radians = java.lang.Math.toRadians(d2);
        double radians2 = java.lang.Math.toRadians(d4);
        double radians3 = java.lang.Math.toRadians(d5 - d3);
        double d6 = (radians2 - radians) / 2.0d;
        double d7 = radians3 / 2.0d;
        return java.lang.Math.asin(java.lang.Math.sqrt((java.lang.Math.sin(d7) * java.lang.Math.sin(d7) * java.lang.Math.cos(radians2) * java.lang.Math.cos(radians)) + (java.lang.Math.sin(d6) * java.lang.Math.sin(d6)))) * 1.2742E7d;
    }

    private android.widget.LinearLayout listBox() {
        android.widget.LinearLayout column = eg.train.Ui.column(this.a);
        column.setBackground(eg.train.Ui.box(eg.train.Ui.PANEL, eg.train.Ui.dp(this.a, 16.0f), java.lang.Math.max(1, eg.train.Ui.dp(this.a, 0.6f)), eg.train.Ui.LINE));
        return column;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void locate(double d2, double d3) {
        double d4 = Double.MAX_VALUE;
        java.lang.String str = null;
        for (java.util.Map.Entry entry : this.store.coords.entrySet()) {
            double[] dArr = (double[]) entry.getValue();
            double hav = hav(d2, d3, dArr[0], dArr[1]);
            if (dArr[2] == 1.0d) {
                hav *= 1.35d;
            }
            if (hav < d4) {
                str = (java.lang.String) entry.getKey();
                d4 = hav;
            }
        }
        java.lang.String str2 = "";
        if (str == null || d4 > 12000.0d) {
            android.widget.TextView textView = this.msg;
            java.lang.StringBuilder sb = new java.lang.StringBuilder("مفيش محطة قريبة منك");
            if (str != null) {
                str2 = " (أقرب واحدة بعيدة " + eg.train.Fmt.dist(d4) + ")";
            }
            sb.append(str2);
            sb.append(".");
            textView.setText(sb.toString());
            return;
        }
        this.nearName = str;
        this.nearDist = d4;
        this.chosen = null;
        this.destIdx = -1;
        java.util.List optionsFor = optionsFor(str);
        this.options = optionsFor;
        if (optionsFor.isEmpty()) {
            this.msg.setText("المحطة دي مش على خط عندي.");
            this.nearName = null;
            renderSteps();
            return;
        }
        android.widget.TextView textView2 = this.msg;
        if (d4 > 2500.0d) {
            str2 = "أقرب محطة ليك على بعد " + eg.train.Fmt.dist(d4) + ".";
        }
        textView2.setText(str2);
        renderSteps();
    }

    private eg.train.Planner.Timed nextToward(java.lang.String str, java.lang.String str2) {
        try {
            java.util.Calendar calendar = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("Africa/Cairo"));
            int i2 = (calendar.get(11) * 60) + calendar.get(12);
            java.util.List<eg.train.Planner.Timed> direct = eg.train.Planner.direct(this.store.lines, str, str2, calendar.get(7) - 1, this.store.dataStamp());
            if (direct.isEmpty()) {
                return null;
            }
            for (eg.train.Planner.Timed timed : direct) {
                if (eg.train.Fmt.mins(timed.dep) >= i2) {
                    return timed;
                }
            }
            return (eg.train.Planner.Timed) direct.get(0);
        } catch (java.lang.Throwable unused) {
            return null;
        }
    }

    private java.util.List<eg.train.TripScreen.Opt> optionsFor(java.lang.String str) {
        java.util.ArrayList arrayList = new java.util.ArrayList();
        java.util.ArrayList arrayList2 = new java.util.ArrayList();
        java.lang.String norm = eg.train.Fmt.norm(str);
        for (eg.train.Model.Line line : this.store.lines) {
            java.util.List seqOf = this.store.seqOf(line);
            boolean z2 = false;
            int i2 = 0;
            while (true) {
                if (i2 >= seqOf.size()) {
                    i2 = -1;
                    break;
                }
                if (eg.train.Fmt.norm((java.lang.String) seqOf.get(i2)).equals(norm)) {
                    break;
                }
                i2++;
            }
            if (i2 >= 0 && i2 < seqOf.size() - 1) {
                int i3 = i2 + 1;
                while (true) {
                    if (i3 >= seqOf.size()) {
                        break;
                    }
                    if (this.store.coord((java.lang.String) seqOf.get(i3)) != null) {
                        z2 = true;
                        break;
                    }
                    i3++;
                }
                if (z2) {
                    java.lang.String str2 = eg.train.Fmt.norm(line.to) + ">" + eg.train.Fmt.norm(line.from);
                    if (!arrayList2.contains(str2)) {
                        arrayList2.add(str2);
                        eg.train.TripScreen.Opt opt = new eg.train.TripScreen.Opt();
                        opt.line = line;
                        opt.seq = seqOf;
                        opt.idx = i2;
                        eg.train.Planner.Timed nextToward = nextToward(str, line.to);
                        if (nextToward != null) {
                            opt.days = nextToward.days;
                            opt.nf = nextToward.nf;
                        }
                        arrayList.add(opt);
                    }
                }
            }
        }
        return arrayList;
    }

    private android.content.SharedPreferences prefs() {
        return this.a.getSharedPreferences("egt_trip", 0);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void renderRun() {
        int i2;
        java.lang.String str;
        long j2;
        int i3;
        int i4;
        java.lang.StringBuilder sb;
        java.lang.String str2;
        java.lang.String sb2;
        eg.train.MainActivity mainActivity = this.a;
        this.runBox.removeAllViews();
        android.content.SharedPreferences prefs = prefs();
        java.lang.String string = prefs.getString("dest", "");
        java.lang.String string2 = prefs.getString("stage", "");
        long j3 = prefs.getLong("dist", -1L);
        android.widget.LinearLayout column = eg.train.Ui.column(mainActivity);
        column.setBackground(eg.train.Ui.box(eg.train.Ui.PANEL, eg.train.Ui.dp(mainActivity, 14.0f), java.lang.Math.max(1, eg.train.Ui.dp(mainActivity, 0.6f)), eg.train.Ui.LINE));
        eg.train.Ui.pad(column, mainActivity, 15.0f, 22.0f, 15.0f, 22.0f);
        column.setGravity(17);
        column.addView(eg.train.Ui.tv((android.content.Context) mainActivity, "هتنزل في", 11.5f, eg.train.Ui.MUTED, 600));
        column.addView(eg.train.Ui.tv((android.content.Context) mainActivity, string, 24.0f, eg.train.Ui.TEXT, 700));
        if ("arrived".equals(string2)) {
            i2 = eg.train.Ui.RED;
            str = "وصلت. انزل";
        } else if ("warned".equals(string2)) {
            i2 = eg.train.Ui.GOLD;
            str = "فاضل محطة واحدة. استعد";
        } else if ("nogps".equals(string2)) {
            i2 = eg.train.Ui.GOLD;
            str = "شغل الـGPS";
        } else {
            i2 = eg.train.Ui.GREEN;
            str = "القطر ماشي";
        }
        android.widget.TextView tv = eg.train.Ui.tv((android.content.Context) mainActivity, str, 16.0f, i2, 700);
        eg.train.Ui.margin(tv, mainActivity, 0.0f, 12.0f, 0.0f, 0.0f);
        column.addView(tv);
        java.lang.String string3 = prefs.getString("between", "");
        int i5 = (int) prefs.getLong("left", -1L);
        long j4 = prefs.getLong("eta", -1L);
        if (string3.length() > 0) {
            android.widget.TextView tv2 = eg.train.Ui.tv((android.content.Context) mainActivity, string3, 13.5f, eg.train.Ui.MUTED, 600);
            j2 = j4;
            eg.train.Ui.margin(tv2, mainActivity, 0.0f, 10.0f, 0.0f, 0.0f);
            column.addView(tv2);
        } else {
            j2 = j4;
        }
        if (i5 <= 0 || "warned".equals(string2) || "arrived".equals(string2)) {
            i3 = 1;
            i4 = 700;
        } else {
            i3 = 1;
            if (i5 == 1) {
                sb2 = "فاضل محطة واحدة";
            } else if (i5 == 2) {
                sb2 = "فاضل محطتين";
            } else {
                if (i5 <= 10) {
                    sb = new java.lang.StringBuilder("فاضل ");
                    sb.append(i5);
                    str2 = " محطات";
                } else {
                    sb = new java.lang.StringBuilder("فاضل ");
                    sb.append(i5);
                    str2 = " محطة";
                }
                sb.append(str2);
                sb2 = sb.toString();
            }
            i4 = 700;
            android.widget.TextView tv3 = eg.train.Ui.tv((android.content.Context) mainActivity, sb2, 15.0f, eg.train.Ui.TEXT, 700);
            eg.train.Ui.margin(tv3, mainActivity, 0.0f, 6.0f, 0.0f, 0.0f);
            column.addView(tv3);
        }
        long j5 = j2;
        if (j5 > 0) {
            android.widget.TextView tv4 = eg.train.Ui.tv((android.content.Context) mainActivity, "فاضلك حوالي " + j5 + " دقيقة", 13.5f, eg.train.Ui.MUTED, 400);
            eg.train.Ui.margin(tv4, mainActivity, 0.0f, 4.0f, 0.0f, 0.0f);
            column.addView(tv4);
        }
        if (j3 < 0) {
            android.widget.TextView tv5 = eg.train.Ui.tv((android.content.Context) mainActivity, "بدور على الـGPS...", 13.5f, eg.train.Ui.MUTED, 400);
            eg.train.Ui.margin(tv5, mainActivity, 0.0f, 6.0f, 0.0f, 0.0f);
            column.addView(tv5);
        }
        eg.train.Ui.margin(column, mainActivity, 0.0f, 10.0f, 0.0f, 10.0f);
        this.runBox.addView(column);
        android.widget.TextView tv6 = eg.train.Ui.tv((android.content.Context) mainActivity, "وقف التنبيه", 13.5f, eg.train.Ui.GOLD, i4);
        tv6.setGravity(17);
        tv6.setBackground(eg.train.Ui.box(eg.train.Ui.PANEL, eg.train.Ui.dp(mainActivity, 12.0f), java.lang.Math.max(i3, eg.train.Ui.dp(mainActivity, 0.6f)), eg.train.Ui.LINE));
        eg.train.Ui.pad(tv6, mainActivity, 10.0f, 10.0f, 10.0f, 10.0f);
        tv6.setOnClickListener(new android.view.View.OnClickListener() { // from class: eg.train.TripScreen.9
            @Override // android.view.View.OnClickListener
            public void onClick(android.view.View view) {
                eg.train.TripScreen.this.a.stopTrip();
                eg.train.TripScreen.this.ui.postDelayed(new java.lang.Runnable() { // from class: eg.train.TripScreen.9.1
                    @Override // java.lang.Runnable
                    public void run() {
                        eg.train.TripScreen.this.refresh();
                    }
                }, 400L);
            }
        });
        this.runBox.addView(tv6);
    }

    private void renderSetup() {
        eg.train.MainActivity mainActivity = this.a;
        this.setup.removeAllViews();
        boolean hasLocationPerm = this.a.hasLocationPerm();
        boolean gpsOn = this.a.gpsOn();
        boolean notificationsOn = this.a.notificationsOn();
        boolean batteryFree = this.a.batteryFree();
        if (hasLocationPerm && gpsOn && notificationsOn && batteryFree) {
            this.locate.setVisibility(0);
            return;
        }
        this.locate.setVisibility(8);
        android.widget.TextView tv = eg.train.Ui.tv((android.content.Context) mainActivity, "فعّل الحاجات دي الأول عشان التنبيه يشتغل:", 12.5f, eg.train.Ui.MUTED, 400);
        eg.train.Ui.margin(tv, mainActivity, 2.0f, 12.0f, 2.0f, 0.0f);
        this.setup.addView(tv);
        android.widget.LinearLayout column = eg.train.Ui.column(mainActivity);
        column.setBackground(eg.train.Ui.box(eg.train.Ui.PANEL, eg.train.Ui.dp(mainActivity, 14.0f), java.lang.Math.max(1, eg.train.Ui.dp(mainActivity, 0.6f)), eg.train.Ui.LINE));
        eg.train.Ui.pad(column, mainActivity, 14.0f, 4.0f, 14.0f, 4.0f);
        addCheck(column, "إذن الموقع", hasLocationPerm, "loc");
        addCheck(column, "تشغيل الـGPS", gpsOn, "gps");
        addCheck(column, "إذن الإشعارات", notificationsOn, "notif");
        addCheck(column, "البطارية: بدون قيود (اختار EG.Train ← غير مقيّد)", batteryFree, "batt");
        this.setup.addView(column);
        eg.train.Ui.margin(column, mainActivity, 0.0f, 10.0f, 0.0f, 10.0f);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void renderSteps() {
        java.lang.String str;
        eg.train.MainActivity mainActivity = this.a;
        this.steps.removeAllViews();
        boolean hasLocationPerm = this.a.hasLocationPerm();
        boolean gpsOn = this.a.gpsOn();
        boolean notificationsOn = this.a.notificationsOn();
        boolean batteryFree = this.a.batteryFree();
        if (hasLocationPerm && gpsOn && notificationsOn && batteryFree && (str = this.nearName) != null) {
            this.steps.addView(smallCard("انت عند", eg.train.Fmt.disp(str)));
            if (this.chosen == null) {
                this.steps.addView(eg.train.Ui.tv((android.content.Context) mainActivity, "اختار اتجاه القطر:", 12.5f, eg.train.Ui.MUTED, 400));
                eg.train.Ui.margin(this.steps.getChildAt(this.steps.getChildCount() - 1), mainActivity, 2.0f, 8.0f, 2.0f, 8.0f);
                android.widget.LinearLayout listBox = listBox();
                for (final eg.train.TripScreen.Opt opt : this.options) {
                    android.widget.LinearLayout row = eg.train.Ui.row(mainActivity);
                    android.widget.LinearLayout linearLayout = listBox;
                    eg.train.Ui.pad(row, mainActivity, 15.0f, 13.0f, 15.0f, 13.0f);
                    android.widget.LinearLayout column = eg.train.Ui.column(mainActivity);
                    column.addView(eg.train.Ui.tv((android.content.Context) mainActivity, "ناحية " + eg.train.Fmt.disp(opt.line.to), 15.0f, eg.train.Ui.TEXT, 600));
                    column.addView(eg.train.Ui.tv((android.content.Context) mainActivity, eg.train.Fmt.disp(opt.line.from) + " ← " + eg.train.Fmt.disp(opt.line.to), 12.5f, eg.train.Ui.MUTED, 400));
                    java.lang.String daysNote = eg.train.Fmt.daysNote(opt.days, opt.nf);
                    if (daysNote != null) {
                        column.addView(eg.train.Ui.tv((android.content.Context) mainActivity, daysNote, 11.5f, eg.train.Ui.GOLD, 500));
                    }
                    row.addView(column, eg.train.Ui.lpm(0, -2, 1.0f));
                    row.addView(eg.train.Ui.tv((android.content.Context) mainActivity, "‹", 12.0f, eg.train.Ui.MUTED, 400));
                    row.setOnClickListener(new android.view.View.OnClickListener() { // from class: eg.train.TripScreen.3
                        @Override // android.view.View.OnClickListener
                        public void onClick(android.view.View view) {
                            eg.train.TripScreen.this.chosen = opt;
                            eg.train.TripScreen.this.renderSteps();
                        }
                    });
                    addRow(linearLayout, row);
                    listBox = linearLayout;
                }
                this.steps.addView(listBox);
            } else {
                this.steps.addView(smallCard("الاتجاه", "ناحية " + eg.train.Fmt.disp(this.chosen.line.to)));
                eg.train.TripScreen.Opt opt2 = this.chosen;
                java.lang.String daysNote2 = eg.train.Fmt.daysNote(opt2.days, opt2.nf);
                if (daysNote2 != null) {
                    android.widget.TextView tv = eg.train.Ui.tv((android.content.Context) mainActivity, daysNote2, 11.5f, eg.train.Ui.GOLD, 500);
                    eg.train.Ui.margin(tv, mainActivity, 2.0f, 0.0f, 2.0f, 4.0f);
                    this.steps.addView(tv);
                }
                int i2 = this.destIdx;
                if (i2 >= 0) {
                    java.lang.String str2 = (java.lang.String) this.chosen.seq.get(i2);
                    this.steps.addView(smallCard("هتنزل في", eg.train.Fmt.disp(str2)));
                    android.widget.TextView tv2 = eg.train.Ui.tv((android.content.Context) mainActivity, "ابدأ التنبيه", 15.5f, eg.train.Ui.ON_FILL, 700);
                    tv2.setGravity(17);
                    tv2.setBackground(eg.train.Ui.fill(eg.train.Ui.FILL, eg.train.Ui.dp(mainActivity, 14.0f)));
                    eg.train.Ui.pad(tv2, mainActivity, 15.0f, 15.0f, 15.0f, 15.0f);
                    eg.train.Ui.margin(tv2, mainActivity, 0.0f, 4.0f, 0.0f, 8.0f);
                    tv2.setOnClickListener(new android.view.View.OnClickListener() { // from class: eg.train.TripScreen.5
                        @Override // android.view.View.OnClickListener
                        public void onClick(android.view.View view) {
                            eg.train.TripScreen.this.begin();
                        }
                    });
                    this.steps.addView(tv2);
                    double[] coord = this.store.coord(str2);
                    if (coord != null && coord[2] == 1.0d) {
                        android.widget.TextView tv3 = eg.train.Ui.tv((android.content.Context) mainActivity, "مكان المحطة دي تقريبي، فالتنبيه ممكن يتأخر أو يسبق شوية.", 12.5f, eg.train.Ui.MUTED, 400);
                        tv3.setLineSpacing(eg.train.Ui.dp(mainActivity, 3.0f), 1.0f);
                        eg.train.Ui.margin(tv3, mainActivity, 2.0f, 0.0f, 2.0f, 6.0f);
                        this.steps.addView(tv3);
                    }
                    resetButton();
                    return;
                }
                this.steps.addView(eg.train.Ui.tv((android.content.Context) mainActivity, "اختار المحطة اللي هتنزل فيها:", 12.5f, eg.train.Ui.MUTED, 400));
                eg.train.Ui.margin(this.steps.getChildAt(this.steps.getChildCount() - 1), mainActivity, 2.0f, 8.0f, 2.0f, 8.0f);
                android.widget.LinearLayout listBox2 = listBox();
                for (int i3 = this.chosen.idx + 1; i3 < this.chosen.seq.size(); i3++) {
                    final int i3f = i3;
                    java.lang.String str3 = (java.lang.String) this.chosen.seq.get(i3);
                    if (this.store.coord(str3) != null) {
                        android.widget.LinearLayout row2 = eg.train.Ui.row(mainActivity);
                        eg.train.Ui.pad(row2, mainActivity, 15.0f, 13.0f, 15.0f, 13.0f);
                        row2.addView(eg.train.Ui.tv((android.content.Context) mainActivity, eg.train.Fmt.disp(str3), 15.0f, eg.train.Ui.TEXT, 500), eg.train.Ui.lpm(0, -2, 1.0f));
                        row2.addView(eg.train.Ui.tv((android.content.Context) mainActivity, "‹", 12.0f, eg.train.Ui.MUTED, 400));
                        row2.setOnClickListener(new android.view.View.OnClickListener() { // from class: eg.train.TripScreen.4
                            @Override // android.view.View.OnClickListener
                            public void onClick(android.view.View view) {
                                eg.train.TripScreen.this.destIdx = i3f;
                                eg.train.TripScreen.this.renderSteps();
                            }
                        });
                        addRow(listBox2, row2);
                    }
                }
                this.steps.addView(listBox2);
            }
            resetButton();
        }
    }

    private void resetButton() {
        eg.train.MainActivity mainActivity = this.a;
        android.widget.TextView tv = eg.train.Ui.tv((android.content.Context) mainActivity, "ابدأ من الأول", 13.5f, eg.train.Ui.GOLD, 700);
        tv.setGravity(17);
        tv.setBackground(eg.train.Ui.box(eg.train.Ui.PANEL, eg.train.Ui.dp(mainActivity, 12.0f), java.lang.Math.max(1, eg.train.Ui.dp(mainActivity, 0.6f)), eg.train.Ui.LINE));
        eg.train.Ui.pad(tv, mainActivity, 10.0f, 10.0f, 10.0f, 10.0f);
        eg.train.Ui.margin(tv, mainActivity, 0.0f, 10.0f, 0.0f, 4.0f);
        tv.setOnClickListener(new android.view.View.OnClickListener() { // from class: eg.train.TripScreen.6
            @Override // android.view.View.OnClickListener
            public void onClick(android.view.View view) {
                eg.train.TripScreen.this.nearName = null;
                eg.train.TripScreen.this.chosen = null;
                eg.train.TripScreen.this.destIdx = -1;
                eg.train.TripScreen.this.options = new java.util.ArrayList();
                eg.train.TripScreen.this.msg.setText("");
                eg.train.TripScreen.this.renderSteps();
            }
        });
        this.steps.addView(tv);
    }

    private android.view.View smallCard(java.lang.String str, java.lang.String str2) {
        android.widget.LinearLayout card = eg.train.Ui.card(this.a, str, str2, 17.0f);
        eg.train.Ui.margin(card, this.a, 0.0f, 10.0f, 0.0f, 10.0f);
        return card;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void startLocate() {
        if (this.locating) {
            return;
        }
        if (!this.a.hasLocationPerm()) {
            this.a.askLocation();
            return;
        }
        this.locating = true;
        this.msg.setText("بحدد موقعك...");
        this.locate.setEnabled(false);
        this.a.oneFix(new eg.train.MainActivity.Fix() { // from class: eg.train.TripScreen.7
            @Override // eg.train.MainActivity.Fix
            public void on(java.lang.Double d2, java.lang.Double d3, float f2) {
                eg.train.TripScreen.this.locating = false;
                eg.train.TripScreen.this.locate.setEnabled(true);
                if (d2 == null) {
                    eg.train.TripScreen.this.msg.setText("معرفتش أحدد موقعك. شغل الـGPS وجرب تاني.");
                } else {
                    eg.train.TripScreen.this.locate(d2.doubleValue(), d3.doubleValue());
                }
            }
        });
    }

    private void startPoll() {
        stopPoll();
        java.lang.Runnable runnable = new java.lang.Runnable() { // from class: eg.train.TripScreen.10
            @Override // java.lang.Runnable
            public void run() {
                if (!eg.train.TripScreen.this.active()) {
                    eg.train.TripScreen.this.refresh();
                } else {
                    eg.train.TripScreen.this.renderRun();
                    eg.train.TripScreen.this.ui.postDelayed(eg.train.TripScreen.this.poll, 2000L);
                }
            }
        };
        this.poll = runnable;
        this.ui.postDelayed(runnable, 2000L);
    }

    private void stopPoll() {
        java.lang.Runnable runnable = this.poll;
        if (runnable != null) {
            this.ui.removeCallbacks(runnable);
            this.poll = null;
        }
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public void onPermission(boolean z2) {
        renderSetup();
        if (z2) {
            startLocate();
        } else {
            this.msg.setText("لازم تسمح بالموقع عشان التنبيه يشتغل.");
        }
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public void pause() {
        stopPoll();
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public void refresh() {
        if (!active()) {
            this.runBox.setVisibility(8);
            this.setup.setVisibility(0);
            this.steps.setVisibility(0);
            renderSetup();
            renderSteps();
            return;
        }
        this.runBox.setVisibility(0);
        this.setup.setVisibility(8);
        this.locate.setVisibility(8);
        this.steps.setVisibility(8);
        renderRun();
        startPoll();
    }
}
