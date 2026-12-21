package eg.train;

import java.util.ArrayList;
import java.util.List;

import org.json.JSONArray;
import org.json.JSONObject;

/**
 * The timetable model, and its JSON form.
 *
 * A {@link Line} is one scheduled run: a train that leaves {@code from} at {@code dep},
 * reaches {@code to} at {@code arr}, and passes {@code stops} in between. The hosted feed
 * and the bundled baseline both use this shape, so parsing is shared.
 */
final class Model {

    /** One run of a train along one line. */
    static final class Line {
        String id = "";
        String from = "";
        String to = "";
        String date = "";
        String src = "bundle";
        long at;
        final List<Train> trains = new ArrayList<Train>();
    }

    /** A station on a run: times are null when the timetable has none for it. */
    static final class Stop {
        final String name;
        final String arr;
        final String dep;

        Stop(String name, String arr) {
            this(name, arr, null);
        }

        Stop(String name, String arr, String dep) {
            this.name = name;
            this.arr = arr;
            this.dep = dep;
        }
    }

    /** The train itself: number, terminals, optional weekday mask, and its stops. */
    static final class Train {
        String n = "";
        String dep = "";
        String arr = "";
        /** null = every day; otherwise the Calendar days the train runs. */
        int[] days;
        /** true = the train does not run on Friday. */
        boolean nf;
        final List<Stop> stops = new ArrayList<Stop>();
    }

    private Model() {
    }

    static Line lineFrom(JSONObject json) {
        Line line = new Line();
        line.id = json.optString("id", "");
        line.from = json.optString("from", "");
        line.to = json.optString("to", "");
        line.date = json.optString("date", "");
        line.src = json.optString("src", "bundle");
        line.at = json.optLong("at", 0L);
        JSONArray trains = json.optJSONArray("trains");
        if (trains != null) {
            for (int i = 0; i < trains.length(); i++) {
                JSONObject t = trains.optJSONObject(i);
                if (t != null) line.trains.add(trainFrom(t));
            }
        }
        return line;
    }

    /** Reads a weekday mask, dropping values outside 0..6 and collapsing to null when empty. */
    private static int[] readDays(JSONObject json) {
        JSONArray raw = json.optJSONArray("days");
        if (raw == null || raw.length() == 0) return null;
        int[] kept = new int[raw.length()];
        int n = 0;
        for (int i = 0; i < raw.length(); i++) {
            int d = raw.optInt(i, -1);
            if (d >= 0 && d <= 6) kept[n++] = d;
        }
        if (n == 0) return null;
        if (n == raw.length()) return kept;
        int[] trimmed = new int[n];
        System.arraycopy(kept, 0, trimmed, 0, n);
        return trimmed;
    }

    /** The Friday flag arrives as "nofri" or "nf", as a boolean, 1, or "true". */
    private static boolean readNoFriday(JSONObject json) {
        Object value = json.opt("nofri");
        if (value == null) value = json.opt("nf");
        if (value instanceof Boolean) return (Boolean) value;
        if (value instanceof Number) return ((Number) value).intValue() == 1;
        if (!(value instanceof String)) return false;
        String s = ((String) value).trim();
        return "1".equals(s) || "true".equalsIgnoreCase(s);
    }

    static boolean runsOn(Train train, int dayIndex) {
        return runsOn(train.days, train.nf, dayIndex);
    }

    /** Friday is day 5; a null mask means "every day". */
    static boolean runsOn(int[] days, boolean noFriday, int dayIndex) {
        if (noFriday && dayIndex == 5) return false;
        if (days == null) return true;
        for (int d : days) {
            if (d == dayIndex) return true;
        }
        return false;
    }

    static String stopArr(Stop stop) {
        return (stop.arr == null || stop.arr.length() == 0) ? stop.dep : stop.arr;
    }

    static String stopDep(Stop stop) {
        return (stop.dep == null || stop.dep.length() == 0) ? stop.arr : stop.dep;
    }

    static Stop stopFrom(Object raw) {
        if (raw instanceof String) return new Stop((String) raw, null);
        JSONObject json = (JSONObject) raw;
        String name = json.optString("name", "");
        String arr = json.optString("arr", "");
        String dep = json.optString("dep", "");
        return new Stop(name, arr.length() == 0 ? null : arr, dep.length() == 0 ? null : dep);
    }

    static Train trainFrom(JSONObject json) {
        Train train = new Train();
        train.n = json.optString("n", "");
        train.dep = json.optString("dep", "");
        train.arr = json.optString("arr", "");
        train.nf = readNoFriday(json);
        train.days = readDays(json);
        JSONArray stops = json.optJSONArray("s");
        if (stops != null) {
            for (int i = 0; i < stops.length(); i++) {
                Object raw = stops.opt(i);
                if (raw != null && raw != JSONObject.NULL) train.stops.add(stopFrom(raw));
            }
        }
        return train;
    }

    static JSONObject trainJson(Train train) {
        JSONObject json = new JSONObject();
        try {
            json.put("n", train.n);
            json.put("dep", train.dep);
            json.put("arr", train.arr);
            json.put("nf", train.nf ? 1 : 0);
            if (train.days != null) {
                JSONArray days = new JSONArray();
                for (int d : train.days) days.put(d);
                json.put("days", days);
            }
            JSONArray stops = new JSONArray();
            for (Stop stop : train.stops) {
                if (stop.arr == null && stop.dep == null) {
                    stops.put(stop.name);
                } else {
                    JSONObject s = new JSONObject();
                    s.put("name", stop.name);
                    if (stop.arr != null) s.put("arr", stop.arr);
                    if (stop.dep != null) s.put("dep", stop.dep);
                    stops.put(s);
                }
            }
            json.put("s", stops);
        } catch (Exception ignored) {
        }
        return json;
    }
}
