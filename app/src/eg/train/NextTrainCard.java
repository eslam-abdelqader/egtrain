package eg.train;

import android.content.Context;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Calendar;
import java.util.List;
import java.util.TimeZone;

/**
 * The card above the results: the next train for the chosen pair, counting forward from now.
 *
 * If nothing is left today it says so and shows the first train of the next day that has one,
 * which is the question riders actually ask in the evening.
 */
final class NextTrainCard extends LinearLayout {

    private final MainActivity activity;
    private final Store store;
    private String from = "";
    private String to = "";
    private int generation;

    NextTrainCard(MainActivity activity, Store store) {
        super(activity);
        this.activity = activity;
        this.store = store;
        setOrientation(VERTICAL);
        setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    }

    void show(String from, String to) {
        if (!this.from.equals(from) || !this.to.equals(to)) setVisibility(GONE);
        this.from = from;
        this.to = to;
        render();
    }

    void render() {
        final int ticket = ++generation;
        final String from = this.from;
        final String to = this.to;
        if (from.isEmpty() || to.isEmpty()) {
            setVisibility(GONE);
            return;
        }
        final Calendar now = Calendar.getInstance(TimeZone.getTimeZone("Africa/Cairo"));
        final int today = now.get(7) - 1;
        final int nowMinutes = now.get(12) + now.get(11) * 60;
        final List<Model.Line> lines = store.lines;
        final int stamp = store.dataStamp();
        new Thread(new Runnable() {
            @Override
            public void run() {
                Planner.Timed found = null;
                int dayOffset = 0;
                for (int offset = 0; offset <= 7 && found == null; offset++) {
                    for (Planner.Timed timed : Planner.direct(lines, from, to, (today + offset) % 7, stamp)) {
                        if (offset > 0 || Fmt.mins(timed.dep) >= nowMinutes) {
                            found = timed;
                            break;
                        }
                    }
                    if (found != null) dayOffset = offset;
                }
                final Planner.Timed next = found;
                final int offset = dayOffset;
                activity.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (ticket != generation) return;
                        if (lines != store.lines) return;
                        paint(next, offset, now, today, nowMinutes);
                    }
                });
            }
        }).start();
    }

    private void paint(Planner.Timed next, int dayOffset, Calendar now, int today, int nowMinutes) {
        removeAllViews();
        if (next == null) {
            setVisibility(GONE);
            return;
        }
        setVisibility(VISIBLE);
        Context context = activity;
        String detail;
        int detailColor;
        if (dayOffset == 0) {
            setBackground(Theme.box(Theme.color(Theme.GREEN_CARD), Theme.dp(context, 18f),
                    Math.max(1, Theme.dp(context, 0.6f)), Theme.color(Theme.GREEN_LINE)));
            Theme.pad(this, context, 18f, 18f, 18f, 16f);
            addView(Theme.tv(context, "القطار القادم من " + Fmt.disp(from) + " · "
                            + Fmt.WEEK[now.get(7) - 1] + " " + now.get(5) + "/" + (now.get(2) + 1),
                    12.5f, Theme.GREEN_SOFT, 500));
            addView(Theme.tv(context, Fmt.iso(Fmt.ar(next.dep)), 37f, Theme.TEXT, 700));
            int left = Fmt.mins(next.dep) - nowMinutes;
            String wait = (left >= 60 ? (left / 60) + " ساعة و" : "") + (left % 60) + " دقيقة";
            detail = "قطار " + Fmt.iso(next.n) + " · يوصل " + Fmt.iso(Fmt.ar(next.arr))
                    + " · باقي " + Fmt.iso(wait);
            detailColor = Theme.GREEN_SOFT2;
        } else {
            setBackground(Theme.box(Theme.color(Theme.PANEL), Theme.dp(context, 18f),
                    Math.max(1, Theme.dp(context, 0.6f)), Theme.color(Theme.LINE)));
            Theme.pad(this, context, 18f, 18f, 18f, 16f);
            addView(Theme.tv(context, "مفيش قطارات باقية النهاردة على الخط ده", 12.5f, Theme.MUTED, 500));
            String lead = dayOffset == 1 ? "أول قطار بكرة " : "أول قطار يوم " + Fmt.dayName((today + dayOffset) % 7) + " ";
            addView(Theme.tv(context, lead + Fmt.iso(Fmt.ar(next.dep)), 19f, Theme.TEXT, 700));
            detail = "قطار " + Fmt.iso(next.n) + " · يوصل " + Fmt.iso(Fmt.ar(next.arr));
            detailColor = Theme.MUTED;
        }
        addView(Theme.tv(context, detail, 13.5f, detailColor, 400));
        String note = Fmt.daysNote(next.days, next.nf);
        if (note != null) {
            TextView noteView = Theme.tv(context, note, 11.5f, Theme.GOLD, 500);
            LinearLayout.LayoutParams lp = Theme.lp(-2, -2);
            lp.topMargin = Theme.dp(context, 4f);
            addView(noteView, lp);
        }
    }
}
