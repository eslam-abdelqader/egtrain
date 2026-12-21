package eg.train;

/* JADX INFO: Access modifiers changed from: package-private */
/* loaded from: classes.dex */
public final class SearchScreen extends android.widget.LinearLayout {

    /* renamed from: a, reason: collision with root package name */
    private final eg.train.MainActivity a;
    private android.widget.TextView fromVal;
    private eg.train.NextCard next;
    private boolean pickerFrom;
    private android.widget.LinearLayout results;
    private android.app.Dialog sheet;
    private final eg.train.Store store;
    private final java.lang.Runnable tick;
    private android.widget.TextView toVal;
    private final android.os.Handler ui;

    /* JADX INFO: Access modifiers changed from: package-private */
    public SearchScreen(eg.train.MainActivity mainActivity, eg.train.Store store) {
        super(mainActivity);
        this.ui = new android.os.Handler(android.os.Looper.getMainLooper());
        this.tick = new java.lang.Runnable() { // from class: eg.train.SearchScreen.1
            @Override // java.lang.Runnable
            public void run() {
                if (eg.train.SearchScreen.this.getVisibility() == 0 && eg.train.SearchScreen.this.next != null) {
                    eg.train.SearchScreen.this.next.render();
                }
                eg.train.SearchScreen.this.ui.postDelayed(eg.train.SearchScreen.this.tick, 30000L);
            }
        };
        this.a = mainActivity;
        this.store = store;
        setOrientation(1);
        setLayoutDirection(1);
        build();
    }

    private void addRow(java.lang.String str, java.lang.String str2, java.lang.String str3, boolean z2, java.lang.String str4) {
        eg.train.MainActivity mainActivity = this.a;
        if (z2) {
            android.view.View view = new android.view.View(mainActivity);
            view.setBackgroundColor(eg.train.Ui.LINE);
            this.results.addView(view, eg.train.Ui.lp(-1, java.lang.Math.max(1, eg.train.Ui.dp(mainActivity, 0.6f))));
        }
        android.widget.LinearLayout row = eg.train.Ui.row(mainActivity);
        eg.train.Ui.pad(row, mainActivity, 15.0f, 13.0f, 15.0f, 13.0f);
        row.addView(eg.train.Ui.tv((android.content.Context) mainActivity, str, 15.0f, eg.train.Ui.GOLD, 700), eg.train.Ui.lp(eg.train.Ui.dp(mainActivity, 58.0f), -2));
        row.addView(eg.train.Ui.tv((android.content.Context) mainActivity, str2, 14.5f, eg.train.Ui.TEXT, 500), eg.train.Ui.lpm(0, -2, 1.0f));
        row.addView(eg.train.Ui.tv((android.content.Context) mainActivity, str3, 12.5f, eg.train.Ui.MUTED, 400));
        if (str4 == null || str4.length() == 0) {
            this.results.addView(row);
            return;
        }
        android.widget.LinearLayout column = eg.train.Ui.column(mainActivity);
        column.addView(row);
        android.widget.TextView tv = eg.train.Ui.tv((android.content.Context) mainActivity, str4, 11.0f, eg.train.Ui.GOLD, 500);
        eg.train.Ui.pad(tv, mainActivity, 15.0f, 0.0f, 15.0f, 10.0f);
        column.addView(tv);
        this.results.addView(column);
    }

    private void build() {
        android.content.Context context = this.a;
        android.widget.LinearLayout column = eg.train.Ui.column(context);
        column.setBackground(eg.train.Ui.box(eg.train.Ui.PANEL, eg.train.Ui.dp(context, 16.0f), java.lang.Math.max(1, eg.train.Ui.dp(context, 0.6f)), eg.train.Ui.LINE));
        eg.train.Ui.pad(column, context, 0.0f, 12.0f, 0.0f, 12.0f);
        eg.train.Ui.margin(column, context, 0.0f, 0.0f, 0.0f, 14.0f);
        column.addView(pick("من", true));
        column.addView(swapRow(context));
        column.addView(pick("إلى", false));
        addView(column);
        eg.train.NextCard nextCard = new eg.train.NextCard(this.a, this.store);
        this.next = nextCard;
        eg.train.Ui.margin(nextCard, context, 0.0f, 0.0f, 0.0f, 14.0f);
        this.next.setVisibility(8);
        addView(this.next);
        android.widget.LinearLayout column2 = eg.train.Ui.column(context);
        this.results = column2;
        column2.setBackground(eg.train.Ui.box(eg.train.Ui.PANEL, eg.train.Ui.dp(context, 16.0f), java.lang.Math.max(1, eg.train.Ui.dp(context, 0.6f)), eg.train.Ui.LINE));
        this.results.setVisibility(8);
        addView(this.results);
    }

    private void localAsync() {
        final java.lang.String searchFrom = this.store.searchFrom();
        final java.lang.String searchTo = this.store.searchTo();
        if (searchFrom.length() == 0 || searchTo.length() == 0) {
            return;
        }
        try {
            eg.train.Analytics.search(this.a, searchFrom, searchTo);
        } catch (java.lang.Throwable unused) {
        }
        final int dataStamp = this.store.dataStamp();
        final java.util.List list = this.store.lines;
        new java.lang.Thread(new java.lang.Runnable() { // from class: eg.train.SearchScreen.4
            @Override // java.lang.Runnable
            public void run() {
                java.util.Calendar calendar = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("Africa/Cairo"));
                int i2 = calendar.get(12) + (calendar.get(11) * 60);
                int i3 = calendar.get(7) - 1;
                try {
                    final java.util.List direct = eg.train.Planner.direct(list, searchFrom, searchTo, i3, dataStamp);
                    final java.util.List offDay = eg.train.Planner.offDay(list, searchFrom, searchTo, i3, dataStamp);
                    final eg.train.Planner.Plan plan = direct.isEmpty() ? eg.train.Planner.plan(list, searchFrom, searchTo, i2, i3, dataStamp) : null;
                    eg.train.SearchScreen.this.a.runOnUiThread(new java.lang.Runnable() { // from class: eg.train.SearchScreen.4.1
                        @Override // java.lang.Runnable
                        public void run() {
                            if (list == eg.train.SearchScreen.this.store.lines) {
                                if (searchFrom.equals(eg.train.SearchScreen.this.store.searchFrom())) {
                                    if (searchTo.equals(eg.train.SearchScreen.this.store.searchTo())) {
                                        eg.train.SearchScreen.this.render(direct, plan, offDay);
                                    }
                                }
                            }
                        }
                    });
                } catch (java.lang.Throwable unused2) {
                }
            }
        }).start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void openPicker(boolean z2) {
        this.pickerFrom = z2;
        final android.app.Dialog dialog = new android.app.Dialog(this.a);
        dialog.requestWindowFeature(1);
        android.widget.LinearLayout column = eg.train.Ui.column(this.a);
        column.setBackground(eg.train.Ui.fill(eg.train.Ui.PANEL, eg.train.Ui.dp(this.a, 20.0f)));
        eg.train.Ui.pad(column, this.a, 16.0f, 16.0f, 16.0f, 16.0f);
        android.widget.LinearLayout row = eg.train.Ui.row(this.a);
        row.addView(eg.train.Ui.tv((android.content.Context) this.a, z2 ? "محطة القيام" : "محطة الوصول", 16.0f, eg.train.Ui.TEXT, 700), eg.train.Ui.lpm(0, -2, 1.0f));
        android.widget.TextView tv = eg.train.Ui.tv((android.content.Context) this.a, "إلغاء", 14.0f, eg.train.Ui.GOLD, 700);
        tv.setOnClickListener(new android.view.View.OnClickListener() { // from class: eg.train.SearchScreen.6
            @Override // android.view.View.OnClickListener
            public void onClick(android.view.View view) {
                dialog.dismiss();
            }
        });
        row.addView(tv);
        column.addView(row);
        final android.widget.EditText editText = new android.widget.EditText(this.a);
        editText.setHint("اكتب اسم المحطة");
        editText.setTextSize(14.5f);
        editText.setTypeface(eg.train.Ui.face(400));
        editText.setTextColor(eg.train.Ui.TEXT);
        editText.setHintTextColor(eg.train.Ui.MUTED);
        editText.setBackground(eg.train.Ui.box(eg.train.Ui.PANEL2, eg.train.Ui.dp(this.a, 12.0f), java.lang.Math.max(1, eg.train.Ui.dp(this.a, 0.6f)), eg.train.Ui.LINE));
        editText.setSingleLine(true);
        editText.setPadding(eg.train.Ui.dp(this.a, 14.0f), eg.train.Ui.dp(this.a, 10.0f), eg.train.Ui.dp(this.a, 14.0f), eg.train.Ui.dp(this.a, 10.0f));
        eg.train.Ui.margin(editText, this.a, 0.0f, 12.0f, 0.0f, 8.0f);
        column.addView(editText);
        final android.widget.TextView tv2 = eg.train.Ui.tv((android.content.Context) this.a, "", 12.0f, eg.train.Ui.MUTED, 400);
        eg.train.Ui.pad(tv2, this.a, 2.0f, 0.0f, 2.0f, 8.0f);
        column.addView(tv2);
        android.widget.ScrollView scrollView = new android.widget.ScrollView(this.a);
        final android.widget.LinearLayout column2 = eg.train.Ui.column(this.a);
        scrollView.addView(column2);
        column.addView(scrollView, eg.train.Ui.lpm(-1, 0, 1.0f));
        final java.lang.Runnable runnable = new java.lang.Runnable() { // from class: eg.train.SearchScreen.7
            @Override // java.lang.Runnable
            public void run() {
                java.lang.String norm = eg.train.Fmt.norm(editText.getText().toString());
                column2.removeAllViews();
                int i2 = 0;
                int i3 = 0;
                for (final java.lang.String str : eg.train.SearchScreen.this.store.stations) {
                    if (norm.length() <= 0 || eg.train.Fmt.nameHit(str, norm)) {
                        i3++;
                        i2++;
                        android.widget.TextView tv3 = eg.train.Ui.tv((android.content.Context) eg.train.SearchScreen.this.a, str, 15.0f, eg.train.Ui.TEXT, 500);
                        eg.train.Ui.pad(tv3, eg.train.SearchScreen.this.a, 10.0f, 13.0f, 10.0f, 13.0f);
                        tv3.setOnClickListener(new android.view.View.OnClickListener() { // from class: eg.train.SearchScreen.7.1
                            @Override // android.view.View.OnClickListener
                            public void onClick(android.view.View view) {
                                eg.train.Store store;
                                java.lang.String searchFrom;
                                java.lang.String str2;
                                if (eg.train.SearchScreen.this.pickerFrom) {
                                    store = eg.train.SearchScreen.this.store;
                                    searchFrom = str;
                                    str2 = eg.train.SearchScreen.this.store.searchTo();
                                } else {
                                    store = eg.train.SearchScreen.this.store;
                                    searchFrom = eg.train.SearchScreen.this.store.searchFrom();
                                    str2 = str;
                                }
                                store.searchStations(searchFrom, str2);
                                dialog.dismiss();
                                eg.train.SearchScreen.this.sheet = null;
                                eg.train.SearchScreen.this.refresh();
                            }
                        });
                        column2.addView(tv3);
                    }
                }
                tv2.setText(i2 + " محطة من " + i3);
            }
        };
        editText.addTextChangedListener(new android.text.TextWatcher() { // from class: eg.train.SearchScreen.8
            @Override // android.text.TextWatcher
            public void afterTextChanged(android.text.Editable editable) {
                runnable.run();
            }

            @Override // android.text.TextWatcher
            public void beforeTextChanged(java.lang.CharSequence charSequence, int i2, int i3, int i4) {
            }

            @Override // android.text.TextWatcher
            public void onTextChanged(java.lang.CharSequence charSequence, int i2, int i3, int i4) {
            }
        });
        runnable.run();
        dialog.setContentView(column);
        this.sheet = dialog;
        dialog.show();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(eg.train.Ui.fill(0, 0));
            dialog.getWindow().setLayout(-1, (int) (this.a.getResources().getDisplayMetrics().heightPixels * 0.8d));
        }
    }

    private android.view.View pick(java.lang.String str, final boolean z2) {
        android.widget.LinearLayout row = eg.train.Ui.row(this.a);
        row.setLayoutParams(eg.train.Ui.lp(-1, eg.train.Ui.dp(this.a, 56.0f)));
        eg.train.Ui.pad(row, this.a, 16.0f, 0.0f, 16.0f, 0.0f);
        row.addView(eg.train.Ui.tv((android.content.Context) this.a, str, 12.0f, eg.train.Ui.MUTED, 500), eg.train.Ui.lp(eg.train.Ui.dp(this.a, 32.0f), -2));
        android.widget.TextView tv = eg.train.Ui.tv((android.content.Context) this.a, "اختار المحطة", 15.0f, eg.train.Ui.MUTED, 400);
        if (z2) {
            this.fromVal = tv;
        } else {
            this.toVal = tv;
        }
        row.addView(tv, eg.train.Ui.lpm(0, -2, 1.0f));
        row.addView(eg.train.Ui.tv((android.content.Context) this.a, "‹", 14.0f, eg.train.Ui.MUTED, 400));
        row.setOnClickListener(new android.view.View.OnClickListener() { // from class: eg.train.SearchScreen.3
            @Override // android.view.View.OnClickListener
            public void onClick(android.view.View view) {
                eg.train.SearchScreen.this.openPicker(z2);
            }
        });
        return row;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void render(java.util.List list, eg.train.Planner.Plan plan, java.util.List list2) {
        boolean z2;
        boolean z3 = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("Africa/Cairo")).get(7) == 6;
        this.results.removeAllViews();
        if (!list.isEmpty()) {
            z2 = false;
            int i2 = 0;
            while (i2 < list.size()) {
                eg.train.Planner.Timed timed = (eg.train.Planner.Timed) list.get(i2);
                java.lang.StringBuilder sb = new java.lang.StringBuilder();
                sb.append(timed.n);
                sb.append((z3 && timed.nf) ? "  ✕" : "");
                addRow(sb.toString(), eg.train.Fmt.ar(timed.dep) + " ← " + eg.train.Fmt.ar(timed.arr), eg.train.Fmt.dur(timed.dep, timed.arr), z2, eg.train.Fmt.daysNote(timed.days, timed.nf));
                i2++;
                z2 = true;
            }
        } else if (plan == null || plan.legs.size() < 2) {
            z2 = false;
        } else {
            z2 = false;
            int i3 = 0;
            while (i3 < plan.legs.size()) {
                eg.train.Planner.Leg leg = (eg.train.Planner.Leg) plan.legs.get(i3);
                addRow(leg.train, eg.train.Fmt.disp(leg.from) + " " + eg.train.Fmt.ar(leg.dep) + " ← " + eg.train.Fmt.disp(leg.to) + " " + eg.train.Fmt.ar(leg.arr), eg.train.Fmt.dur(leg.dep, leg.arr), z2, eg.train.Fmt.daysNote(leg.days, leg.nf));
                i3++;
                z2 = true;
            }
        }
        int i4 = 0;
        while (i4 < list2.size()) {
            eg.train.Planner.Timed timed2 = (eg.train.Planner.Timed) list2.get(i4);
            addRow(timed2.n, eg.train.Fmt.ar(timed2.dep) + " ← " + eg.train.Fmt.ar(timed2.arr), eg.train.Fmt.dur(timed2.dep, timed2.arr), z2, eg.train.Fmt.daysNote(timed2.days, timed2.nf));
            i4++;
            z2 = true;
        }
        if (!z2) {
            android.widget.TextView tv = eg.train.Ui.tv((android.content.Context) this.a, "مفيش رحلة مباشرة في البيانات المحفوظة", 13.0f, eg.train.Ui.MUTED, 500);
            tv.setGravity(16);
            eg.train.Ui.pad(tv, this.a, 15.0f, 14.0f, 15.0f, 14.0f);
            this.results.addView(tv);
        }
        this.results.setVisibility(0);
    }

    private android.view.View swapRow(android.content.Context context) {
        android.widget.LinearLayout row = eg.train.Ui.row(context);
        row.setLayoutParams(eg.train.Ui.lp(-1, -2));
        eg.train.Ui.margin(row, context, 0.0f, -21.0f, 0.0f, -21.0f);
        eg.train.Ui.pad(row, context, 16.0f, 0.0f, 16.0f, 0.0f);
        android.view.View view = new android.view.View(context);
        view.setBackgroundColor(eg.train.Ui.LINE);
        row.addView(view, eg.train.Ui.lpm(0, java.lang.Math.max(1, eg.train.Ui.dp(context, 0.6f)), 1.0f));
        android.widget.LinearLayout column = eg.train.Ui.column(context);
        column.setGravity(17);
        android.widget.LinearLayout row2 = eg.train.Ui.row(context);
        row2.setGravity(17);
        row2.setBackground(eg.train.Ui.box(eg.train.Ui.PANEL, eg.train.Ui.dp(context, 24.0f), java.lang.Math.max(2, eg.train.Ui.dp(context, 2.0f)), eg.train.Ui.GOLD));
        eg.train.Ui.pad(row2, context, 14.0f, 7.0f, 14.0f, 7.0f);
        android.widget.TextView tv = eg.train.Ui.tv(context, "تبديل", 12.5f, eg.train.Ui.GOLD, 700);
        tv.setSingleLine(true);
        row2.addView(tv);
        android.widget.TextView tv2 = eg.train.Ui.tv(context, "⇄", 13.0f, eg.train.Ui.GOLD, 600);
        tv2.setSingleLine(true);
        tv2.setLayoutParams(eg.train.Ui.lp(-2, -2));
        eg.train.Ui.margin(tv2, context, 0.0f, 0.0f, 5.0f, 0.0f);
        row2.addView(tv2);
        column.addView(row2, eg.train.Ui.lp(-2, -2));
        column.setOnClickListener(new android.view.View.OnClickListener() { // from class: eg.train.SearchScreen.2
            @Override // android.view.View.OnClickListener
            public void onClick(android.view.View view2) {
                java.lang.String searchFrom = eg.train.SearchScreen.this.store.searchFrom();
                java.lang.String searchTo = eg.train.SearchScreen.this.store.searchTo();
                if (searchFrom.length() == 0 || searchTo.length() == 0) {
                    return;
                }
                eg.train.SearchScreen.this.store.searchStations(searchTo, searchFrom);
                eg.train.SearchScreen.this.refresh();
            }
        });
        row.addView(column, eg.train.Ui.lp(-2, eg.train.Ui.dp(context, 48.0f)));
        android.view.View view2 = new android.view.View(context);
        view2.setBackgroundColor(eg.train.Ui.LINE);
        row.addView(view2, eg.train.Ui.lpm(0, java.lang.Math.max(1, eg.train.Ui.dp(context, 0.6f)), 1.0f));
        return row;
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public void autoRefresh() {
        if (java.lang.System.currentTimeMillis() - this.store.feedCheckedAt() < 60000) {
            return;
        }
        eg.train.FeedSync.sync(this.store, new eg.train.FeedSync.Done() { // from class: eg.train.SearchScreen.5
            @Override // eg.train.FeedSync.Done
            public void done(int i2, int i3, int i4) {
                if (i2 != 2) {
                    eg.train.SearchScreen.this.refresh();
                }
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public boolean closeSheets() {
        android.app.Dialog dialog = this.sheet;
        if (dialog == null || !dialog.isShowing()) {
            return false;
        }
        this.sheet.dismiss();
        this.sheet = null;
        return true;
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public void refresh() {
        java.lang.String searchFrom = this.store.searchFrom();
        java.lang.String searchTo = this.store.searchTo();
        this.fromVal.setText(searchFrom.length() > 0 ? eg.train.Fmt.disp(searchFrom) : "اختار المحطة");
        this.fromVal.setTextColor(searchFrom.length() > 0 ? eg.train.Ui.TEXT : eg.train.Ui.MUTED);
        this.toVal.setText(searchTo.length() > 0 ? eg.train.Fmt.disp(searchTo) : "اختار المحطة");
        this.toVal.setTextColor(searchTo.length() > 0 ? eg.train.Ui.TEXT : eg.train.Ui.MUTED);
        eg.train.NextCard nextCard = this.next;
        if (nextCard != null) {
            nextCard.show(searchFrom, searchTo);
        }
        autoRefresh();
        this.results.removeAllViews();
        this.results.setVisibility(8);
        localAsync();
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public void startTicking() {
        this.ui.removeCallbacks(this.tick);
        this.ui.postDelayed(this.tick, 30000L);
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public void stopTicking() {
        this.ui.removeCallbacks(this.tick);
    }
}
