package eg.train;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.AtomicFile;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.json.JSONArray;
import org.json.JSONObject;

/**
 * The timetable in memory, and where it comes from.
 *
 * Two copies exist: the baseline bundled in the APK ({@code assets/lines.json}, written at
 * build time from the data file) and the last downloaded payload ({@code egt_data.json}).
 * Whichever has the higher revision wins at load, so a fresh install works offline and an
 * updated install keeps its newer data across restarts.
 *
 * The downloaded file is written through {@link AtomicFile}: a crash mid-write leaves the
 * previous timetable intact rather than a truncated one.
 */
final class Store {

    private final Context context;
    private final Map<String, double[]> coords = new HashMap<String, double[]>();

    /** All runs, replaced wholesale when a new revision lands. */
    volatile List<Model.Line> lines = new ArrayList<Model.Line>();
    /** Every station name that appears in the timetable, sorted. */
    volatile List<String> stations = new ArrayList<String>();
    /** Set while the trip tab is open: apply the new data to disk but not to the screen. */
    volatile boolean holdApply;

    private volatile int revision;
    private volatile int embeddedRev;
    private volatile int stamp = 1;

    Store(Context context) {
        this.context = context;
    }

    Context context() {
        return context;
    }

    // ------------------------------------------------------------------ loading

    /** Loads coordinates and the best available timetable. Safe to call more than once. */
    void load() {
        loadCoords();
        try {
            JSONObject embedded = new JSONObject(readAsset("lines.json"));
            embeddedRev = embedded.getInt("rev");
            JSONObject downloaded = null;
            try {
                downloaded = new JSONObject(new String(new AtomicFile(file()).readFully(), "UTF-8"));
            } catch (Exception ignored) {
            }
            int downloadedRev = downloaded == null ? 0 : downloaded.optInt("rev", 0);
            if (FeedSpec.pickSource(embeddedRev, downloadedRev, downloaded != null) != 1) downloaded = embedded;
            try {
                lines = FeedSpec.parseSnapshot(downloaded);
                embedded = downloaded;
            } catch (Exception bad) {
                lines = FeedSpec.parseSnapshot(embedded);
            }
            stations = stationsIn(lines);
            revision = embedded.getInt("rev");
            stamp++;
        } catch (Exception ignored) {
        }
    }

    private void loadCoords() {
        try {
            JSONObject json = new JSONObject(readAsset("coords.json"));
            java.util.Iterator<String> keys = json.keys();
            while (keys.hasNext()) {
                String name = keys.next();
                JSONArray point = json.getJSONArray(name);
                coords.put(name, new double[]{point.getDouble(0), point.getDouble(1), point.optDouble(2, 0d)});
            }
        } catch (Throwable ignored) {
        }
    }

    // ------------------------------------------------------------------ feed application

    /**
     * Applies a verified payload. Returns {lines, changedRuns}, or {0,0} when the payload is
     * not newer than what we hold.
     */
    synchronized int[] applyFeed(String text, FeedSpec.Manifest manifest) throws Exception {
        JSONObject json = manifest == null ? new JSONObject(text) : FeedSpec.payload(text, manifest);
        int rev = json.getInt("rev");
        if (!newer(revision, rev)) return new int[]{0, 0};
        List<Model.Line> parsed = FeedSpec.parseSnapshot(json);
        int lineCount = json.getJSONArray("lines").length();
        List<String> stationList = stationsIn(parsed);
        int changed = changedRuns(lines, parsed);
        AtomicFile target = new AtomicFile(file());
        FileOutputStream out = target.startWrite();
        try {
            out.write(text.getBytes("UTF-8"));
            target.finishWrite(out);
            if (holdApply) return new int[]{0, 0};
            stations = stationList;
            lines = parsed;
            revision = rev;
            stamp++;
            return new int[]{lineCount, changed};
        } catch (Exception e) {
            target.failWrite(out);
            throw e;
        }
    }

    /** How many runs were added, removed or changed between two revisions. */
    private static int changedRuns(List<Model.Line> before, List<Model.Line> after) {
        Map<String, String> signatures = new HashMap<String, String>();
        for (Model.Line line : before) signatures.put(line.id, runSignature(line));
        int changed = 0;
        for (Model.Line line : after) {
            if (!runSignature(line).equals(signatures.remove(line.id))) changed++;
        }
        return signatures.size() + changed;
    }

    private static String runSignature(Model.Line line) {
        return line.from + "\n" + line.to + "\n" + Model.trainJson(line.trains.get(0));
    }

    static boolean newer(int current, int candidate) {
        return candidate > current;
    }

    /** Highest revision we hold, bundled or downloaded. */
    int bestRev() {
        return FeedSpec.floor(embeddedRev, revision);
    }

    int embeddedRev() {
        return embeddedRev;
    }

    // ------------------------------------------------------------------ queries

    static List<String> stationsIn(List<Model.Line> list) {
        return FeedSpec.stations(list);
    }

    double[] coord(String station) {
        return coords.get(Fmt.disp(station));
    }

    Map<String, double[]> coords() {
        return coords;
    }

    /** Station order along a line, taken from its longest train. */
    List<String> seqOf(Model.Line line) {
        List<String> longest = new ArrayList<String>();
        for (Model.Train train : line.trains) {
            if (train.stops.size() > longest.size()) {
                longest = new ArrayList<String>();
                for (Model.Stop stop : train.stops) longest.add(stop.name);
            }
        }
        List<String> seq = new ArrayList<String>();
        seq.add(line.from);
        seq.addAll(longest);
        seq.add(line.to);
        return seq;
    }

    /** Bumped on every data change so views know to recompute. */
    int dataStamp() {
        return stamp;
    }

    // ------------------------------------------------------------------ files and prefs

    /** Drops the downloaded payload so the next sync fetches it again from the manifest. */
    void dropDownloaded() {
        try {
            File target = file();
            if (target != null && target.exists()) target.delete();
        } catch (Throwable ignored) {
        }
    }

    /** The downloaded payload, or null when this install still runs on the bundled baseline. */
    byte[] downloadedPayload() {
        try {
            File target = file();
            if (target == null || !target.exists()) return null;
            return new AtomicFile(target).readFully();
        } catch (Throwable ignored) {
            return null;
        }
    }

    private File file() {
        return new File(context.getFilesDir(), "egt_data.json");
    }

    String readAsset(String name) throws Exception {
        return new String(readAll(context.getAssets().open(name)), "UTF-8");
    }

    static byte[] readAll(InputStream in) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream(65536);
        byte[] buffer = new byte[16384];
        int n;
        while ((n = in.read(buffer)) > 0) out.write(buffer, 0, n);
        in.close();
        return out.toByteArray();
    }

    private SharedPreferences prefs() {
        return context.getSharedPreferences("egt_ui", 0);
    }

    long feedCheckedAt() {
        return prefs().getLong("feedCheck", 0L);
    }

    void feedCheckedAt(long when) {
        prefs().edit().putLong("feedCheck", when).apply();
    }

    String feedEtag() {
        return prefs().getString("feedEtag", "");
    }

    void feedEtag(String etag) {
        prefs().edit().putString("feedEtag", etag == null ? "" : etag).apply();
    }

    String manifestEtag() {
        return prefs().getString("manEtag", "");
    }

    void manifestEtag(String etag) {
        prefs().edit().putString("manEtag", etag == null ? "" : etag).apply();
    }

    /** Last pair the user searched, so the app reopens on it. */
    String searchFrom() {
        return prefs().getString("sFrom", "");
    }

    String searchTo() {
        return prefs().getString("sTo", "");
    }

    void searchStations(String from, String to) {
        prefs().edit().putString("sFrom", from).putString("sTo", to).apply();
    }
}
