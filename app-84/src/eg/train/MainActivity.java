package eg.train;

/* loaded from: classes.dex */
public class MainActivity extends android.app.Activity {
    static final float NAME_SP = 19.5f;
    static final float NAME_SPACING = 0.01f;
    private static final long SESSION_END_MS = 30000;
    private static final java.lang.String SITE = "https://egtrain.pages.dev";
    private static java.lang.Runnable sessionEnd;
    private static long sessionStart;
    private static android.os.Handler sessionTimer;
    private android.widget.LinearLayout banner;
    private android.widget.ProgressBar bannerBar;
    private android.widget.TextView bannerBtn;
    private java.lang.Runnable bannerHide;
    private boolean bannerInstalls;
    private android.widget.TextView bannerText;
    private boolean booted;
    private boolean checkedThisOpen;
    private android.widget.LinearLayout content;
    private boolean downloading;
    private boolean lightMode;
    private android.widget.LinearLayout notifBar;
    private boolean pendingInstall;
    private java.lang.String pendingSha;
    private java.lang.String pendingUrl;
    eg.train.SearchScreen search;
    private boolean spinning;
    eg.train.Store store;
    private android.widget.TextView tabSearch;
    private android.widget.TextView tabTrip;
    eg.train.TripScreen trip;
    private android.widget.TextView updIcon;
    private java.lang.String tab = "search";
    private final android.os.Handler ui = new android.os.Handler(android.os.Looper.getMainLooper());
    private final java.lang.Runnable spinTick = new java.lang.Runnable() { // from class: eg.train.MainActivity.13
        @Override // java.lang.Runnable
        public void run() {
            if (!eg.train.MainActivity.this.spinning || eg.train.MainActivity.this.updIcon == null) {
                return;
            }
            eg.train.MainActivity.this.updIcon.setRotation((eg.train.MainActivity.this.updIcon.getRotation() + 30.0f) % 360.0f);
            eg.train.MainActivity.this.ui.postDelayed(this, 40L);
        }
    };

    /* JADX INFO: Access modifiers changed from: package-private */
    /* loaded from: classes.dex */
    public final class Check {
        int changes;
        boolean done;
        boolean failed;
        int lines;
        java.lang.String name;
        boolean newer;
        int result;
        java.lang.String sha;
        boolean skipped;
        java.lang.String url;

        private Check() {
            this.name = "";
            this.url = "";
            this.sha = "";
            this.result = -1;
        }
    }

    /* loaded from: classes.dex */
    interface Fix {
        void on(java.lang.Double d2, java.lang.Double d3, float f2);
    }

    private void applySystemBars() {
        try {
            getWindow().setStatusBarColor(eg.train.Ui.BG);
            getWindow().setNavigationBarColor(eg.train.Ui.BG);
            getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(eg.train.Ui.BG));
            int systemUiVisibility = getWindow().getDecorView().getSystemUiVisibility();
            boolean z2 = this.lightMode;
            int i2 = z2 ? systemUiVisibility | 8192 : systemUiVisibility & (-8193);
            if (android.os.Build.VERSION.SDK_INT >= 26) {
                i2 = z2 ? i2 | 16 : i2 & (-17);
            }
            getWindow().getDecorView().setSystemUiVisibility(i2);
        } catch (java.lang.Throwable unused) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void askNotifications() {
        boolean shouldShowRequestPermissionRationale;
        if (android.os.Build.VERSION.SDK_INT < 33) {
            openNotifSettings();
            return;
        }
        boolean z2 = getSharedPreferences("egt_upd", 0).getBoolean("notif_asked", false);
        shouldShowRequestPermissionRationale = shouldShowRequestPermissionRationale("android.permission.POST_NOTIFICATIONS");
        if (z2 && !shouldShowRequestPermissionRationale) {
            openNotifSettings();
            return;
        }
        getSharedPreferences("egt_upd", 0).edit().putBoolean("notif_asked", true).apply();
        try {
            requestPermissions(new java.lang.String[]{"android.permission.POST_NOTIFICATIONS"}, 78);
        } catch (java.lang.Throwable unused) {
            openNotifSettings();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void askUpdateNotifications() {
        int checkSelfPermission;
        try {
            if (android.os.Build.VERSION.SDK_INT < 33) {
                return;
            }
            android.content.SharedPreferences sharedPreferences = getSharedPreferences("egt_upd", 0);
            if (sharedPreferences.getBoolean("asked", false)) {
                return;
            }
            checkSelfPermission = checkSelfPermission("android.permission.POST_NOTIFICATIONS");
            if (checkSelfPermission == 0) {
                return;
            }
            sharedPreferences.edit().putBoolean("asked", true).apply();
            requestPermissions(new java.lang.String[]{"android.permission.POST_NOTIFICATIONS"}, 77);
        } catch (java.lang.Throwable unused) {
        }
    }

    private void boot() {
        if (this.booted) {
            return;
        }
        this.booted = true;
        eg.train.Ui.loadTheme(this);
        this.lightMode = eg.train.Ui.light;
        applySystemBars();
        eg.train.Ui.fonts(this);
        this.store = new eg.train.Store(this);
        setContentView(loadingView());
        try {
            eg.train.Fcm.start(this);
        } catch (java.lang.Throwable unused) {
        }
        try {
            eg.train.Analytics.firebase(this);
        } catch (java.lang.Throwable unused2) {
        }
        if (!eg.train.Flags.test(this)) {
            scheduleUpdateCheck();
            eg.train.Analytics.ping(this);
        }
        new java.lang.Thread(new java.lang.Runnable() { // from class: eg.train.MainActivity.1
            @Override // java.lang.Runnable
            public void run() {
                try {
                    eg.train.MainActivity.this.store.load();
                } catch (java.lang.Throwable unused3) {
                }
                eg.train.MainActivity.this.runOnUiThread(new java.lang.Runnable() { // from class: eg.train.MainActivity.1.1
                    @Override // java.lang.Runnable
                    public void run() {
                        if (eg.train.MainActivity.this.isFinishing()) {
                            return;
                        }
                        eg.train.MainActivity.this.build();
                        if (eg.train.Flags.test(eg.train.MainActivity.this)) {
                            return;
                        }
                        try {
                            eg.train.MainActivity.this.checkUpdate(false);
                        } catch (java.lang.Throwable unused4) {
                        }
                    }
                });
            }
        }).start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void build() {
        android.widget.LinearLayout column = eg.train.Ui.column(this);
        column.setBackgroundColor(eg.train.Ui.BG);
        column.setLayoutDirection(1);
        column.addView(header());
        column.addView(tabs());
        android.widget.LinearLayout column2 = eg.train.Ui.column(this);
        this.banner = column2;
        column2.setBackground(eg.train.Ui.box(eg.train.Ui.GOLD_BG, eg.train.Ui.dp(this, 13.0f), java.lang.Math.max(1, eg.train.Ui.dp(this, 0.6f)), eg.train.Ui.GOLD_LINE));
        eg.train.Ui.pad(this.banner, this, 13.0f, 11.0f, 13.0f, 11.0f);
        android.widget.LinearLayout row = eg.train.Ui.row(this);
        android.widget.TextView tv = eg.train.Ui.tv((android.content.Context) this, "", 13.0f, eg.train.Ui.BANNER_WARN, 500);
        this.bannerText = tv;
        tv.setLineSpacing(eg.train.Ui.dp(this, 2.0f), 1.0f);
        row.addView(this.bannerText, eg.train.Ui.lpm(0, -2, 1.0f));
        android.widget.TextView tv2 = eg.train.Ui.tv((android.content.Context) this, "", 13.0f, eg.train.Ui.ON_FILL, 700);
        this.bannerBtn = tv2;
        tv2.setBackground(eg.train.Ui.fill(eg.train.Ui.FILL, eg.train.Ui.dp(this, 10.0f)));
        eg.train.Ui.pad(this.bannerBtn, this, 12.0f, 7.0f, 12.0f, 7.0f);
        this.bannerBtn.setVisibility(8);
        this.bannerBtn.setOnClickListener(new android.view.View.OnClickListener() { // from class: eg.train.MainActivity.2
            @Override // android.view.View.OnClickListener
            public void onClick(android.view.View view) {
                eg.train.MainActivity.this.onBannerAction();
            }
        });
        row.addView(this.bannerBtn);
        this.banner.addView(row);
        android.widget.ProgressBar progressBar = new android.widget.ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        this.bannerBar = progressBar;
        progressBar.setMax(100);
        this.bannerBar.setVisibility(8);
        try {
            this.bannerBar.setProgressTintList(android.content.res.ColorStateList.valueOf(eg.train.Ui.GOLD));
        } catch (java.lang.Throwable unused) {
        }
        android.widget.LinearLayout.LayoutParams layoutParams = new android.widget.LinearLayout.LayoutParams(-1, eg.train.Ui.dp(this, 4.0f));
        layoutParams.topMargin = eg.train.Ui.dp(this, 9.0f);
        this.banner.addView(this.bannerBar, layoutParams);
        this.banner.setVisibility(8);
        android.widget.LinearLayout column3 = eg.train.Ui.column(this);
        column3.addView(this.banner);
        eg.train.Ui.margin(this.banner, this, 16.0f, 0.0f, 16.0f, 0.0f);
        android.widget.LinearLayout column4 = eg.train.Ui.column(this);
        this.notifBar = column4;
        column4.setBackground(eg.train.Ui.box(eg.train.Ui.GOLD_BG, eg.train.Ui.dp(this, 13.0f), java.lang.Math.max(1, eg.train.Ui.dp(this, 0.6f)), eg.train.Ui.GOLD_LINE));
        eg.train.Ui.pad(this.notifBar, this, 13.0f, 11.0f, 13.0f, 11.0f);
        android.widget.LinearLayout row2 = eg.train.Ui.row(this);
        row2.addView(eg.train.Ui.tv((android.content.Context) this, "فعّل الإشعارات عشان يوصلك أي جديد.", 13.0f, eg.train.Ui.BANNER_WARN, 500), eg.train.Ui.lpm(0, -2, 1.0f));
        android.widget.TextView tv3 = eg.train.Ui.tv((android.content.Context) this, "فعّل", 13.0f, eg.train.Ui.ON_FILL, 700);
        tv3.setBackground(eg.train.Ui.fill(eg.train.Ui.FILL, eg.train.Ui.dp(this, 10.0f)));
        eg.train.Ui.pad(tv3, this, 12.0f, 7.0f, 12.0f, 7.0f);
        tv3.setOnClickListener(new android.view.View.OnClickListener() { // from class: eg.train.MainActivity.3
            @Override // android.view.View.OnClickListener
            public void onClick(android.view.View view) {
                eg.train.MainActivity.this.askNotifications();
            }
        });
        row2.addView(tv3);
        this.notifBar.addView(row2);
        column3.addView(this.notifBar);
        eg.train.Ui.margin(this.notifBar, this, 16.0f, 0.0f, 16.0f, 12.0f);
        column.addView(column3);
        android.widget.ScrollView scrollView = new android.widget.ScrollView(this);
        scrollView.setFillViewport(false);
        scrollView.setVerticalScrollBarEnabled(false);
        android.widget.LinearLayout column5 = eg.train.Ui.column(this);
        this.content = column5;
        eg.train.Ui.pad(column5, this, 16.0f, 0.0f, 16.0f, 0.0f);
        this.search = new eg.train.SearchScreen(this, this.store);
        this.trip = new eg.train.TripScreen(this, this.store);
        this.content.addView(this.search);
        this.content.addView(this.trip);
        this.trip.setVisibility(8);
        this.content.addView(footer());
        scrollView.addView(this.content);
        column.addView(scrollView, eg.train.Ui.lpm(-1, 0, 1.0f));
        setContentView(column);
        showTab("search");
        refreshNotifBar();
        openFromWidget(getIntent());
    }

    private void checkTimetableOnOpen() {
        if (this.checkedThisOpen) {
            return;
        }
        this.checkedThisOpen = true;
        eg.train.FeedSync.sync(this.store, new eg.train.FeedSync.Done() { // from class: eg.train.MainActivity.18
            @Override // eg.train.FeedSync.Done
            public void done(int i2, int i3, int i4) {
                eg.train.SearchScreen searchScreen;
                if (i2 != 1 || "trip".equals(eg.train.MainActivity.this.tab) || (searchScreen = eg.train.MainActivity.this.search) == null) {
                    return;
                }
                searchScreen.refresh();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public java.lang.String downloadFailed(java.lang.String str) {
        if (str == null) {
            str = "";
        }
        return (str.equals("sha") || str.equals("size")) ? "الملف اللي نزل مش مطابق للأصل، فمسحته. جرّب تاني." : str.startsWith("http") ? "سيرفر التحميل رد بخطأ. جرّب تاني بعد شوية." : "التحميل فشل. اتأكد من النت وجرّب تاني.";
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX WARN: Removed duplicated region for block: B:19:0x00e7  */
    /* JADX WARN: Removed duplicated region for block: B:22:? A[RETURN, SYNTHETIC] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
    public void finishCheck(eg.train.MainActivity.Check check, eg.train.MainActivity.Check check2) {
        stopSpin();
        java.lang.String version = myVersion();
        java.lang.String head;
        if (check.failed) {
            head = "مش قادر أتحقق من نسخة التطبيق";
        } else if (check.newer) {
            head = "في نسخة جديدة: " + check.name + " · نسختك " + version;
        } else {
            head = "التطبيق محدّث لآخر نسخة (" + version + ")";
        }
        java.lang.String lines;
        if (check2.result == 1) {
            lines = "اتحدّثت الجداول: " + check2.lines + " خط" + (check2.changes > 0 ? " · " + check2.changes + " تغيير" : " · مفيش تغييرات");
        } else if (check2.result == 0) {
            lines = "الخطوط على آخر نسخة";
        } else {
            lines = "الخطوط زي ما هي";
        }
        if (check.skipped) {
            showBanner(lines, null, false, check2.result == 0);
        } else if (check.newer) {
            this.pendingUrl = check.url;
            this.pendingSha = check.sha;
            this.bannerInstalls = true;
            showBanner(head + " · " + lines, "تحديث", false, false);
        } else if (check.failed && check2.result != 1 && check2.result != 0) {
            showBanner("مش قادر أتحقق دلوقتي. جرّب تاني.", null, true, false);
            hideBannerSoon(3000);
            showBanner(head + " · " + lines, null, false, check2.result == 0);
        } else {
            showBanner(head + " · " + lines, null, false, check2.result == 0);
        }
        hideBannerSoon(4000);
        eg.train.SearchScreen searchScreen = this.search;
        if (searchScreen != null) {
            searchScreen.refresh();
        }
    }

    private android.view.View footer() {
        android.widget.LinearLayout column = eg.train.Ui.column(this);
        column.setGravity(17);
        eg.train.Ui.pad(column, this, 0.0f, 24.0f, 0.0f, 22.0f);
        android.widget.TextView tv = eg.train.Ui.tv((android.content.Context) this, "Made by Eslam abdelqader", 12.5f, eg.train.Ui.MUTED, 400);
        tv.setLayoutDirection(0);
        tv.setTextDirection(3);
        tv.setGravity(1);
        column.addView(tv);
        android.widget.LinearLayout row = eg.train.Ui.row(this);
        row.setGravity(17);
        row.setLayoutDirection(1);
        row.addView(socButton("f", "https://www.facebook.com/share/1CkkncxDPm/"));
        row.addView(socButton("◎", "https://www.instagram.com/eapfm"));
        android.widget.LinearLayout.LayoutParams lp = eg.train.Ui.lp(-1, -2);
        lp.setMargins(0, eg.train.Ui.dp(this, 10.0f), 0, 0);
        column.addView(row, lp);
        return column;
    }

    private android.view.View header() {
        android.widget.LinearLayout row = eg.train.Ui.row(this);
        eg.train.Ui.pad(row, this, 16.0f, 14.0f, 16.0f, 6.0f);
        android.widget.ImageView imageView = new android.widget.ImageView(this);
        imageView.setImageResource(eg.train.R.mipmap.ic_launcher);
        imageView.setBackground(eg.train.Ui.box(eg.train.Ui.MARK_BG, eg.train.Ui.dp(this, 13.0f), java.lang.Math.max(1, eg.train.Ui.dp(this, 0.6f)), eg.train.Ui.LINE));
        int dp = eg.train.Ui.dp(this, 46.0f);
        row.addView(imageView, eg.train.Ui.lp(dp, dp));
        android.widget.LinearLayout column = eg.train.Ui.column(this);
        android.widget.LinearLayout row2 = eg.train.Ui.row(this);
        row2.addView(nameView());
        if (getPackageName() != null && getPackageName().endsWith(".test")) {
            android.widget.TextView tv = eg.train.Ui.tv((android.content.Context) this, "نسخة تجريبية", 10.5f, eg.train.Ui.GOLD, 700);
            tv.setSingleLine(true);
            tv.setBackground(eg.train.Ui.box(eg.train.Ui.PANEL2, eg.train.Ui.dp(this, 8.0f), java.lang.Math.max(1, eg.train.Ui.dp(this, 0.6f)), eg.train.Ui.GOLD_LINE));
            eg.train.Ui.pad(tv, this, 8.0f, 4.0f, 8.0f, 4.0f);
            android.widget.LinearLayout.LayoutParams lp = eg.train.Ui.lp(-2, -2);
            lp.setMarginStart(eg.train.Ui.dp(this, 8.0f));
            row2.addView(tv, lp);
        }
        column.addView(row2);
        column.addView(eg.train.Ui.tv((android.content.Context) this, "مواعيد قطارات سكك حديد مصر", 12.5f, eg.train.Ui.MUTED, 400));
        row.addView(column, eg.train.Ui.lpm(0, -2, 1.0f));
        eg.train.Ui.margin(column, this, 10.0f, 0.0f, 14.0f, 0.0f);
        android.widget.TextView tv2 = eg.train.Ui.tv((android.content.Context) this, "⋮", 18.0f, eg.train.Ui.MUTED, 600);
        tv2.setGravity(17);
        tv2.setBackground(eg.train.Ui.box(eg.train.Ui.PANEL, eg.train.Ui.dp(this, 17.0f), java.lang.Math.max(1, eg.train.Ui.dp(this, 0.6f)), eg.train.Ui.LINE));
        int dp2 = eg.train.Ui.dp(this, 34.0f);
        tv2.setOnClickListener(new android.view.View.OnClickListener() { // from class: eg.train.MainActivity.4
            @Override // android.view.View.OnClickListener
            public void onClick(android.view.View view) {
                eg.train.MainActivity.this.openMenu(view);
            }
        });
        row.addView(tv2, eg.train.Ui.lp(dp2, dp2));
        return row;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void installUpdate() {
        boolean z2;
        if (android.os.Build.VERSION.SDK_INT >= 26) {
            try {
                z2 = getPackageManager().canRequestPackageInstalls();
            } catch (java.lang.Throwable unused) {
                z2 = true;
            }
            if (!z2) {
                this.pendingInstall = true;
                try {
                    android.content.Intent intent = new android.content.Intent("android.settings.MANAGE_UNKNOWN_APP_SOURCES", android.net.Uri.parse("package:" + getPackageName()));
                    intent.addFlags(268435456);
                    startActivity(intent);
                    showBanner("فعّل «تثبيت تطبيقات غير معروفة» لـEG.Train، وارجع هنا وهيكمّل لوحده.", null, false, false);
                    return;
                } catch (java.lang.Throwable unused2) {
                    showBanner("مش قادر أفتح شاشة الإذن. افتحها من إعدادات التطبيق.", null, true, false);
                    return;
                }
            }
        }
        this.pendingInstall = false;
        android.net.Uri uri = eg.train.ApkProvider.uri();
        try {
            try {
                android.content.Intent intent2 = new android.content.Intent("android.intent.action.INSTALL_PACKAGE", uri);
                intent2.addFlags(268435457);
                intent2.putExtra("android.intent.extra.NOT_UNKNOWN_SOURCE", true);
                startActivity(intent2);
                showBanner("كمّل التركيب من الشاشة اللي فتحت.", null, false, true);
            } catch (java.lang.Throwable unused3) {
                showBanner("مش قادر أفتح شاشة التركيب.", null, true, false);
            }
        } catch (java.lang.Throwable unused4) {
            android.content.Intent intent3 = new android.content.Intent("android.intent.action.VIEW");
            intent3.setDataAndType(uri, "application/vnd.android.package-archive");
            intent3.addFlags(268435457);
            startActivity(intent3);
            showBanner("كمّل التركيب من الشاشة اللي فتحت.", null, false, true);
        }
    }

    private android.view.View loadingView() {
        android.widget.LinearLayout column = eg.train.Ui.column(this);
        column.setBackgroundColor(eg.train.Ui.BG);
        column.setGravity(17);
        android.widget.TextView tv = eg.train.Ui.tv((android.content.Context) this, "بيجهّز البيانات…", 14.0f, eg.train.Ui.MUTED, 500);
        tv.setGravity(17);
        column.addView(tv);
        return column;
    }

    private android.view.View menuRow(final android.widget.PopupWindow popupWindow, java.lang.String str, java.lang.String str2, final int i2) {
        android.widget.LinearLayout row = eg.train.Ui.row(this);
        row.setGravity(16);
        eg.train.Ui.pad(row, this, 12.0f, 0.0f, 12.0f, 0.0f);
        android.widget.TextView tv = eg.train.Ui.tv((android.content.Context) this, str, 15.0f, eg.train.Ui.MUTED, 500);
        tv.setGravity(17);
        row.addView(tv, eg.train.Ui.lp(eg.train.Ui.dp(this, 26.0f), eg.train.Ui.dp(this, 44.0f)));
        row.addView(eg.train.Ui.tv((android.content.Context) this, str2, 13.5f, eg.train.Ui.TEXT, 500), eg.train.Ui.lpm(0, -2, 1.0f));
        row.setOnClickListener(new android.view.View.OnClickListener() { // from class: eg.train.MainActivity.9
            @Override // android.view.View.OnClickListener
            public void onClick(android.view.View view) {
                popupWindow.dismiss();
                int i3 = i2;
                if (i3 == 1) {
                    eg.train.MainActivity.this.checkUpdate(true);
                } else if (i3 != 2) {
                    eg.train.MainActivity.this.openSite();
                } else {
                    eg.train.MainActivity mainActivity = eg.train.MainActivity.this;
                    mainActivity.switchTheme(true ^ mainActivity.lightMode);
                }
            }
        });
        return row;
    }

    private java.lang.String myVersion() {
        try {
            android.content.pm.PackageInfo packageInfo = getPackageManager().getPackageInfo(getPackageName(), 0);
            return packageInfo.versionName;
        } catch (java.lang.Throwable unused) {
            return "";
        }
    }

    private android.widget.TextView nameView() {
        android.text.SpannableString spannableString = new android.text.SpannableString("EG.Train");
        spannableString.setSpan(new android.text.style.ForegroundColorSpan(eg.train.Ui.GOLD), 0, 3, 33);
        spannableString.setSpan(new android.text.style.ForegroundColorSpan(eg.train.Ui.TEXT), 3, spannableString.length(), 33);
        android.widget.TextView tv = eg.train.Ui.tv(this, spannableString, NAME_SP, eg.train.Ui.TEXT, 400);
        tv.setTypeface(eg.train.Ui.nameFace(), 0);
        tv.setLetterSpacing(NAME_SPACING);
        return tv;
    }

    private boolean notifAllowed() {
        android.app.NotificationManager notificationManager;
        boolean areNotificationsEnabled;
        int checkSelfPermission;
        try {
            int i2 = android.os.Build.VERSION.SDK_INT;
            if (i2 >= 33) {
                checkSelfPermission = checkSelfPermission("android.permission.POST_NOTIFICATIONS");
                if (checkSelfPermission != 0) {
                    return false;
                }
            }
            if (i2 >= 24 && (notificationManager = (android.app.NotificationManager) getSystemService("notification")) != null) {
                areNotificationsEnabled = notificationManager.areNotificationsEnabled();
                if (!areNotificationsEnabled) {
                    return false;
                }
            }
        } catch (java.lang.Throwable unused) {
        }
        return true;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onBannerAction() {
        if (this.bannerInstalls) {
            startDownload();
        } else {
            hideBannerSoon(0);
        }
    }

    private void openFromWidget(android.content.Intent intent) {
        if (intent == null || !intent.getBooleanExtra("search", false)) {
            return;
        }
        java.lang.String stringExtra = intent.getStringExtra("from");
        java.lang.String stringExtra2 = intent.getStringExtra("to");
        if (stringExtra != null && stringExtra2 != null && stringExtra.length() > 0 && stringExtra2.length() > 0) {
            this.store.searchStations(stringExtra, stringExtra2);
        }
        showTab("search");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void openMenu(android.view.View view) {
        android.widget.PopupWindow popupWindow = new android.widget.PopupWindow();
        android.widget.LinearLayout column = eg.train.Ui.column(this);
        column.setBackground(eg.train.Ui.box(eg.train.Ui.PANEL, eg.train.Ui.dp(this, 13.0f), java.lang.Math.max(1, eg.train.Ui.dp(this, 0.6f)), eg.train.Ui.LINE));
        eg.train.Ui.pad(column, this, 6.0f, 6.0f, 6.0f, 6.0f);
        column.addView(menuRow(popupWindow, "⟳", "التحديث", 1));
        column.addView(menuRow(popupWindow, this.lightMode ? "☾" : "☀", "تبديل الألوان", 2));
        column.addView(menuRow(popupWindow, "↗", "لينك الموقع", 3));
        popupWindow.setContentView(column);
        popupWindow.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0));
        popupWindow.setOutsideTouchable(true);
        popupWindow.setFocusable(true);
        popupWindow.setWidth(eg.train.Ui.dp(this, 196.0f));
        popupWindow.setHeight(-2);
        popupWindow.showAsDropDown(view, 0, eg.train.Ui.dp(this, 6.0f));
    }

    private void openNotifSettings() {
        try {
            android.content.Intent intent = new android.content.Intent("android.settings.APP_NOTIFICATION_SETTINGS");
            intent.putExtra("android.provider.extra.APP_PACKAGE", getPackageName());
            startActivity(intent);
        } catch (java.lang.Throwable unused) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void openSite() {
        try {
            startActivity(new android.content.Intent("android.intent.action.VIEW", android.net.Uri.parse(SITE)));
        } catch (java.lang.Throwable unused) {
        }
    }

    private void paint(android.widget.TextView textView, boolean z2) {
        textView.setTextColor(z2 ? eg.train.Ui.TEXT : eg.train.Ui.MUTED);
        textView.setBackground(z2 ? eg.train.Ui.box(eg.train.Ui.TAB_ON, eg.train.Ui.dp(this, 10.0f), 0, 0) : null);
    }

    private void refreshNotifBar() {
        android.widget.LinearLayout linearLayout = this.notifBar;
        if (linearLayout == null) {
            return;
        }
        linearLayout.setVisibility(notifAllowed() ? 8 : 0);
    }

    private void scheduleUpdateCheck() {
        android.app.job.JobInfo pendingJob;
        try {
            android.app.job.JobScheduler jobScheduler = (android.app.job.JobScheduler) getSystemService("jobscheduler");
            if (jobScheduler != null) {
                pendingJob = jobScheduler.getPendingJob(7001);
                if (pendingJob == null) {
                    jobScheduler.schedule(new android.app.job.JobInfo.Builder(7001, new android.content.ComponentName(this, (java.lang.Class<?>) eg.train.UpdateJob.class)).setPeriodic(3600000L).setRequiredNetworkType(1).setPersisted(true).build());
                }
            }
        } catch (java.lang.Throwable unused) {
        }
    }

    private void sessionPause() {
        if (eg.train.Flags.test(this) || sessionStart == 0) {
            return;
        }
        if (sessionTimer == null) {
            sessionTimer = new android.os.Handler(getMainLooper());
        }
        if (sessionEnd == null) {
            sessionEnd = new java.lang.Runnable() { // from class: eg.train.MainActivity.17
                @Override // java.lang.Runnable
                public void run() {
                    long j2 = eg.train.MainActivity.sessionStart;
                    long unused = eg.train.MainActivity.sessionStart = 0L;
                    if (j2 > 0) {
                        eg.train.Analytics.session(eg.train.MainActivity.this.getApplicationContext(), java.lang.System.currentTimeMillis() - j2);
                    }
                }
            };
        }
        sessionTimer.removeCallbacks(sessionEnd);
        sessionTimer.postDelayed(sessionEnd, SESSION_END_MS);
    }

    private void sessionResume() {
        java.lang.Runnable runnable;
        if (eg.train.Flags.test(this)) {
            return;
        }
        android.os.Handler handler = sessionTimer;
        if (handler != null && (runnable = sessionEnd) != null) {
            handler.removeCallbacks(runnable);
        }
        if (sessionStart == 0) {
            sessionStart = java.lang.System.currentTimeMillis();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setBannerProgress(int i2) {
        android.widget.ProgressBar progressBar = this.bannerBar;
        if (progressBar == null) {
            return;
        }
        if (i2 < 0) {
            progressBar.setVisibility(8);
        } else {
            progressBar.setProgress(i2);
            this.bannerBar.setVisibility(0);
        }
    }

    private android.widget.TextView socButton(java.lang.String str, final java.lang.String str2) {
        android.widget.TextView tv = eg.train.Ui.tv((android.content.Context) this, str, 17.0f, eg.train.Ui.MUTED, 600);
        tv.setGravity(17);
        tv.setBackground(eg.train.Ui.box(0, eg.train.Ui.dp(this, 21.0f), java.lang.Math.max(1, eg.train.Ui.dp(this, 0.6f)), eg.train.Ui.HEAD_LINE));
        int dp = eg.train.Ui.dp(this, 42.0f);
        android.widget.LinearLayout.LayoutParams lp = eg.train.Ui.lp(dp, dp);
        lp.setMargins(eg.train.Ui.dp(this, 7.0f), 0, eg.train.Ui.dp(this, 7.0f), 0);
        tv.setLayoutParams(lp);
        tv.setOnClickListener(new android.view.View.OnClickListener() { // from class: eg.train.MainActivity.7
            @Override // android.view.View.OnClickListener
            public void onClick(android.view.View view) {
                eg.train.MainActivity.this.openLink(str2);
            }
        });
        return tv;
    }

    private void startDownload() {
        java.lang.String str;
        this.bannerInstalls = false;
        if (this.downloading || (str = this.pendingUrl) == null || str.length() == 0) {
            return;
        }
        this.downloading = true;
        showBanner("بيحمّل التحديث… 0%", null, false, false);
        setBannerProgress(0);
        eg.train.Downloader.start(this, this.pendingUrl, this.pendingSha, new eg.train.Downloader.Cb() { // from class: eg.train.MainActivity.14
            @Override // eg.train.Downloader.Cb
            public void done(boolean z2, java.lang.String str2) {
                eg.train.MainActivity.this.downloading = false;
                eg.train.MainActivity.this.setBannerProgress(-1);
                if (z2) {
                    eg.train.MainActivity.this.installUpdate();
                    return;
                }
                eg.train.MainActivity.this.bannerInstalls = true;
                eg.train.MainActivity mainActivity = eg.train.MainActivity.this;
                mainActivity.showBanner(mainActivity.downloadFailed(str2), "جرّب تاني", true, false);
            }

            @Override // eg.train.Downloader.Cb
            public void progress(int i2, long j2, long j3) {
                if (i2 < 0) {
                    eg.train.MainActivity.this.showBanner("بيحمّل التحديث… " + (j2 / 1048576) + " ميجا", null, false, false);
                    return;
                }
                eg.train.MainActivity.this.setBannerProgress(i2);
                eg.train.MainActivity.this.showBanner("بيحمّل التحديث… " + i2 + "%", null, false, false);
            }
        });
    }

    private void startSpin() {
        if (this.updIcon == null) {
            return;
        }
        this.spinning = true;
        this.ui.removeCallbacks(this.spinTick);
        this.ui.post(this.spinTick);
    }

    private void stopSpin() {
        this.spinning = false;
        this.ui.removeCallbacks(this.spinTick);
        android.widget.TextView textView = this.updIcon;
        if (textView != null) {
            textView.setRotation(0.0f);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void switchTheme(boolean z2) {
        getSharedPreferences("egt_ui", 0).edit().putBoolean("light", z2).apply();
        this.lightMode = z2;
        eg.train.Ui.setTheme(z2);
        recreate();
    }

    private android.widget.TextView tabButton(java.lang.String str) {
        android.widget.TextView tv = eg.train.Ui.tv((android.content.Context) this, str, 14.5f, eg.train.Ui.MUTED, 600);
        tv.setGravity(17);
        eg.train.Ui.pad(tv, this, 6.0f, 11.0f, 6.0f, 11.0f);
        return tv;
    }

    private android.view.View tabs() {
        android.widget.LinearLayout row = eg.train.Ui.row(this);
        row.setBackground(eg.train.Ui.box(eg.train.Ui.PANEL, eg.train.Ui.dp(this, 14.0f), java.lang.Math.max(1, eg.train.Ui.dp(this, 0.6f)), eg.train.Ui.LINE));
        eg.train.Ui.pad(row, this, 5.0f, 5.0f, 5.0f, 5.0f);
        eg.train.Ui.margin(row, this, 16.0f, 12.0f, 16.0f, 16.0f);
        this.tabSearch = tabButton("استعلام");
        this.tabTrip = tabButton("رحلتي");
        row.addView(this.tabSearch, eg.train.Ui.lpm(0, -2, 1.0f));
        row.addView(this.tabTrip, eg.train.Ui.lpm(0, -2, 1.0f));
        this.tabSearch.setOnClickListener(new android.view.View.OnClickListener() { // from class: eg.train.MainActivity.5
            @Override // android.view.View.OnClickListener
            public void onClick(android.view.View view) {
                eg.train.MainActivity.this.showTab("search");
            }
        });
        this.tabTrip.setOnClickListener(new android.view.View.OnClickListener() { // from class: eg.train.MainActivity.6
            @Override // android.view.View.OnClickListener
            public void onClick(android.view.View view) {
                eg.train.MainActivity.this.showTab("trip");
            }
        });
        return row;
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public void askLocation() {
        int i2 = android.os.Build.VERSION.SDK_INT;
        if (i2 >= 33) {
            requestPermissions(new java.lang.String[]{"android.permission.ACCESS_FINE_LOCATION", "android.permission.ACCESS_COARSE_LOCATION", "android.permission.POST_NOTIFICATIONS"}, 88);
        } else if (i2 >= 23) {
            requestPermissions(new java.lang.String[]{"android.permission.ACCESS_FINE_LOCATION", "android.permission.ACCESS_COARSE_LOCATION"}, 88);
        } else {
            this.trip.onPermission(true);
        }
    }

    @Override // android.app.Activity, android.view.ContextThemeWrapper, android.content.ContextWrapper
    protected void attachBaseContext(android.content.Context context) {
        android.content.res.Configuration configuration = new android.content.res.Configuration(context.getResources().getConfiguration());
        java.util.Locale locale = new java.util.Locale("ar");
        configuration.setLocale(locale);
        configuration.setLayoutDirection(locale);
        configuration.fontScale = 1.0f;
        super.attachBaseContext(context.createConfigurationContext(configuration));
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public boolean batteryFree() {
        boolean isIgnoringBatteryOptimizations;
        try {
            if (android.os.Build.VERSION.SDK_INT < 23) {
                return true;
            }
            android.os.PowerManager powerManager = (android.os.PowerManager) getSystemService("power");
            if (powerManager != null) {
                isIgnoringBatteryOptimizations = powerManager.isIgnoringBatteryOptimizations(getPackageName());
                if (isIgnoringBatteryOptimizations) {
                    return true;
                }
            }
            return false;
        } catch (java.lang.Throwable unused) {
            return true;
        }
    }

    void checkUpdate(boolean z2) {
        if (!z2) {
            eg.train.Updater.check(this, new eg.train.Updater.Version() { // from class: eg.train.MainActivity.10
                @Override // eg.train.Updater.Version
                public void on(int i2, java.lang.String str, java.lang.String str2, java.lang.String str3) {
                    if (i2 < 0 || i2 <= eg.train.Updater.versionCode(eg.train.MainActivity.this)) {
                        return;
                    }
                    eg.train.MainActivity.this.pendingUrl = str2;
                    eg.train.MainActivity.this.pendingSha = str3;
                    eg.train.MainActivity.this.bannerInstalls = true;
                    eg.train.MainActivity.this.showBanner("في نسخة جديدة من التطبيق: " + str, "تحديث", false, false);
                    eg.train.MainActivity.this.askUpdateNotifications();
                }
            });
            return;
        }
        showBanner("بيتحقق من التحديثات…", null, false, false);
        startSpin();
        final eg.train.MainActivity.Check check = new eg.train.MainActivity.Check();
        final eg.train.MainActivity.Check check2 = new eg.train.MainActivity.Check();
        if (eg.train.Flags.test(this)) {
            check.done = true;
            check.skipped = true;
        } else {
            eg.train.Updater.check(this, new eg.train.Updater.Version() { // from class: eg.train.MainActivity.11
                @Override // eg.train.Updater.Version
                public void on(int i2, java.lang.String str, java.lang.String str2, java.lang.String str3) {
                    eg.train.MainActivity.Check check3 = check;
                    check3.done = true;
                    if (i2 < 0) {
                        check3.failed = true;
                    } else if (i2 > eg.train.Updater.versionCode(eg.train.MainActivity.this)) {
                        eg.train.MainActivity.Check check4 = check;
                        check4.newer = true;
                        check4.name = str;
                        check4.url = str2;
                        check4.sha = str3;
                    }
                    eg.train.MainActivity.Check check5 = check2;
                    if (check5.done) {
                        eg.train.MainActivity.this.finishCheck(check, check5);
                    }
                }
            });
        }
        eg.train.FeedSync.sync(this.store, z2, new eg.train.FeedSync.Done() { // from class: eg.train.MainActivity.12
            @Override // eg.train.FeedSync.Done
            public void done(int i2, int i3, int i4) {
                eg.train.MainActivity.Check check3 = check2;
                check3.done = true;
                check3.result = i2;
                check3.lines = i3;
                check3.changes = i4;
                eg.train.MainActivity.Check check4 = check;
                if (check4.done) {
                    eg.train.MainActivity.this.finishCheck(check4, check3);
                }
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public void fixSetting(java.lang.String str) {
        android.content.Intent intent;
        boolean shouldShowRequestPermissionRationale;
        int checkSelfPermission;
        try {
            if ("loc".equals(str)) {
                if (android.os.Build.VERSION.SDK_INT >= 23) {
                    requestPermissions(new java.lang.String[]{"android.permission.ACCESS_FINE_LOCATION", "android.permission.ACCESS_COARSE_LOCATION"}, 88);
                    return;
                }
                return;
            }
            if ("notif".equals(str)) {
                if (android.os.Build.VERSION.SDK_INT >= 33) {
                    shouldShowRequestPermissionRationale = shouldShowRequestPermissionRationale("android.permission.POST_NOTIFICATIONS");
                    if (!shouldShowRequestPermissionRationale) {
                        checkSelfPermission = checkSelfPermission("android.permission.POST_NOTIFICATIONS");
                        if (checkSelfPermission != 0 && getSharedPreferences("egt_trip", 0).getBoolean("asked_notif", false)) {
                            intent = new android.content.Intent("android.settings.APP_NOTIFICATION_SETTINGS");
                            intent.putExtra("android.provider.extra.APP_PACKAGE", getPackageName());
                        }
                    }
                }
                getSharedPreferences("egt_trip", 0).edit().putBoolean("asked_notif", true).apply();
                requestPermissions(new java.lang.String[]{"android.permission.POST_NOTIFICATIONS"}, 89);
                return;
            }
            if ("gps".equals(str)) {
                intent = new android.content.Intent("android.settings.LOCATION_SOURCE_SETTINGS");
            } else {
                if (!"batt".equals(str)) {
                    return;
                }
                try {
                    startActivity(new android.content.Intent("android.settings.IGNORE_BATTERY_OPTIMIZATION_SETTINGS"));
                    return;
                } catch (java.lang.Throwable unused) {
                    intent = new android.content.Intent("android.settings.APPLICATION_DETAILS_SETTINGS");
                    intent.setData(android.net.Uri.parse("package:" + getPackageName()));
                }
            }
            startActivity(intent);
        } catch (java.lang.Throwable unused2) {
        }
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public boolean gpsOn() {
        try {
            android.location.LocationManager locationManager = (android.location.LocationManager) getSystemService("location");
            if (locationManager != null) {
                return locationManager.isProviderEnabled("gps");
            }
            return false;
        } catch (java.lang.Throwable unused) {
            return false;
        }
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public boolean hasLocationPerm() {
        int checkSelfPermission;
        if (android.os.Build.VERSION.SDK_INT < 23) {
            return true;
        }
        try {
            checkSelfPermission = checkSelfPermission("android.permission.ACCESS_FINE_LOCATION");
            return checkSelfPermission == 0;
        } catch (java.lang.Throwable unused) {
            return false;
        }
    }

    void hideBannerSoon(int i2) {
        java.lang.Runnable runnable = this.bannerHide;
        if (runnable != null) {
            this.ui.removeCallbacks(runnable);
        }
        java.lang.Runnable runnable2 = new java.lang.Runnable() { // from class: eg.train.MainActivity.8
            @Override // java.lang.Runnable
            public void run() {
                eg.train.MainActivity.this.banner.setVisibility(8);
            }
        };
        this.bannerHide = runnable2;
        this.ui.postDelayed(runnable2, i2);
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public boolean notificationsOn() {
        int checkSelfPermission;
        if (android.os.Build.VERSION.SDK_INT < 33) {
            return true;
        }
        try {
            checkSelfPermission = checkSelfPermission("android.permission.POST_NOTIFICATIONS");
            return checkSelfPermission == 0;
        } catch (java.lang.Throwable unused) {
            return true;
        }
    }

    @Override // android.app.Activity
    public void onBackPressed() {
        if (this.search.closeSheets()) {
            return;
        }
        if ("search".equals(this.tab)) {
            super.onBackPressed();
        } else {
            showTab("search");
        }
    }

    @Override // android.app.Activity
    protected void onCreate(android.os.Bundle bundle) {
        super.onCreate(bundle);
        boot();
    }

    @Override // android.app.Activity
    protected void onDestroy() {
        super.onDestroy();
    }

    @Override // android.app.Activity
    protected void onNewIntent(android.content.Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        openFromWidget(intent);
    }

    @Override // android.app.Activity
    protected void onPause() {
        this.checkedThisOpen = false;
        eg.train.SearchScreen searchScreen = this.search;
        if (searchScreen != null) {
            searchScreen.stopTicking();
        }
        eg.train.TripScreen tripScreen = this.trip;
        if (tripScreen != null) {
            tripScreen.pause();
        }
        sessionPause();
        super.onPause();
    }

    @Override // android.app.Activity
    public void onRequestPermissionsResult(int i2, java.lang.String[] strArr, int[] iArr) {
        super.onRequestPermissionsResult(i2, strArr, iArr);
        if (i2 != 88) {
            if (i2 == 89 || i2 == 77) {
                this.trip.refresh();
                return;
            }
            return;
        }
        boolean z2 = false;
        for (int i3 = 0; i3 < strArr.length; i3++) {
            if ("android.permission.ACCESS_FINE_LOCATION".equals(strArr[i3]) && iArr[i3] == 0) {
                z2 = true;
            }
        }
        this.trip.onPermission(z2);
    }

    @Override // android.app.Activity
    protected void onResume() {
        super.onResume();
        if (this.pendingInstall) {
            boolean z2 = true;
            if (android.os.Build.VERSION.SDK_INT >= 26) {
                try {
                    z2 = getPackageManager().canRequestPackageInstalls();
                } catch (java.lang.Throwable unused) {
                }
            }
            if (z2) {
                installUpdate();
            }
        }
        refreshNotifBar();
        sessionResume();
        checkTimetableOnOpen();
        if (this.search != null && "search".equals(this.tab)) {
            this.search.autoRefresh();
            this.search.startTicking();
        }
        if (this.trip == null || !"trip".equals(this.tab)) {
            return;
        }
        this.trip.refresh();
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public void oneFix(final eg.train.MainActivity.Fix fix) {
        boolean z2;
        final android.location.LocationManager locationManager = (android.location.LocationManager) getSystemService("location");
        if (locationManager == null) {
            fix.on(null, null, 0.0f);
            return;
        }
        boolean z3 = true;
        final boolean[] zArr = new boolean[1];
        final android.location.LocationListener locationListener = new android.location.LocationListener() { // from class: eg.train.MainActivity.15
            @Override // android.location.LocationListener
            public void onLocationChanged(android.location.Location location) {
                boolean[] zArr2 = zArr;
                if (zArr2[0]) {
                    return;
                }
                zArr2[0] = true;
                try {
                    locationManager.removeUpdates(this);
                } catch (java.lang.Throwable unused) {
                }
                fix.on(java.lang.Double.valueOf(location.getLatitude()), java.lang.Double.valueOf(location.getLongitude()), location.hasAccuracy() ? location.getAccuracy() : 0.0f);
            }

            @Override // android.location.LocationListener
            public void onProviderDisabled(java.lang.String str) {
            }

            @Override // android.location.LocationListener
            public void onProviderEnabled(java.lang.String str) {
            }

            @Override // android.location.LocationListener
            public void onStatusChanged(java.lang.String str, int i2, android.os.Bundle bundle) {
            }
        };
        try {
            if (locationManager.isProviderEnabled("gps")) {
                locationManager.requestLocationUpdates("gps", 0L, 0.0f, locationListener, android.os.Looper.getMainLooper());
                z2 = true;
            } else {
                z2 = false;
            }
            try {
                if (locationManager.isProviderEnabled("network")) {
                    locationManager.requestLocationUpdates("network", 0L, 0.0f, locationListener, android.os.Looper.getMainLooper());
                } else {
                    z3 = z2;
                }
                z2 = z3;
            } catch (java.lang.Throwable unused) {
            }
            if (z2) {
                this.ui.postDelayed(new java.lang.Runnable() { // from class: eg.train.MainActivity.16
                    @Override // java.lang.Runnable
                    public void run() {
                        boolean[] zArr2 = zArr;
                        if (zArr2[0]) {
                            return;
                        }
                        zArr2[0] = true;
                        try {
                            locationManager.removeUpdates(locationListener);
                        } catch (java.lang.Throwable unused2) {
                        }
                        fix.on(null, null, 0.0f);
                    }
                }, 25000L);
            } else {
                fix.on(null, null, 0.0f);
            }
        } catch (java.lang.SecurityException unused2) {
            fix.on(null, null, 0.0f);
        }
    }

    void openLink(java.lang.String str) {
        try {
            android.net.Uri parse = android.net.Uri.parse(str);
            java.lang.String lowerCase = java.lang.String.valueOf(parse.getHost()).toLowerCase();
            if ("https".equals(parse.getScheme()) && (lowerCase.equals("facebook.com") || lowerCase.endsWith(".facebook.com") || lowerCase.equals("fb.com") || lowerCase.equals("fb.me") || lowerCase.equals("instagram.com") || lowerCase.endsWith(".instagram.com"))) {
                android.content.Intent intent = new android.content.Intent("android.intent.action.VIEW", parse);
                intent.addFlags(268435456);
                startActivity(intent);
            }
        } catch (java.lang.Exception unused) {
        }
    }

    void showBanner(java.lang.String str, java.lang.String str2, boolean z2, boolean z3) {
        java.lang.Runnable runnable = this.bannerHide;
        if (runnable != null) {
            this.ui.removeCallbacks(runnable);
            this.bannerHide = null;
        }
        if (str == null || str.length() == 0) {
            setBannerProgress(-1);
            this.banner.setVisibility(8);
            return;
        }
        this.bannerText.setText(str);
        this.bannerText.setTextColor(z2 ? eg.train.Ui.BANNER_ERR : z3 ? eg.train.Ui.BANNER_OK : eg.train.Ui.BANNER_WARN);
        this.banner.setBackground(eg.train.Ui.box(z2 ? eg.train.Ui.RED_BG : z3 ? eg.train.Ui.GREEN_BG : eg.train.Ui.GOLD_BG, eg.train.Ui.dp(this, 13.0f), java.lang.Math.max(1, eg.train.Ui.dp(this, 0.6f)), z2 ? eg.train.Ui.RED_LINE : z3 ? eg.train.Ui.GREEN_LINE : eg.train.Ui.GOLD_LINE));
        if (str2 == null || str2.length() <= 0) {
            this.bannerBtn.setVisibility(8);
        } else {
            this.bannerBtn.setText(str2);
            this.bannerBtn.setVisibility(0);
        }
        this.banner.setVisibility(0);
    }

    void showTab(java.lang.String str) {
        this.tab = str;
        this.search.setVisibility("search".equals(str) ? 0 : 8);
        this.store.holdApply = "trip".equals(str);
        this.trip.setVisibility("trip".equals(str) ? 0 : 8);
        paint(this.tabSearch, "search".equals(str));
        paint(this.tabTrip, "trip".equals(str));
        if (!"trip".equals(str)) {
            this.trip.pause();
        }
        if ("search".equals(str)) {
            this.search.refresh();
            this.search.startTicking();
        } else {
            this.search.stopTicking();
        }
        if ("trip".equals(str)) {
            this.trip.refresh();
        }
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public void startTrip(java.lang.String str) {
        android.content.Intent intent = new android.content.Intent(this, (java.lang.Class<?>) eg.train.TripService.class);
        intent.setAction("eg.train.TRIP_START");
        intent.putExtra("trip", str);
        if (android.os.Build.VERSION.SDK_INT >= 26) {
            startForegroundService(intent);
        } else {
            startService(intent);
        }
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public void stopTrip() {
        try {
            android.content.Intent intent = new android.content.Intent(this, (java.lang.Class<?>) eg.train.TripService.class);
            intent.setAction("eg.train.TRIP_STOP");
            startService(intent);
        } catch (java.lang.Throwable unused) {
        }
    }
}
