package eg.train;

/* JADX INFO: Access modifiers changed from: package-private */
/* loaded from: classes.dex */
public final class NextCard extends android.widget.LinearLayout {

    /* renamed from: a, reason: collision with root package name */
    private final eg.train.MainActivity a;
    private java.lang.String from;
    private int generation;
    private final eg.train.Store store;
    private java.lang.String to;

    /* JADX INFO: Access modifiers changed from: package-private */
    public NextCard(eg.train.MainActivity mainActivity, eg.train.Store store) {
        super(mainActivity);
        this.from = "";
        this.to = "";
        this.a = mainActivity;
        this.store = store;
        setOrientation(1);
        setLayoutDirection(1);
    }

    private void addNote(android.content.Context context, eg.train.Planner.Timed timed) {
        java.lang.String daysNote = eg.train.Fmt.daysNote(timed.days, timed.nf);
        if (daysNote == null) {
            return;
        }
        android.view.View tv = eg.train.Ui.tv(context, daysNote, 11.5f, eg.train.Ui.GOLD, 500);
        android.widget.LinearLayout.LayoutParams lp = eg.train.Ui.lp(-2, -2);
        lp.topMargin = eg.train.Ui.dp(context, 4.0f);
        addView(tv, lp);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void paint(eg.train.Planner.Timed timed, int i2, java.util.Calendar calendar, int i3, int i4) {
        java.lang.String str;
        java.lang.String str2;
        int i5;
        java.lang.String str3;
        eg.train.MainActivity mainActivity = this.a;
        removeAllViews();
        if (timed == null) {
            setVisibility(8);
            return;
        }
        setVisibility(0);
        if (i2 == 0) {
            setBackground(eg.train.Ui.box(eg.train.Ui.GREEN_CARD, eg.train.Ui.dp(mainActivity, 18.0f), java.lang.Math.max(1, eg.train.Ui.dp(mainActivity, 0.6f)), eg.train.Ui.GREEN_LINE));
            eg.train.Ui.pad(this, mainActivity, 18.0f, 18.0f, 18.0f, 16.0f);
            addView(eg.train.Ui.tv((android.content.Context) mainActivity, "القطار القادم من " + eg.train.Fmt.disp(this.from) + " · " + (eg.train.Fmt.WEEK[calendar.get(7) - 1] + " " + calendar.get(5) + "/" + (calendar.get(2) + 1)), 12.5f, eg.train.Ui.GREEN_SOFT, 500));
            addView(eg.train.Ui.tv((android.content.Context) mainActivity, eg.train.Fmt.iso(eg.train.Fmt.ar(timed.dep)), 37.0f, eg.train.Ui.TEXT, 700));
            int mins = eg.train.Fmt.mins(timed.dep) - i4;
            java.lang.StringBuilder sb = new java.lang.StringBuilder("قطار ");
            sb.append(eg.train.Fmt.iso(timed.n));
            sb.append(" · يوصل ");
            sb.append(eg.train.Fmt.iso(eg.train.Fmt.ar(timed.arr)));
            sb.append(" · باقي ");
            java.lang.StringBuilder sb2 = new java.lang.StringBuilder();
            if (mins >= 60) {
                str3 = (mins / 60) + " ساعة و";
            } else {
                str3 = "";
            }
            sb2.append(str3);
            sb2.append(mins % 60);
            sb2.append(" دقيقة");
            sb.append(eg.train.Fmt.iso(sb2.toString()));
            str2 = sb.toString();
            i5 = eg.train.Ui.GREEN_SOFT2;
        } else {
            setBackground(eg.train.Ui.box(eg.train.Ui.PANEL, eg.train.Ui.dp(mainActivity, 18.0f), java.lang.Math.max(1, eg.train.Ui.dp(mainActivity, 0.6f)), eg.train.Ui.LINE));
            eg.train.Ui.pad(this, mainActivity, 18.0f, 18.0f, 18.0f, 16.0f);
            addView(eg.train.Ui.tv((android.content.Context) mainActivity, "مفيش قطارات باقية النهاردة على الخط ده", 12.5f, eg.train.Ui.MUTED, 500));
            java.lang.StringBuilder sb3 = new java.lang.StringBuilder();
            if (i2 == 1) {
                str = "أول قطار بكرة ";
            } else {
                str = "أول قطار يوم " + eg.train.Fmt.dayName((i3 + i2) % 7) + " ";
            }
            sb3.append(str);
            sb3.append(eg.train.Fmt.iso(eg.train.Fmt.ar(timed.dep)));
            addView(eg.train.Ui.tv((android.content.Context) mainActivity, sb3.toString(), 19.0f, eg.train.Ui.TEXT, 700));
            str2 = "قطار " + eg.train.Fmt.iso(timed.n) + " · يوصل " + eg.train.Fmt.iso(eg.train.Fmt.ar(timed.arr));
            i5 = eg.train.Ui.MUTED;
        }
        addView(eg.train.Ui.tv((android.content.Context) mainActivity, str2, 13.5f, i5, 400));
        addNote(mainActivity, timed);
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public void render() {
        final int i2 = this.generation + 1;
        this.generation = i2;
        final java.lang.String str = this.from;
        final java.lang.String str2 = this.to;
        if (str.isEmpty() || str2.isEmpty()) {
            setVisibility(8);
            return;
        }
        final java.util.Calendar calendar = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("Africa/Cairo"));
        final int i3 = calendar.get(7) - 1;
        final int i4 = calendar.get(12) + (calendar.get(11) * 60);
        final java.util.List<eg.train.Model.Line> list = this.store.lines;
        final int dataStamp = this.store.dataStamp();
        new java.lang.Thread(new java.lang.Runnable() { // from class: eg.train.NextCard.1
            @Override // java.lang.Runnable
            public void run() {
                final eg.train.Planner.Timed[] timedRef = new eg.train.Planner.Timed[1];
                final int[] iRef = new int[1];
                int i5 = 0;
                while (i5 <= 7) {
                    for (eg.train.Planner.Timed timed2 : eg.train.Planner.direct(list, str, str2, (i3 + i5) % 7, dataStamp)) {
                        if (i5 > 0 || eg.train.Fmt.mins(timed2.dep) >= i4) {
                            timedRef[0] = timed2;
                            break;
                        }
                    }
                    if (timedRef[0] != null) {
                        iRef[0] = i5;
                        break;
                    } else {
                        i5++;
                    }
                }
                eg.train.NextCard.this.a.runOnUiThread(new java.lang.Runnable() { // from class: eg.train.NextCard.1.1
                    @Override // java.lang.Runnable
                    public void run() {
                        if (i2 == eg.train.NextCard.this.generation) {
                            if (list == eg.train.NextCard.this.store.lines) {
                                eg.train.NextCard.this.paint(timedRef[0], iRef[0], calendar, i3, i4);
                            }
                        }
                    }
                });
            }
        }).start();
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public void show(java.lang.String str, java.lang.String str2) {
        if (!this.from.equals(str) || !this.to.equals(str2)) {
            setVisibility(8);
        }
        this.from = str;
        this.to = str2;
        render();
    }
}
