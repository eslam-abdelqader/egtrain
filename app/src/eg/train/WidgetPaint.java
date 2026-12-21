package eg.train;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;
import android.widget.RemoteViews;

import java.util.Calendar;
import java.util.List;
import java.util.TimeZone;

/**
 * Fills one widget with the next departures for its pair.
 *
 * The timetable is read and searched on a worker thread (a big feed parse on the main thread
 * would drop frames in the launcher), then the views are written on the main thread.
 */
final class WidgetPaint {

    private static final int[] ROW_IDS = {R.id.w_row1, R.id.w_row2, R.id.w_row3, R.id.w_row4};
    private static final int[] DIVIDER_IDS = {R.id.w_div1, R.id.w_div2, R.id.w_div3, R.id.w_div4};
    private static final int[] NUMBER_IDS = {R.id.w_n1, R.id.w_n2, R.id.w_n3, R.id.w_n4};
    private static final int[] TIME_IDS = {R.id.w_t1, R.id.w_t2, R.id.w_t3, R.id.w_t4};
    private static final int[] DURATION_IDS = {R.id.w_d1, R.id.w_d2, R.id.w_d3, R.id.w_d4};

    private WidgetPaint() {
    }

    static void paint(final Context context, final AppWidgetManager manager, final int widgetId,
                      final int extraRows, final int layoutId) {
        final String from = WidgetBase.from(context, widgetId);
        final String to = WidgetBase.to(context, widgetId);
        if (from.length() == 0 || to.length() == 0) {
            apply(context, manager, widgetId, layoutId, extraRows, "اختار المحطة", "", "", "دوس واختار المحطتين",
                    new String[0][]);
            return;
        }
        new Thread(new Runnable() {
            @Override
            public void run() {
                Calendar now = Calendar.getInstance(TimeZone.getTimeZone("Africa/Cairo"));
                int day = now.get(7) - 1;
                final String pair = Fmt.disp(from) + " ← " + Fmt.disp(to);
                final String date = Fmt.WEEK[day] + " · " + Fmt.pad(now.get(5)) + "/" + Fmt.pad(now.get(2) + 1);
                String title = "";
                String footer = "";
                String[][] rows = new String[0][];
                try {
                    Store store = new Store(context);
                    store.load();
                    List<Planner.Timed> direct = Planner.direct(store.lines, from, to, day, store.dataStamp());
                    if (direct.isEmpty()) {
                        footer = Planner.untimedCount(store.lines, from, to, store.dataStamp()) > 0
                                ? "مفيش رحلة مباشرة في البيانات المحفوظة"
                                : "مفيش رحلات النهاردة";
                    } else {
                        Planner.Timed next = direct.get(0);
                        title = Fmt.iso(Fmt.ar(next.dep));
                        footer = "قطار " + Fmt.iso(next.n) + " · يوصل " + Fmt.iso(Fmt.ar(next.arr));
                        if (extraRows > 0) footer = footer + " · " + duration(next.dep, next.arr);
                        int extra = Math.min(extraRows, direct.size() - 1);
                        rows = new String[Math.max(extra, 0)][];
                        for (int i = 0; i < extra; i++) {
                            Planner.Timed later = direct.get(i + 1);
                            rows[i] = new String[]{
                                    Fmt.iso(later.n),
                                    Fmt.iso(Fmt.ar(later.dep)) + " ← " + Fmt.iso(Fmt.ar(later.arr)),
                                    duration(later.dep, later.arr),
                            };
                        }
                    }
                } catch (Throwable ignored) {
                    title = "";
                    footer = "";
                }
                final String finalTitle = title;
                final String finalFooter = footer;
                final String[][] finalRows = rows;
                new Handler(Looper.getMainLooper()).post(new Runnable() {
                    @Override
                    public void run() {
                        apply(context, manager, widgetId, layoutId, extraRows, pair, date, finalTitle,
                                finalFooter.length() > 0 ? finalFooter : "", finalRows);
                    }
                });
            }
        }).start();
    }

    private static String duration(String from, String to) {
        int minutes = Fmt.mins(to) - Fmt.mins(from);
        if (minutes < 0) minutes += 1440;
        return (minutes / 60) + " س " + Fmt.pad(minutes % 60) + " د";
    }

    private static void apply(Context context, AppWidgetManager manager, int widgetId, int layoutId,
                              int extraRows, String pair, String date, String nextTime, String nextSub,
                              String[][] rows) {
        RemoteViews views = new RemoteViews(context.getPackageName(), layoutId);
        views.setTextViewText(R.id.w_title, pair);
        views.setTextViewText(R.id.w_date, date);
        views.setTextViewText(R.id.w_next_time, nextTime);
        views.setTextViewText(R.id.w_next_sub, nextSub);
        for (int i = 0; i < extraRows; i++) {
            boolean shown = i < rows.length && rows[i] != null;
            views.setViewVisibility(DIVIDER_IDS[i], (i != 0 || shown) ? 0 : 8);
            views.setViewVisibility(ROW_IDS[i], shown ? 0 : 8);
            if (shown) {
                views.setTextViewText(NUMBER_IDS[i], rows[i][0]);
                views.setTextViewText(TIME_IDS[i], rows[i][1]);
                views.setTextViewText(DURATION_IDS[i], rows[i][2]);
            }
        }
        Intent intent = new Intent(context, MainActivity.class);
        intent.putExtra("search", true);
        intent.putExtra("from", WidgetBase.from(context, widgetId));
        intent.putExtra("to", WidgetBase.to(context, widgetId));
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP
                | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (android.os.Build.VERSION.SDK_INT >= 31) flags |= PendingIntent.FLAG_IMMUTABLE;
        PendingIntent click = PendingIntent.getActivity(context, widgetId, intent, flags);
        views.setOnClickPendingIntent(R.id.w_title, click);
        views.setOnClickPendingIntent(R.id.w_next_time, click);
        views.setOnClickPendingIntent(R.id.w_next_sub, click);
        for (int i = 0; i < extraRows; i++) {
            views.setOnClickPendingIntent(ROW_IDS[i], click);
        }
        manager.updateAppWidget(widgetId, views);
    }
}
