package eg.train;

import android.app.Dialog;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.Calendar;
import java.util.List;
import java.util.TimeZone;

/**
 * The "استعلام" tab: pick two stations, see the trains.
 *
 * The results come from the local timetable only — no network, no link to the railway site.
 * Direct trains are listed with clock times; when there is none, the transfer itinerary from
 * {@link Planner#plan} is listed instead, one row per train.
 */
final class SearchTab extends LinearLayout {

    private final MainActivity activity;
    private final Store store;
    private final Handler ui = new Handler(Looper.getMainLooper());

    private TextView fromValue;
    private TextView toValue;
    private LinearLayout results;
    private NextTrainCard nextCard;
    private Dialog sheet;
    private boolean pickingFrom;

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            if (getVisibility() == VISIBLE && nextCard != null) nextCard.render();
            ui.postDelayed(this, 30000L);
        }
    };

    SearchTab(MainActivity activity, Store store) {
        super(activity);
        this.activity = activity;
        this.store = store;
        setOrientation(VERTICAL);
        setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        build();
    }

    // ------------------------------------------------------------------ layout

    private void build() {
        Context context = activity;
        LinearLayout card = Theme.column(context);
        card.setBackground(Theme.box(Theme.color(Theme.PANEL), Theme.dp(context, 16f),
                Math.max(1, Theme.dp(context, 0.6f)), Theme.color(Theme.LINE)));
        Theme.pad(card, context, 0f, 12f, 0f, 12f);
        Theme.margin(card, context, 0f, 0f, 0f, 14f);
        card.addView(pickRow("من", true));
        card.addView(swapRow(context));
        card.addView(pickRow("إلى", false));
        addView(card);

        nextCard = new NextTrainCard(activity, store);
        Theme.margin(nextCard, context, 0f, 0f, 0f, 14f);
        nextCard.setVisibility(GONE);
        addView(nextCard);

        results = Theme.column(context);
        results.setBackground(Theme.box(Theme.color(Theme.PANEL), Theme.dp(context, 16f),
                Math.max(1, Theme.dp(context, 0.6f)), Theme.color(Theme.LINE)));
        results.setVisibility(GONE);
        addView(results);
    }

    private View pickRow(String label, final boolean isFrom) {
        LinearLayout row = Theme.row(activity);
        row.setLayoutParams(Theme.lp(-1, Theme.dp(activity, 56f)));
        Theme.pad(row, activity, 16f, 0f, 16f, 0f);
        row.addView(Theme.tv(activity, label, 12f, Theme.MUTED, 500), Theme.lp(Theme.dp(activity, 32f), -2));
        TextView value = Theme.tv(activity, "اختار المحطة", 15f, Theme.MUTED, 400);
        if (isFrom) {
            fromValue = value;
        } else {
            toValue = value;
        }
        row.addView(value, Theme.lpm(0, -2, 1f));
        row.addView(Theme.tv(activity, "‹", 14f, Theme.MUTED, 400));
        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                openPicker(isFrom);
            }
        });
        return row;
    }

    /** The swap control that sits between the two station rows. */
    private View swapRow(Context context) {
        LinearLayout row = Theme.row(context);
        row.setLayoutParams(Theme.lp(-1, -2));
        Theme.margin(row, context, 0f, -21f, 0f, -21f);
        Theme.pad(row, context, 16f, 0f, 16f, 0f);
        View left = new View(context);
        left.setBackgroundColor(Theme.color(Theme.LINE));
        row.addView(left, Theme.lpm(0, Math.max(1, Theme.dp(context, 0.6f)), 1f));

        LinearLayout centre = Theme.column(context);
        centre.setGravity(android.view.Gravity.CENTER);
        LinearLayout pill = Theme.row(context);
        pill.setGravity(android.view.Gravity.CENTER);
        pill.setBackground(Theme.box(Theme.color(Theme.PANEL), Theme.dp(context, 24f),
                Math.max(2, Theme.dp(context, 2f)), Theme.color(Theme.GOLD)));
        Theme.pad(pill, context, 14f, 7f, 14f, 7f);
        TextView label = Theme.tv(context, "تبديل", 12.5f, Theme.GOLD, 700);
        label.setSingleLine(true);
        pill.addView(label);
        TextView icon = Theme.tv(context, "⇄", 13f, Theme.GOLD, 600);
        icon.setSingleLine(true);
        icon.setLayoutParams(Theme.lp(-2, -2));
        Theme.margin(icon, context, 0f, 0f, 5f, 0f);
        pill.addView(icon);
        centre.addView(pill, Theme.lp(-2, -2));
        centre.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                String from = store.searchFrom();
                String to = store.searchTo();
                if (from.length() == 0 || to.length() == 0) return;
                store.searchStations(to, from);
                refresh();
            }
        });
        row.addView(centre, Theme.lp(-2, Theme.dp(context, 48f)));

        View right = new View(context);
        right.setBackgroundColor(Theme.color(Theme.LINE));
        row.addView(right, Theme.lpm(0, Math.max(1, Theme.dp(context, 0.6f)), 1f));
        return row;
    }

    // ------------------------------------------------------------------ station picker

    private void openPicker(final boolean isFrom) {
        pickingFrom = isFrom;
        final Dialog dialog = new Dialog(activity);
        dialog.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);
        LinearLayout column = Theme.column(activity);
        column.setBackground(Theme.fill(Theme.color(Theme.PANEL), Theme.dp(activity, 20f)));
        Theme.pad(column, activity, 16f, 16f, 16f, 16f);

        LinearLayout header = Theme.row(activity);
        header.addView(Theme.tv(activity, isFrom ? "محطة القيام" : "محطة الوصول", 16f, Theme.TEXT, 700),
                Theme.lpm(0, -2, 1f));
        TextView cancel = Theme.tv(activity, "إلغاء", 14f, Theme.GOLD, 700);
        cancel.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                dialog.dismiss();
            }
        });
        header.addView(cancel);
        column.addView(header);

        final EditText search = new EditText(activity);
        search.setHint("اكتب اسم المحطة");
        search.setTextSize(14.5f);
        search.setTypeface(Theme.face(400));
        search.setTextColor(Theme.color(Theme.TEXT));
        search.setHintTextColor(Theme.color(Theme.MUTED));
        search.setBackground(Theme.box(Theme.color(Theme.PANEL2), Theme.dp(activity, 12f),
                Math.max(1, Theme.dp(activity, 0.6f)), Theme.color(Theme.LINE)));
        search.setSingleLine(true);
        search.setPadding(Theme.dp(activity, 14f), Theme.dp(activity, 10f),
                Theme.dp(activity, 14f), Theme.dp(activity, 10f));
        Theme.margin(search, activity, 0f, 12f, 0f, 8f);
        column.addView(search);

        final TextView counter = Theme.tv(activity, "", 12f, Theme.MUTED, 400);
        Theme.pad(counter, activity, 2f, 0f, 2f, 8f);
        column.addView(counter);

        ScrollView scroll = new ScrollView(activity);
        final LinearLayout list = Theme.column(activity);
        scroll.addView(list);
        column.addView(scroll, Theme.lpm(-1, 0, 1f));

        final Runnable rebuild = new Runnable() {
            @Override
            public void run() {
                String query = Fmt.norm(search.getText().toString());
                list.removeAllViews();
                int shown = 0;
                int total = 0;
                for (final String station : store.stations) {
                    total++;
                    if (query.length() > 0 && !Fmt.nameHit(station, query)) continue;
                    shown++;
                    TextView item = Theme.tv(activity, station, 15f, Theme.TEXT, 500);
                    Theme.pad(item, activity, 10f, 13f, 10f, 13f);
                    item.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View view) {
                            if (pickingFrom) {
                                store.searchStations(station, store.searchTo());
                            } else {
                                store.searchStations(store.searchFrom(), station);
                            }
                            dialog.dismiss();
                            sheet = null;
                            refresh();
                        }
                    });
                    list.addView(item);
                }
                counter.setText(shown + " محطة من " + total);
            }
        };
        search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                rebuild.run();
            }
        });
        rebuild.run();
        dialog.setContentView(column);
        sheet = dialog;
        dialog.show();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(Theme.fill(0, 0));
            dialog.getWindow().setLayout(-1, (int) (activity.getResources().getDisplayMetrics().heightPixels * 0.8d));
        }
    }

    boolean closeSheets() {
        if (sheet == null || !sheet.isShowing()) return false;
        sheet.dismiss();
        sheet = null;
        return true;
    }

    // ------------------------------------------------------------------ results

    void refresh() {
        String from = store.searchFrom();
        String to = store.searchTo();
        fromValue.setText(from.length() > 0 ? Fmt.disp(from) : "اختار المحطة");
        fromValue.setTextColor(Theme.color(from.length() > 0 ? Theme.TEXT : Theme.MUTED));
        toValue.setText(to.length() > 0 ? Fmt.disp(to) : "اختار المحطة");
        toValue.setTextColor(Theme.color(to.length() > 0 ? Theme.TEXT : Theme.MUTED));
        if (nextCard != null) nextCard.show(from, to);
        autoRefresh();
        results.removeAllViews();
        results.setVisibility(GONE);
        searchAsync();
    }

    /** Pulls the feed at most once a minute while the user is on this tab. */
    void autoRefresh() {
        if (System.currentTimeMillis() - store.feedCheckedAt() < 60000) return;
        FeedSync.sync(store, new FeedSync.Done() {
            @Override
            public void done(int result, int lines, int changes) {
                if (result != FeedSync.FAILED) refresh();
            }
        });
    }

    private void searchAsync() {
        final String from = store.searchFrom();
        final String to = store.searchTo();
        if (from.length() == 0 || to.length() == 0) return;
        try {
            Stats.search(activity, from, to);
        } catch (Throwable ignored) {
        }
        final int stamp = store.dataStamp();
        final List<Model.Line> lines = store.lines;
        new Thread(new Runnable() {
            @Override
            public void run() {
                Calendar now = Calendar.getInstance(TimeZone.getTimeZone("Africa/Cairo"));
                final int nowMinutes = now.get(12) + now.get(11) * 60;
                final int day = now.get(7) - 1;
                try {
                    final List<Planner.Timed> direct = Planner.direct(lines, from, to, day, stamp);
                    final List<Planner.Timed> offDay = Planner.offDay(lines, from, to, day, stamp);
                    final Planner.Plan plan = direct.isEmpty()
                            ? Planner.plan(lines, from, to, nowMinutes, day, stamp) : null;
                    activity.runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            if (lines != store.lines) return;
                            if (!from.equals(store.searchFrom()) || !to.equals(store.searchTo())) return;
                            render(direct, plan, offDay);
                        }
                    });
                } catch (Throwable ignored) {
                }
            }
        }).start();
    }

    private void render(List<Planner.Timed> direct, Planner.Plan plan, List<Planner.Timed> offDay) {
        boolean friday = Calendar.getInstance(TimeZone.getTimeZone("Africa/Cairo")).get(7) == 6;
        results.removeAllViews();
        boolean any = false;
        if (!direct.isEmpty()) {
            // One list, in clock order: the trains that run today and the ones that do not sit
            // together, so a train that is off today stays where its departure time puts it.
            for (Planner.Timed timed : Planner.dayList(direct, offDay)) {
                addTimedRow(timed, any, friday);
                any = true;
            }
        } else {
            if (plan != null && plan.legs.size() >= 2) {
                for (Planner.Leg leg : plan.legs) {
                    addRow(leg.train, Fmt.disp(leg.from) + " " + Fmt.ar(leg.dep) + " ← "
                                    + Fmt.disp(leg.to) + " " + Fmt.ar(leg.arr),
                            Fmt.dur(leg.dep, leg.arr), any, Fmt.daysNote(leg.days, leg.nf));
                    any = true;
                }
            }
            for (Planner.Timed timed : offDay) {
                addTimedRow(timed, any, friday);
                any = true;
            }
        }
        if (!any) {
            TextView empty = Theme.tv(activity, "مفيش رحلة مباشرة في البيانات المحفوظة", 13f, Theme.MUTED, 500);
            empty.setGravity(android.view.Gravity.CENTER_VERTICAL);
            Theme.pad(empty, activity, 15f, 14f, 15f, 14f);
            results.addView(empty);
        }
        results.setVisibility(VISIBLE);
    }

    /** One train row: number, clock times, duration, and the note for a day it does not run. */
    private void addTimedRow(Planner.Timed timed, boolean divider, boolean friday) {
        String train = timed.n + ((friday && timed.nf) ? "  ✕" : "");
        addRow(train, Fmt.ar(timed.dep) + " ← " + Fmt.ar(timed.arr),
                Fmt.dur(timed.dep, timed.arr), divider, Fmt.daysNote(timed.days, timed.nf));
    }

    private void addRow(String train, String times, String duration, boolean divider, String note) {
        Context context = activity;
        if (divider) {
            View line = new View(context);
            line.setBackgroundColor(Theme.color(Theme.LINE));
            results.addView(line, Theme.lp(-1, Math.max(1, Theme.dp(context, 0.6f))));
        }
        LinearLayout row = Theme.row(context);
        Theme.pad(row, context, 15f, 13f, 15f, 13f);
        row.addView(Theme.tv(context, train, 15f, Theme.GOLD, 700), Theme.lp(Theme.dp(context, 58f), -2));
        row.addView(Theme.tv(context, times, 14.5f, Theme.TEXT, 500), Theme.lpm(0, -2, 1f));
        row.addView(Theme.tv(context, duration, 12.5f, Theme.MUTED, 400));
        if (note == null || note.length() == 0) {
            results.addView(row);
            return;
        }
        LinearLayout block = Theme.column(context);
        block.addView(row);
        TextView noteView = Theme.tv(context, note, 11f, Theme.GOLD, 500);
        Theme.pad(noteView, context, 15f, 0f, 15f, 10f);
        block.addView(noteView);
        results.addView(block);
    }

    // ------------------------------------------------------------------ ticking

    void startTicking() {
        ui.removeCallbacks(tick);
        ui.postDelayed(tick, 30000L);
    }

    void stopTicking() {
        ui.removeCallbacks(tick);
    }
}
