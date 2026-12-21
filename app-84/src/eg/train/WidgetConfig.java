package eg.train;

/* loaded from: classes.dex */
public class WidgetConfig extends android.app.Activity {
    private android.widget.TextView fromVal;
    private android.widget.LinearLayout root;
    private eg.train.Store store;
    private android.widget.TextView toVal;
    private int widgetId = 0;
    private java.lang.String from = "";
    private java.lang.String to = "";

    /* JADX INFO: Access modifiers changed from: private */
    public void build() {
        this.root.removeAllViews();
        android.widget.LinearLayout column = eg.train.Ui.column(this);
        column.setBackground(eg.train.Ui.box(eg.train.Ui.PANEL, eg.train.Ui.dp(this, 16.0f), java.lang.Math.max(1, eg.train.Ui.dp(this, 0.6f)), eg.train.Ui.LINE));
        eg.train.Ui.margin(column, this, 0.0f, 4.0f, 0.0f, 14.0f);
        column.addView(row("من", true));
        android.view.View view = new android.view.View(this);
        view.setBackgroundColor(eg.train.Ui.LINE);
        column.addView(view, eg.train.Ui.lp(-1, java.lang.Math.max(1, eg.train.Ui.dp(this, 0.6f))));
        column.addView(row("إلى", false));
        this.root.addView(column);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void done() {
        eg.train.Widget.trip(this, this.widgetId, this.from, this.to);
        eg.train.Widget.refreshAll(this);
        android.content.Intent intent = new android.content.Intent();
        intent.putExtra("appWidgetId", this.widgetId);
        setResult(-1, intent);
        finish();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void pick(final boolean z2) {
        final android.app.Dialog dialog = new android.app.Dialog(this);
        dialog.requestWindowFeature(1);
        android.widget.LinearLayout column = eg.train.Ui.column(this);
        column.setBackground(eg.train.Ui.fill(eg.train.Ui.PANEL, eg.train.Ui.dp(this, 20.0f)));
        eg.train.Ui.pad(column, this, 16.0f, 16.0f, 16.0f, 16.0f);
        android.widget.LinearLayout row = eg.train.Ui.row(this);
        row.addView(eg.train.Ui.tv((android.content.Context) this, z2 ? "محطة القيام" : "محطة الوصول", 16.0f, eg.train.Ui.TEXT, 700), eg.train.Ui.lpm(0, -2, 1.0f));
        android.widget.TextView tv = eg.train.Ui.tv((android.content.Context) this, "إلغاء", 14.0f, eg.train.Ui.GOLD, 700);
        tv.setOnClickListener(new android.view.View.OnClickListener() { // from class: eg.train.WidgetConfig.3
            @Override // android.view.View.OnClickListener
            public void onClick(android.view.View view) {
                dialog.dismiss();
            }
        });
        row.addView(tv);
        column.addView(row);
        final android.widget.EditText editText = new android.widget.EditText(this);
        editText.setHint("اكتب اسم المحطة");
        editText.setTextSize(14.5f);
        editText.setTypeface(eg.train.Ui.face(400));
        editText.setTextColor(eg.train.Ui.TEXT);
        editText.setHintTextColor(eg.train.Ui.MUTED);
        editText.setBackground(eg.train.Ui.box(eg.train.Ui.PANEL2, eg.train.Ui.dp(this, 12.0f), java.lang.Math.max(1, eg.train.Ui.dp(this, 0.6f)), eg.train.Ui.LINE));
        editText.setSingleLine(true);
        editText.setPadding(eg.train.Ui.dp(this, 14.0f), eg.train.Ui.dp(this, 10.0f), eg.train.Ui.dp(this, 14.0f), eg.train.Ui.dp(this, 10.0f));
        eg.train.Ui.margin(editText, this, 0.0f, 12.0f, 0.0f, 8.0f);
        column.addView(editText);
        android.widget.ScrollView scrollView = new android.widget.ScrollView(this);
        final android.widget.LinearLayout column2 = eg.train.Ui.column(this);
        scrollView.addView(column2);
        column.addView(scrollView, eg.train.Ui.lpm(-1, 0, 1.0f));
        final java.lang.Runnable runnable = new java.lang.Runnable() { // from class: eg.train.WidgetConfig.4
            @Override // java.lang.Runnable
            public void run() {
                java.lang.String norm = eg.train.Fmt.norm(editText.getText().toString());
                column2.removeAllViews();
                for (final java.lang.String str : eg.train.WidgetConfig.this.store.stations) {
                    if (norm.length() <= 0 || eg.train.Fmt.nameHit(str, norm)) {
                        android.widget.TextView tv2 = eg.train.Ui.tv((android.content.Context) eg.train.WidgetConfig.this, eg.train.Fmt.disp(str), 15.0f, eg.train.Ui.TEXT, 500);
                        tv2.setGravity(16);
                        eg.train.Ui.pad(tv2, eg.train.WidgetConfig.this, 10.0f, 13.0f, 10.0f, 13.0f);
                        tv2.setOnClickListener(new android.view.View.OnClickListener() { // from class: eg.train.WidgetConfig.4.1
                            @Override // android.view.View.OnClickListener
                            public void onClick(android.view.View view) {
                                android.widget.TextView textView;
                                boolean z3 = z2;
                                eg.train.WidgetConfig widgetConfig = eg.train.WidgetConfig.this;
                                if (z3) {
                                    widgetConfig.from = str;
                                    eg.train.WidgetConfig.this.fromVal.setText(eg.train.Fmt.disp(str));
                                    textView = eg.train.WidgetConfig.this.fromVal;
                                } else {
                                    widgetConfig.to = str;
                                    eg.train.WidgetConfig.this.toVal.setText(eg.train.Fmt.disp(str));
                                    textView = eg.train.WidgetConfig.this.toVal;
                                }
                                textView.setTextColor(eg.train.Ui.TEXT);
                                dialog.dismiss();
                                if (eg.train.WidgetConfig.this.from.length() <= 0 || eg.train.WidgetConfig.this.to.length() <= 0) {
                                    return;
                                }
                                eg.train.WidgetConfig.this.done();
                            }
                        });
                        column2.addView(tv2);
                    }
                }
            }
        };
        editText.addTextChangedListener(new android.text.TextWatcher() { // from class: eg.train.WidgetConfig.5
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
        dialog.show();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(eg.train.Ui.fill(0, 0));
            dialog.getWindow().setLayout(-1, (int) (getResources().getDisplayMetrics().heightPixels * 0.8d));
        }
    }

    private android.view.View row(java.lang.String str, final boolean z2) {
        android.widget.LinearLayout row = eg.train.Ui.row(this);
        eg.train.Ui.pad(row, this, 16.0f, 15.0f, 16.0f, 15.0f);
        row.addView(eg.train.Ui.tv((android.content.Context) this, str, 12.0f, eg.train.Ui.MUTED, 500), eg.train.Ui.lp(eg.train.Ui.dp(this, 32.0f), -2));
        android.widget.TextView tv = eg.train.Ui.tv((android.content.Context) this, "اختار المحطة", 15.0f, eg.train.Ui.MUTED, 400);
        if (z2) {
            this.fromVal = tv;
        } else {
            this.toVal = tv;
        }
        row.addView(tv, eg.train.Ui.lpm(0, -2, 1.0f));
        row.addView(eg.train.Ui.tv((android.content.Context) this, "‹", 14.0f, eg.train.Ui.MUTED, 400));
        row.setOnClickListener(new android.view.View.OnClickListener() { // from class: eg.train.WidgetConfig.2
            @Override // android.view.View.OnClickListener
            public void onClick(android.view.View view) {
                eg.train.WidgetConfig.this.pick(z2);
            }
        });
        return row;
    }

    @Override // android.app.Activity
    protected void onCreate(android.os.Bundle bundle) {
        super.onCreate(bundle);
        setResult(0);
        android.os.Bundle extras = getIntent() == null ? null : getIntent().getExtras();
        if (extras != null) {
            this.widgetId = extras.getInt("appWidgetId", 0);
        }
        eg.train.Ui.fonts(this);
        this.store = new eg.train.Store(this);
        this.root = eg.train.Ui.column(this);
        eg.train.Ui.loadTheme(this);
        this.root.setBackgroundColor(eg.train.Ui.BG);
        this.root.setLayoutDirection(1);
        eg.train.Ui.pad(this.root, this, 16.0f, 16.0f, 16.0f, 0.0f);
        setContentView(this.root);
        new java.lang.Thread(new java.lang.Runnable() { // from class: eg.train.WidgetConfig.1
            @Override // java.lang.Runnable
            public void run() {
                try {
                    eg.train.WidgetConfig.this.store.load();
                } catch (java.lang.Throwable unused) {
                }
                eg.train.WidgetConfig.this.runOnUiThread(new java.lang.Runnable() { // from class: eg.train.WidgetConfig.1.1
                    @Override // java.lang.Runnable
                    public void run() {
                        eg.train.WidgetConfig.this.build();
                    }
                });
            }
        }).start();
    }
}
