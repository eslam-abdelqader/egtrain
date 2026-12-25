package eg.train;

import android.app.Activity;
import android.app.Dialog;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.widget.PopupWindow;
import android.app.job.JobInfo;
import android.app.job.JobScheduler;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.drawable.ColorDrawable;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.provider.Settings;
import android.text.SpannableString;
import android.text.style.ForegroundColorSpan;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.Locale;

import static android.view.View.GONE;
import static android.view.View.VISIBLE;

/**
 * The app shell: header, the two tabs, the update banner, and everything that has to happen
 * once per launch (theme, fonts, timetable load, feed sync, update check, push registration).
 *
 * The layout is built in code rather than XML because every screen shares the same handful of
 * themed primitives from {@link Theme}; there is no per-screen styling to keep in sync.
 */
public class MainActivity extends Activity {

    static final float NAME_TEXT_SP = 19.5f;
    static final float NAME_LETTER_SPACING = 0.01f;

    private static final long SESSION_END_MS = 30000;
    private static final String SITE = "https://egtrain.pages.dev";

    private static final int REQ_LOCATION = 88;
    private static final int REQ_TRIP_NOTIFICATIONS = 89;
    private static final int REQ_NOTIFICATIONS = 77;
    private static final int REQ_ASK_NOTIFICATIONS = 78;
    private static final int JOB_UPDATE = 7001;
    private static final int NOTIF_UPDATE_READY = 7002;

    private static Runnable sessionEnd;
    private static long sessionStart;
    private static Handler sessionTimer;

    private final Handler ui = new Handler(Looper.getMainLooper());

    Store store;
    SearchTab search;
    TripTab trip;

    private LinearLayout banner;
    private TextView bannerText;
    private TextView bannerButton;
    private ProgressBar bannerBar;
    private Runnable bannerHide;
    private LinearLayout notifBar;
    private LinearLayout content;
    private TextView tabSearch;
    private TextView tabTrip;

    private boolean booted;
    private boolean checkedThisOpen;
    private boolean lightMode;
    private static final int ACT_NONE = 0;
    private static final int ACT_DOWNLOAD = 1;
    private static final int ACT_FEED = 2;

    private boolean downloading;
    private int bannerAction;
    private String pendingUrl;
    private String pendingSha;
    private String tab = "search";

    /** Result of one "check for updates" pass, for the banner text. */
    private static final class Check {
        boolean done;
        boolean skipped;
        boolean failed;
        boolean newer;
        boolean ahead;
        boolean unknown;
        boolean shaOk = true;
        String name = "";
        String url = "";
        String sha = "";
        int result = -1;
        int lines;
        int changes;
    }

    /** One location fix for the trip tab. */
    interface Fix {
        void on(Double lat, Double lon, float accuracy);
    }

    // ------------------------------------------------------------------ lifecycle

    @Override
    protected void attachBaseContext(Context base) {
        // Arabic and RTL whatever the phone's language is, and a fixed font scale so the
        // spacing the owner approved does not change with the system font size.
        Configuration config = new Configuration(base.getResources().getConfiguration());
        Locale arabic = new Locale("ar");
        config.setLocale(arabic);
        config.setLayoutDirection(arabic);
        config.fontScale = 1.0f;
        super.attachBaseContext(base.createConfigurationContext(config));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        boot();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        openFromWidget(intent);
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshNotifBar();
        sessionResume();
        checkTimetableOnOpen();
        if (search != null && "search".equals(tab)) {
            search.autoRefresh();
            search.startTicking();
        }
        if (trip != null && "trip".equals(tab)) trip.refresh();
    }

    @Override
    protected void onPause() {
        checkedThisOpen = false;
        if (search != null) search.stopTicking();
        if (trip != null) trip.pause();
        sessionPause();
        super.onPause();
    }

    @Override
    public void onBackPressed() {
        if (search != null && search.closeSheets()) return;
        if ("search".equals(tab)) {
            super.onBackPressed();
        } else {
            showTab("search");
        }
    }

    // ------------------------------------------------------------------ boot and layout

    private void boot() {
        if (booted) return;
        booted = true;
        Theme.loadTheme(this);
        lightMode = Theme.light;
        applySystemBars();
        Theme.fonts(this);
        store = new Store(this);
        setContentView(loadingView());
        try {
            Fcm.start(this);
        } catch (Throwable ignored) {
        }
        try {
            Stats.firebase(this);
        } catch (Throwable ignored) {
        }
        if (!BuildFlags.isTestBuild(this)) {
            scheduleUpdateCheck();
            Stats.ping(this);
        }
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    store.load();
                } catch (Throwable ignored) {
                }
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (isFinishing()) return;
                        build();
                        if (BuildFlags.isTestBuild(MainActivity.this)) return;
                        try {
                            checkUpdate(false);
                        } catch (Throwable ignored) {
                        }
                    }
                });
            }
        }).start();
    }

    private View loadingView() {
        LinearLayout column = Theme.column(this);
        column.setBackgroundColor(Theme.color(Theme.BG));
        column.setGravity(android.view.Gravity.CENTER);
        TextView text = Theme.tv(this, "بيجهّز البيانات…", 14f, Theme.MUTED, 500);
        text.setGravity(android.view.Gravity.CENTER);
        column.addView(text);
        return column;
    }

    private void applySystemBars() {
        try {
            getWindow().setStatusBarColor(Theme.color(Theme.BG));
            getWindow().setNavigationBarColor(Theme.color(Theme.BG));
            getWindow().setBackgroundDrawable(new ColorDrawable(Theme.color(Theme.BG)));
            int flags = getWindow().getDecorView().getSystemUiVisibility();
            flags = lightMode ? (flags | View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR)
                    : (flags & ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
            if (Build.VERSION.SDK_INT >= 26) {
                flags = lightMode ? (flags | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR)
                        : (flags & ~View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
            }
            getWindow().getDecorView().setSystemUiVisibility(flags);
        } catch (Throwable ignored) {
        }
    }

    private void build() {
        LinearLayout root = Theme.column(this);
        root.setBackgroundColor(Theme.color(Theme.BG));
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.addView(header());
        root.addView(tabs());

        LinearLayout messages = Theme.column(this);

        banner = Theme.column(this);
        banner.setBackground(Theme.box(Theme.color(Theme.GOLD_BG), Theme.dp(this, 13f),
                Math.max(1, Theme.dp(this, 0.6f)), Theme.color(Theme.GOLD_LINE)));
        Theme.pad(banner, this, 13f, 11f, 13f, 11f);
        LinearLayout bannerRow = Theme.row(this);
        bannerText = Theme.tv(this, "", 13f, Theme.BANNER_WARN, 500);
        bannerText.setLineSpacing(Theme.dp(this, 2f), 1f);
        bannerRow.addView(bannerText, Theme.lpm(0, -2, 1f));
        bannerButton = Theme.tv(this, "", 13f, Theme.ON_FILL, 700);
        bannerButton.setBackground(Theme.fill(Theme.color(Theme.FILL), Theme.dp(this, 10f)));
        Theme.pad(bannerButton, this, 12f, 7f, 12f, 7f);
        bannerButton.setVisibility(GONE);
        bannerButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                onBannerAction();
            }
        });
        bannerRow.addView(bannerButton);
        banner.addView(bannerRow);
        bannerBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        bannerBar.setMax(100);
        bannerBar.setVisibility(GONE);
        try {
            bannerBar.setProgressTintList(android.content.res.ColorStateList.valueOf(Theme.color(Theme.GOLD)));
        } catch (Throwable ignored) {
        }
        LinearLayout.LayoutParams barParams = new LinearLayout.LayoutParams(-1, Theme.dp(this, 4f));
        barParams.topMargin = Theme.dp(this, 9f);
        banner.addView(bannerBar, barParams);
        banner.setVisibility(GONE);
        messages.addView(banner);
        Theme.margin(banner, this, 16f, 0f, 16f, 10f);

        notifBar = Theme.column(this);
        notifBar.setBackground(Theme.box(Theme.color(Theme.GOLD_BG), Theme.dp(this, 13f),
                Math.max(1, Theme.dp(this, 0.6f)), Theme.color(Theme.GOLD_LINE)));
        Theme.pad(notifBar, this, 13f, 11f, 13f, 11f);
        LinearLayout notifRow = Theme.row(this);
        notifRow.addView(Theme.tv(this, "فعّل الإشعارات عشان يوصلك أي جديد.", 13f, Theme.BANNER_WARN, 500),
                Theme.lpm(0, -2, 1f));
        TextView enable = Theme.tv(this, "فعّل", 13f, Theme.ON_FILL, 700);
        enable.setBackground(Theme.fill(Theme.color(Theme.FILL), Theme.dp(this, 10f)));
        Theme.pad(enable, this, 12f, 7f, 12f, 7f);
        enable.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                askNotifications();
            }
        });
        notifRow.addView(enable);
        notifBar.addView(notifRow);
        messages.addView(notifBar);
        Theme.margin(notifBar, this, 16f, 0f, 16f, 12f);
        root.addView(messages);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(false);
        scroll.setVerticalScrollBarEnabled(false);
        content = Theme.column(this);
        Theme.pad(content, this, 16f, 0f, 16f, 0f);
        search = new SearchTab(this, store);
        trip = new TripTab(this, store);
        content.addView(search);
        content.addView(trip);
        trip.setVisibility(GONE);
        content.addView(footer());
        scroll.addView(content);
        root.addView(scroll, Theme.lpm(-1, 0, 1f));

        setContentView(root);
        showTab("search");
        refreshNotifBar();
        openFromWidget(getIntent());
    }

    private View header() {
        LinearLayout row = Theme.row(this);
        Theme.pad(row, this, 16f, 14f, 16f, 6f);
        ImageView mark = new ImageView(this);
        mark.setImageResource(R.mipmap.ic_launcher);
        mark.setBackground(Theme.box(Theme.color(Theme.MARK_BG), Theme.dp(this, 13f),
                Math.max(1, Theme.dp(this, 0.6f)), Theme.color(Theme.LINE)));
        int size = Theme.dp(this, 46f);
        row.addView(mark, Theme.lp(size, size));

        LinearLayout titles = Theme.column(this);
        LinearLayout nameRow = Theme.row(this);
        nameRow.addView(nameView());
        if (getPackageName() != null && getPackageName().endsWith(".test")) {
            TextView badge = Theme.tv(this, "نسخة تجريبية", 10.5f, Theme.GOLD, 700);
            badge.setSingleLine(true);
            badge.setBackground(Theme.box(Theme.color(Theme.PANEL2), Theme.dp(this, 8f),
                    Math.max(1, Theme.dp(this, 0.6f)), Theme.color(Theme.GOLD_LINE)));
            Theme.pad(badge, this, 8f, 4f, 8f, 4f);
            LinearLayout.LayoutParams lp = Theme.lp(-2, -2);
            lp.setMarginStart(Theme.dp(this, 8f));
            nameRow.addView(badge, lp);
        }
        titles.addView(nameRow);
        titles.addView(Theme.tv(this, "مواعيد قطارات سكك حديد مصر", 12.5f, Theme.MUTED, 400));
        row.addView(titles, Theme.lpm(0, -2, 1f));
        Theme.margin(titles, this, 10f, 0f, 14f, 0f);

        TextView menu = Theme.tv(this, "⋮", 18f, Theme.MUTED, 600);
        menu.setGravity(android.view.Gravity.CENTER);
        menu.setBackground(Theme.box(Theme.color(Theme.PANEL), Theme.dp(this, 17f),
                Math.max(1, Theme.dp(this, 0.6f)), Theme.color(Theme.LINE)));
        int button = Theme.dp(this, 34f);
        menu.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                openMenu(view);
            }
        });
        row.addView(menu, Theme.lp(button, button));
        return row;
    }

    /** "EG." in gold, "Train" in the text colour, in the bundled name font. */
    private TextView nameView() {
        SpannableString name = new SpannableString("EG.Train");
        name.setSpan(new ForegroundColorSpan(Theme.color(Theme.GOLD)), 0, 3, 33);
        name.setSpan(new ForegroundColorSpan(Theme.color(Theme.TEXT)), 3, name.length(), 33);
        TextView view = Theme.tv(this, name, NAME_TEXT_SP, Theme.TEXT, 400);
        view.setTypeface(Theme.nameFace(), 0);
        view.setLetterSpacing(NAME_LETTER_SPACING);
        return view;
    }

    private View tabs() {
        LinearLayout row = Theme.row(this);
        row.setBackground(Theme.box(Theme.color(Theme.PANEL), Theme.dp(this, 14f),
                Math.max(1, Theme.dp(this, 0.6f)), Theme.color(Theme.LINE)));
        Theme.pad(row, this, 5f, 5f, 5f, 5f);
        Theme.margin(row, this, 16f, 12f, 16f, 16f);
        tabSearch = tabButton("استعلام");
        tabTrip = tabButton("رحلتي");
        row.addView(tabSearch, Theme.lpm(0, -2, 1f));
        row.addView(tabTrip, Theme.lpm(0, -2, 1f));
        tabSearch.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                showTab("search");
            }
        });
        tabTrip.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                showTab("trip");
            }
        });
        return row;
    }

    private TextView tabButton(String label) {
        TextView view = Theme.tv(this, label, 14.5f, Theme.MUTED, 600);
        view.setGravity(android.view.Gravity.CENTER);
        Theme.pad(view, this, 6f, 11f, 6f, 11f);
        return view;
    }

    private View footer() {
        LinearLayout column = Theme.column(this);
        column.setGravity(android.view.Gravity.CENTER);
        Theme.pad(column, this, 0f, 24f, 0f, 22f);
        TextView made = Theme.tv(this, "Made by Eslam abdelqader", 12.5f, Theme.MUTED, 400);
        made.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        made.setTextDirection(View.TEXT_DIRECTION_LTR);
        made.setGravity(android.view.Gravity.CENTER);
        column.addView(made);
        LinearLayout row = Theme.row(this);
        row.setGravity(android.view.Gravity.CENTER);
        row.addView(socialButton("f", "https://www.facebook.com/share/1CkkncxDPm/"));
        row.addView(socialButton("◎", "https://www.instagram.com/eapfm"));
        LinearLayout.LayoutParams lp = Theme.lp(-1, -2);
        lp.setMargins(0, Theme.dp(this, 10f), 0, 0);
        column.addView(row, lp);
        return column;
    }

    private TextView socialButton(String glyph, final String url) {
        TextView view = Theme.tv(this, glyph, 17f, Theme.MUTED, 600);
        view.setGravity(android.view.Gravity.CENTER);
        view.setBackground(Theme.box(0, Theme.dp(this, 21f), Math.max(1, Theme.dp(this, 0.6f)),
                Theme.color(Theme.HEAD_LINE)));
        int size = Theme.dp(this, 42f);
        LinearLayout.LayoutParams lp = Theme.lp(size, size);
        lp.setMargins(Theme.dp(this, 7f), 0, Theme.dp(this, 7f), 0);
        view.setLayoutParams(lp);
        view.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openLink(url);
            }
        });
        return view;
    }

    // ------------------------------------------------------------------ tabs

    void showTab(String which) {
        tab = which;
        boolean searchTab = "search".equals(which);
        search.setVisibility(searchTab ? VISIBLE : GONE);
        // On the trip tab the timetable must not be swapped under the running screen.
        store.holdApply = !searchTab;
        trip.setVisibility(searchTab ? GONE : VISIBLE);
        paintTab(tabSearch, searchTab);
        paintTab(tabTrip, !searchTab);
        if (searchTab) {
            search.refresh();
            search.startTicking();
        } else {
            search.stopTicking();
        }
        if (!searchTab) trip.refresh();
    }

    private void paintTab(TextView view, boolean selected) {
        view.setTextColor(Theme.color(selected ? Theme.TEXT : Theme.MUTED));
        view.setBackground(selected
                ? Theme.box(Theme.color(Theme.TAB_ON), Theme.dp(this, 10f), 0, 0)
                : null);
    }

    private void openFromWidget(Intent intent) {
        if (intent == null || !intent.getBooleanExtra("search", false)) return;
        String from = intent.getStringExtra("from");
        String to = intent.getStringExtra("to");
        if (from != null && to != null && from.length() > 0 && to.length() > 0) {
            store.searchStations(from, to);
        }
        showTab("search");
    }

    // ------------------------------------------------------------------ menu

    private void openMenu(View anchor) {
        final PopupWindow popup = new PopupWindow();
        LinearLayout column = Theme.column(this);
        column.setBackground(Theme.box(Theme.color(Theme.PANEL), Theme.dp(this, 13f),
                Math.max(1, Theme.dp(this, 0.6f)), Theme.color(Theme.LINE)));
        Theme.pad(column, this, 6f, 6f, 6f, 6f);
        column.addView(menuRow(popup, "⟳", "التحديث", 1));
        column.addView(menuRow(popup, lightMode ? "☾" : "☀", "تبديل الألوان", 2));
        column.addView(menuRow(popup, "↗", "لينك الموقع", 3));
        popup.setContentView(column);
        popup.setBackgroundDrawable(new ColorDrawable(0));
        popup.setOutsideTouchable(true);
        popup.setFocusable(true);
        popup.setWidth(Theme.dp(this, 196f));
        popup.setHeight(-2);
        popup.showAsDropDown(anchor, 0, Theme.dp(this, 6f));
    }

    private View menuRow(final PopupWindow popup, String glyph, String label, final int action) {
        LinearLayout row = Theme.row(this);
        Theme.pad(row, this, 12f, 0f, 12f, 0f);
        TextView icon = Theme.tv(this, glyph, 15f, Theme.MUTED, 500);
        icon.setGravity(android.view.Gravity.CENTER);
        row.addView(icon, Theme.lp(Theme.dp(this, 26f), Theme.dp(this, 44f)));
        row.addView(Theme.tv(this, label, 13.5f, Theme.TEXT, 500), Theme.lpm(0, -2, 1f));
        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                popup.dismiss();
                if (action == 1) {
                    checkUpdate(true);
                } else if (action == 2) {
                    switchTheme(!lightMode);
                } else {
                    openSite();
                }
            }
        });
        return row;
    }

    private void switchTheme(boolean useLight) {
        getSharedPreferences("egt_ui", 0).edit().putBoolean("light", useLight).apply();
        lightMode = useLight;
        Theme.setTheme(useLight);
        recreate();
    }

    private void openSite() {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(SITE)));
        } catch (Throwable ignored) {
        }
    }

    /** Only opens links we own, so a bad value can never launch something else. */
    void openLink(String url) {
        try {
            Uri uri = Uri.parse(url);
            String host = String.valueOf(uri.getHost()).toLowerCase();
            boolean allowed = "https".equals(uri.getScheme())
                    && (host.equals("facebook.com") || host.endsWith(".facebook.com")
                    || host.equals("fb.com") || host.equals("fb.me")
                    || host.equals("instagram.com") || host.endsWith(".instagram.com"));
            if (!allowed) return;
            Intent intent = new Intent(Intent.ACTION_VIEW, uri);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
        } catch (Exception ignored) {
        }
    }

    // ------------------------------------------------------------------ banner

    void showBanner(String text, String button, boolean error, boolean success) {
        if (bannerHide != null) {
            ui.removeCallbacks(bannerHide);
            bannerHide = null;
        }
        if (text == null || text.length() == 0) {
            setBannerProgress(-1);
            banner.setVisibility(GONE);
            return;
        }
        bannerText.setText(text);
        bannerText.setTextColor(Theme.color(error ? Theme.BANNER_ERR : success ? Theme.BANNER_OK : Theme.BANNER_WARN));
        banner.setBackground(Theme.box(
                Theme.color(error ? Theme.RED_BG : success ? Theme.GREEN_BG : Theme.GOLD_BG),
                Theme.dp(this, 13f), Math.max(1, Theme.dp(this, 0.6f)),
                Theme.color(error ? Theme.RED_LINE : success ? Theme.GREEN_LINE : Theme.GOLD_LINE)));
        if (button == null || button.length() == 0) {
            bannerButton.setVisibility(GONE);
        } else {
            bannerButton.setText(button);
            bannerButton.setVisibility(VISIBLE);
        }
        banner.setVisibility(VISIBLE);
    }

    void hideBannerSoon(int delayMs) {
        if (bannerHide != null) ui.removeCallbacks(bannerHide);
        bannerHide = new Runnable() {
            @Override
            public void run() {
                banner.setVisibility(GONE);
            }
        };
        ui.postDelayed(bannerHide, delayMs);
    }

    private void setBannerProgress(int percent) {
        if (bannerBar == null) return;
        if (percent < 0) {
            bannerBar.setVisibility(GONE);
        } else {
            bannerBar.setProgress(percent);
            bannerBar.setVisibility(VISIBLE);
        }
    }

    private void onBannerAction() {
        if (bannerAction == ACT_DOWNLOAD) {
            startDownload();
        } else if (bannerAction == ACT_FEED) {
            store.dropDownloaded();
            FeedSync.sync(store, true, new FeedSync.Done() {
                @Override
                public void done(int result, int lines, int changes) {
                    checkUpdate(true);
                }
            });
        } else {
            hideBannerSoon(0);
        }
    }

    private void refreshNotifBar() {
        if (notifBar == null) return;
        notifBar.setVisibility(notificationsAllowed() ? GONE : VISIBLE);
    }

    // ------------------------------------------------------------------ updates

    void checkUpdate(final boolean force) {
        if (!force) {
            UpdateCheck.check(this, new UpdateCheck.Listener() {
                @Override
                public void on(int versionCode, String versionName, String url, String sha) {
                    if (versionCode < 0 || versionCode <= UpdateCheck.installedVersionCode(MainActivity.this)) return;
                    pendingUrl = url;
                    pendingSha = sha;
                    bannerAction = ACT_DOWNLOAD;
                    showBanner("فيه تحديث للتطبيق: " + versionName, "تحديث", false, false);
                    askUpdateNotifications();
                }
            });
            return;
        }
        // One pass, two real checks: the app's version file and the timetable's manifest.
        showBanner("بيتحقق من التحديثات…", null, false, false);
        final Check appCheck = new Check();
        final Check feedCheck = new Check();

        UpdateCheck.check(this, new UpdateCheck.Listener() {
            @Override
            public void on(final int versionCode, final String versionName, final String url,
                           final String sha) {
                final int installed = UpdateCheck.installedVersionCode(MainActivity.this);
                if (versionCode < 0) {
                    appCheck.failed = true;
                    appCheck.done = true;
                    maybeFinish(appCheck, feedCheck);
                    return;
                }
                int side = States.compare(versionCode, installed);
                if (side == States.NEWER) {
                    appCheck.newer = true;
                    appCheck.name = versionName;
                    appCheck.url = url;
                    appCheck.sha = sha;
                    appCheck.done = true;
                    maybeFinish(appCheck, feedCheck);
                    return;
                }
                if (side == States.AHEAD) {
                    // The phone is ahead of the published file; that is a known state.
                    appCheck.ahead = true;
                    appCheck.name = versionName;
                    appCheck.done = true;
                    maybeFinish(appCheck, feedCheck);
                    return;
                }
                // Same version: the installed APK has to carry the fingerprint the file names.
                new Thread(new Runnable() {
                    @Override
                    public void run() {
                        final String local = Verify.installedApkSha(MainActivity.this);
                        ui.post(new Runnable() {
                            @Override
                            public void run() {
                                if (local.length() == 0 || sha.length() == 0) {
                                    appCheck.unknown = true;
                                } else {
                                    appCheck.shaOk = sha.equalsIgnoreCase(local);
                                }
                                appCheck.done = true;
                                maybeFinish(appCheck, feedCheck);
                            }
                        });
                    }
                }).start();
            }
        });

        FeedSync.verify(store, new FeedSync.Verify() {
            @Override
            public void done(int state, int serverRev, int localRev) {
                feedCheck.result = state;
                feedCheck.done = true;
                maybeFinish(appCheck, feedCheck);
            }
        });
    }

    private void maybeFinish(Check app, Check feed) {
        if (!app.done || !feed.done) return;
        finishCheck(app, feed);
    }

    private void finishCheck(Check app, Check feed) {
        String version = myVersion();

        String first;
        if (app.newer) {
            first = "فيه تحديث للتطبيق: " + app.name + " · نسختك " + version;
        } else if (app.failed) {
            first = "مفيش اتصال — مش قادر أتأكد من نسخة التطبيق";
        } else if (app.ahead) {
            first = "نسختك أحدث من المنشورة (" + version + ")";
        } else if (app.unknown) {
            first = "مش قادر أتأكد من نسخة التطبيق";
        } else if (!app.shaOk) {
            first = "نسخة التطبيق على الجهاز مش مطابقة للبصمة";
        } else {
            first = "\u2713 التطبيق محدّث لآخر نسخة (" + version + ")";
        }

        String second;
        if (feed.result == FeedSync.V_NEWER) {
            second = "فيه تحديث للخطوط";
        } else if (feed.result == FeedSync.V_OK) {
            second = "\u2713 الخطوط على آخر نسخة";
        } else if (feed.result == FeedSync.V_AHEAD) {
            second = "الخطوط على الجهاز أحدث من المنشورة";
        } else if (feed.result == FeedSync.V_CORRUPT) {
            second = "الداتا على الجهاز ناقصة";
        } else if (feed.result == FeedSync.V_UNKNOWN) {
            second = "مش قادر أتأكد من الخطوط";
        } else {
            second = "مفيش اتصال — مش قادر أتأكد من الخطوط";
        }

        if (app.failed && feed.result == FeedSync.V_OFFLINE) {
            bannerAction = ACT_NONE;
            showBanner("مفيش اتصال", null, true, false);
            hideBannerSoon(3000);
            if (search != null) search.refresh();
            return;
        }

        if (app.newer) {
            pendingUrl = app.url;
            pendingSha = app.sha;
            bannerAction = ACT_DOWNLOAD;
        } else if (feed.result == FeedSync.V_CORRUPT) {
            bannerAction = ACT_FEED;
        } else {
            bannerAction = ACT_NONE;
        }

        String button = app.newer ? "تحديث"
                : feed.result == FeedSync.V_CORRUPT ? "تنزيل الداتا" : null;
        boolean allGood = !app.failed && !app.newer && !app.ahead && !app.unknown && app.shaOk
                && feed.result == FeedSync.V_OK;
        showBanner(first + "\n" + second, button, false, allGood);
        hideBannerSoon(4000);
        if (search != null) search.refresh();
    }

    private void startDownload() {
        bannerAction = ACT_NONE;
        if (downloading || pendingUrl == null || pendingUrl.length() == 0) return;
        downloading = true;
        showBanner("بيحمّل التحديث… 0%", null, false, false);
        setBannerProgress(0);
        ApkInstall.download(this, pendingUrl, pendingSha, new ApkInstall.Callback() {
            @Override
            public void progress(int percent, long done, long total) {
                if (percent < 0) {
                    showBanner("بيحمّل التحديث… " + (done / 1048576) + " ميجا", null, false, false);
                    return;
                }
                setBannerProgress(percent);
                showBanner("بيحمّل التحديث… " + percent + "%", null, false, false);
            }

            @Override
            public void done(boolean ok, String reason) {
                downloading = false;
                setBannerProgress(-1);
                if (ok) {
                    showUpdateReady();
                } else {
                    bannerAction = ACT_DOWNLOAD;
                    showBanner(downloadFailed(reason), "جرّب تاني", true, false);
                }
            }
        });
    }

    private String downloadFailed(String reason) {
        if (reason == null) reason = "";
        if (reason.equals("sha") || reason.equals("size")) {
            return "الملف اللي نزل مش مطابق للأصل، فمسحته. جرّب تاني.";
        }
        if (reason.startsWith("http")) return "سيرفر التحميل رد بخطأ. جرّب تاني بعد شوية.";
        return "التحميل فشل. اتأكد من النت وجرّب تاني.";
    }

    /**
     * The update is ready: the notification says so, then the phone's install screen opens on
     * the file the app downloaded into its own cache. If the screen cannot be opened the
     * notification still opens it on a tap, so the banner falls back to that.
     */
    private void showUpdateReady() {
        boolean posted = Notifs.postUpdateReady(this, NOTIF_UPDATE_READY, "EG.Train",
                "التحديث جاهز — دوس تثبّته");
        if (ApkInstall.install(this)) {
            bannerAction = ACT_NONE;
            showBanner("كمّل التركيب من الشاشة اللي فتحت.", null, false, true);
            hideBannerSoon(8000);
        } else {
            bannerAction = ACT_NONE;
            showBanner(posted ? "التحديث جاهز — دوس على الإشعار"
                            : "التحديث نزل بس مش قادر أفتح شاشة التثبيت. جرّب تاني.",
                    null, false, true);
            hideBannerSoon(20000);
        }
    }

    private String myVersion() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (Throwable ignored) {
            return "";
        }
    }

    private void scheduleUpdateCheck() {
        try {
            JobScheduler scheduler = (JobScheduler) getSystemService(JOB_SCHEDULER_SERVICE);
            if (scheduler == null) return;
            if (scheduler.getPendingJob(JOB_UPDATE) != null) return;
            scheduler.schedule(new JobInfo.Builder(JOB_UPDATE, new ComponentName(this, UpdateJob.class))
                    .setPeriodic(3600000L)
                    .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                    .setPersisted(true)
                    .build());
        } catch (Throwable ignored) {
        }
    }

    private void checkTimetableOnOpen() {
        if (checkedThisOpen) return;
        checkedThisOpen = true;
        FeedSync.sync(store, new FeedSync.Done() {
            @Override
            public void done(int result, int lines, int changes) {
                if (result == FeedSync.UPDATED && !"trip".equals(tab) && search != null) search.refresh();
            }
        });
    }

    // ------------------------------------------------------------------ session length

    private void sessionResume() {
        if (BuildFlags.isTestBuild(this)) return;
        if (sessionTimer != null && sessionEnd != null) sessionTimer.removeCallbacks(sessionEnd);
        if (sessionStart == 0) sessionStart = System.currentTimeMillis();
    }

    private void sessionPause() {
        if (BuildFlags.isTestBuild(this) || sessionStart == 0) return;
        if (sessionTimer == null) sessionTimer = new Handler(getMainLooper());
        if (sessionEnd == null) {
            sessionEnd = new Runnable() {
                @Override
                public void run() {
                    long started = sessionStart;
                    sessionStart = 0;
                    if (started > 0) Stats.session(getApplicationContext(), System.currentTimeMillis() - started);
                }
            };
        }
        sessionTimer.removeCallbacks(sessionEnd);
        sessionTimer.postDelayed(sessionEnd, SESSION_END_MS);
    }

    // ------------------------------------------------------------------ permissions and settings

    boolean hasLocationPerm() {
        if (Build.VERSION.SDK_INT < 23) return true;
        try {
            return checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) == 0;
        } catch (Throwable ignored) {
            return false;
        }
    }

    boolean gpsOn() {
        try {
            LocationManager manager = (LocationManager) getSystemService(LOCATION_SERVICE);
            return manager != null && manager.isProviderEnabled(LocationManager.GPS_PROVIDER);
        } catch (Throwable ignored) {
            return false;
        }
    }

    boolean notificationsOn() {
        if (Build.VERSION.SDK_INT < 33) return true;
        try {
            return checkSelfPermission("android.permission.POST_NOTIFICATIONS") == 0;
        } catch (Throwable ignored) {
            return true;
        }
    }

    boolean batteryFree() {
        try {
            if (Build.VERSION.SDK_INT < 23) return true;
            PowerManager power = (PowerManager) getSystemService(POWER_SERVICE);
            return power != null && power.isIgnoringBatteryOptimizations(getPackageName());
        } catch (Throwable ignored) {
            return true;
        }
    }

    private boolean notificationsAllowed() {
        try {
            int sdk = Build.VERSION.SDK_INT;
            if (sdk >= 33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != 0) return false;
            if (sdk >= 24) {
                NotificationManager manager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
                if (manager != null && !manager.areNotificationsEnabled()) return false;
            }
        } catch (Throwable ignored) {
        }
        return true;
    }

    void askLocation() {
        int sdk = Build.VERSION.SDK_INT;
        if (sdk >= 33) {
            requestPermissions(new String[]{"android.permission.ACCESS_FINE_LOCATION",
                    "android.permission.ACCESS_COARSE_LOCATION", "android.permission.POST_NOTIFICATIONS"}, REQ_LOCATION);
        } else if (sdk >= 23) {
            requestPermissions(new String[]{"android.permission.ACCESS_FINE_LOCATION",
                    "android.permission.ACCESS_COARSE_LOCATION"}, REQ_LOCATION);
        } else {
            trip.onPermission(true);
        }
    }

    private void askNotifications() {
        if (Build.VERSION.SDK_INT < 33) {
            openNotifSettings();
            return;
        }
        SharedPreferences prefs = getSharedPreferences("egt_upd", 0);
        boolean asked = prefs.getBoolean("notif_asked", false);
        if (asked && !shouldShowRequestPermissionRationale("android.permission.POST_NOTIFICATIONS")) {
            openNotifSettings();
            return;
        }
        prefs.edit().putBoolean("notif_asked", true).apply();
        try {
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, REQ_ASK_NOTIFICATIONS);
        } catch (Throwable ignored) {
            openNotifSettings();
        }
    }

    private void askUpdateNotifications() {
        try {
            if (Build.VERSION.SDK_INT < 33) return;
            SharedPreferences prefs = getSharedPreferences("egt_upd", 0);
            if (prefs.getBoolean("asked", false)) return;
            if (checkSelfPermission("android.permission.POST_NOTIFICATIONS") == 0) return;
            prefs.edit().putBoolean("asked", true).apply();
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, REQ_NOTIFICATIONS);
        } catch (Throwable ignored) {
        }
    }

    private void openNotifSettings() {
        try {
            Intent intent = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS);
            intent.putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName());
            startActivity(intent);
        } catch (Throwable ignored) {
        }
    }

    /** Opens the right system screen for a checklist item in the trip tab. */
    void fixSetting(String setting) {
        try {
            if ("loc".equals(setting)) {
                if (Build.VERSION.SDK_INT >= 23) {
                    requestPermissions(new String[]{"android.permission.ACCESS_FINE_LOCATION",
                            "android.permission.ACCESS_COARSE_LOCATION"}, REQ_LOCATION);
                }
                return;
            }
            if ("notif".equals(setting)) {
                SharedPreferences prefs = getSharedPreferences("egt_trip", 0);
                if (Build.VERSION.SDK_INT >= 33
                        && !shouldShowRequestPermissionRationale("android.permission.POST_NOTIFICATIONS")
                        && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != 0
                        && prefs.getBoolean("asked_notif", false)) {
                    openNotifSettings();
                    return;
                }
                prefs.edit().putBoolean("asked_notif", true).apply();
                requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, REQ_TRIP_NOTIFICATIONS);
                return;
            }
            Intent intent;
            if ("gps".equals(setting)) {
                intent = new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS);
            } else if ("batt".equals(setting)) {
                try {
                    startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));
                    return;
                } catch (Throwable ignored) {
                    intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
                    intent.setData(Uri.parse("package:" + getPackageName()));
                }
            } else {
                return;
            }
            startActivity(intent);
        } catch (Throwable ignored) {
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(requestCode, permissions, results);
        if (requestCode == REQ_LOCATION) {
            boolean granted = false;
            for (int i = 0; i < permissions.length; i++) {
                if ("android.permission.ACCESS_FINE_LOCATION".equals(permissions[i]) && results[i] == 0) {
                    granted = true;
                }
            }
            trip.onPermission(granted);
        } else if (requestCode == REQ_TRIP_NOTIFICATIONS || requestCode == REQ_NOTIFICATIONS) {
            trip.refresh();
        }
    }

    /** One GPS fix for "حدد موقعي"; gives up after 25 s rather than hanging. */
    void oneFix(final Fix fix) {
        final LocationManager manager = (LocationManager) getSystemService(LOCATION_SERVICE);
        if (manager == null) {
            fix.on(null, null, 0f);
            return;
        }
        final boolean[] finished = new boolean[1];
        final LocationListener listener = new LocationListener() {
            @Override
            public void onLocationChanged(Location location) {
                if (finished[0]) return;
                finished[0] = true;
                try {
                    manager.removeUpdates(this);
                } catch (Throwable ignored) {
                }
                fix.on(Double.valueOf(location.getLatitude()), Double.valueOf(location.getLongitude()),
                        location.hasAccuracy() ? location.getAccuracy() : 0f);
            }

            @Override
            public void onProviderDisabled(String provider) {
            }

            @Override
            public void onProviderEnabled(String provider) {
            }

            @Override
            public void onStatusChanged(String provider, int status, Bundle extras) {
            }
        };
        try {
            boolean listening = false;
            if (manager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                manager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 0L, 0f, listener, Looper.getMainLooper());
                listening = true;
            }
            try {
                if (manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                    manager.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 0L, 0f, listener, Looper.getMainLooper());
                    listening = true;
                }
            } catch (Throwable ignored) {
            }
            if (!listening) {
                fix.on(null, null, 0f);
                return;
            }
            ui.postDelayed(new Runnable() {
                @Override
                public void run() {
                    if (finished[0]) return;
                    finished[0] = true;
                    try {
                        manager.removeUpdates(listener);
                    } catch (Throwable ignored) {
                    }
                    fix.on(null, null, 0f);
                }
            }, 25000L);
        } catch (SecurityException denied) {
            fix.on(null, null, 0f);
        }
    }

    // ------------------------------------------------------------------ trip service

    void startTrip(String tripJson) {
        Intent intent = new Intent(this, TripService.class);
        intent.setAction(TripService.ACTION_START);
        intent.putExtra("trip", tripJson);
        if (Build.VERSION.SDK_INT >= 26) {
            startForegroundService(intent);
        } else {
            startService(intent);
        }
    }

    void stopTrip() {
        try {
            Intent intent = new Intent(this, TripService.class);
            intent.setAction(TripService.ACTION_STOP);
            startService(intent);
        } catch (Throwable ignored) {
        }
    }
}
