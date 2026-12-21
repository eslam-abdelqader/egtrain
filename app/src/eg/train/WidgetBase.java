package eg.train;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.RemoteViews;

import java.util.Calendar;
import java.util.List;
import java.util.TimeZone;

/**
 * The home-screen widgets: three separate sizes, each with its own stations.
 *
 * Each widget remembers the pair it was configured with ({@code f<id>} / {@code t<id>} in the
 * "egt_widget" prefs), shows the next departure big, then as many following departures as its
 * height allows. Tapping any part of it opens the app on that pair.
 */
public abstract class WidgetBase extends AppWidgetProvider {

    static final String PREFS = "egt_widget";
    static final Class<?>[] SIZES = {WidgetSmall.class, WidgetMedium.class, WidgetLarge.class};

    /** Layout heights used to decide how many extra rows fit (dp). */
    private static final int HEAD_HEIGHT_DP = 142;
    private static final int ROW_HEIGHT_DP = 36;

    private static final int[] EXTRA_MIN = {0, 1, 2};
    private static final int[] EXTRA_MAX = {0, 2, 4};
    private static final int[] LAYOUTS = {R.layout.widget_small, R.layout.widget_medium, R.layout.widget_large};

    abstract int layoutId();

    abstract int minExtraRows();

    abstract int maxExtraRows();

    // ------------------------------------------------------------------ preferences

    static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, 0);
    }

    static String from(Context context, int widgetId) {
        return prefs(context).getString("f" + widgetId, "");
    }

    static String to(Context context, int widgetId) {
        return prefs(context).getString("t" + widgetId, "");
    }

    static void trip(Context context, int widgetId, String from, String to) {
        prefs(context).edit()
                .putString("f" + widgetId, from == null ? "" : from)
                .putString("t" + widgetId, to == null ? "" : to)
                .apply();
    }

    // ------------------------------------------------------------------ provider hooks

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] widgetIds) {
        for (int id : widgetIds) {
            paint(context, manager, id, extraFor(heightDp(manager, id), minExtraRows(), maxExtraRows()), layoutId());
        }
    }

    @Override
    public void onAppWidgetOptionsChanged(Context context, AppWidgetManager manager, int id, Bundle options) {
        paint(context, manager, id, extraFor(heightDp(manager, id), minExtraRows(), maxExtraRows()), layoutId());
    }

    @Override
    public void onDeleted(Context context, int[] widgetIds) {
        SharedPreferences.Editor editor = prefs(context).edit();
        for (int id : widgetIds) {
            editor.remove("f" + id);
            editor.remove("t" + id);
        }
        editor.apply();
    }

    // ------------------------------------------------------------------ painting

    /** Repaints every widget of every size; called after the timetable changes. */
    static void refreshAll(Context context) {
        try {
            AppWidgetManager manager = AppWidgetManager.getInstance(context);
            for (int i = 0; i < SIZES.length; i++) {
                int[] ids = manager.getAppWidgetIds(new android.content.ComponentName(context, SIZES[i]));
                for (int id : ids) {
                    paintStatic(context, manager, id,
                            extraFor(heightDp(manager, id), EXTRA_MIN[i], EXTRA_MAX[i]), LAYOUTS[i]);
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private static void paintStatic(Context context, AppWidgetManager manager, int id, int extraRows, int layout) {
        WidgetPaint.paint(context, manager, id, extraRows, layout);
    }

    private void paint(Context context, AppWidgetManager manager, int id, int extraRows, int layout) {
        WidgetPaint.paint(context, manager, id, extraRows, layout);
    }

    /** How many extra departure rows fit in this widget's current height. */
    static int extraFor(int heightDp, int min, int max) {
        int rows = Math.round((heightDp - HEAD_HEIGHT_DP) / (float) ROW_HEIGHT_DP);
        if (rows < min) rows = min;
        return rows > max ? max : rows;
    }

    private static int heightDp(AppWidgetManager manager, int id) {
        try {
            Bundle options = manager.getAppWidgetOptions(id);
            int height = options.getInt("appWidgetMinHeight", 0);
            if (height <= 0) height = options.getInt("appWidgetMaxHeight", 0);
            return height > 0 ? height : 180;
        } catch (Throwable ignored) {
            return 180;
        }
    }
}
