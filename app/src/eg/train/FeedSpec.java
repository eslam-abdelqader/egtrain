package eg.train;

import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.json.JSONArray;
import org.json.JSONObject;

/**
 * The hosted timetable feed: its manifest, and the rules a payload must satisfy before the
 * app will replace a working timetable with it.
 *
 * The feed lives in a public GitHub repo. {@code data-version.json} says which revision is
 * current and carries the payload's SHA-256 and size; {@code data.json} is the payload. Both
 * are checked, because a truncated download that still parses would silently lose trains.
 */
final class FeedSpec {

    static final String MANIFEST_URL =
            "https://raw.githubusercontent.com/eslam-abdelqader/egtrain/refs/heads/main/data-version.json";
    static final String PAYLOAD_URL =
            "https://github.com/eslam-abdelqader/egtrain/releases/download/data/data.json";

    /** A plausible timetable has this many runs; anything outside is a broken payload. */
    static final int MIN_RUNS = 800;
    static final int MAX_RUNS = 3000;

    private FeedSpec() {
    }

    /** What the manifest says about the current payload. */
    static final class Manifest {
        int dataVersion;
        String url = "";
        String sha256 = "";
        long bytes;
        int runs;
        int withStops;
    }

    static Manifest manifest(String text) throws Exception {
        JSONObject json = new JSONObject(text);
        Manifest manifest = new Manifest();
        manifest.dataVersion = json.getInt("dataVersion");
        manifest.url = json.optString("url", "").trim();
        manifest.sha256 = json.optString("sha256", "").trim().toLowerCase(Locale.US);
        manifest.bytes = json.optLong("bytes", 0L);
        manifest.runs = json.optInt("runs", 0);
        manifest.withStops = json.optInt("withStops", 0);
        if (manifest.dataVersion <= 0) throw new Exception("manifest: dataVersion");
        if (manifest.url.length() == 0) manifest.url = PAYLOAD_URL;
        if (!manifest.url.startsWith("https://")) throw new Exception("manifest: url");
        if (manifest.sha256.length() != 64) throw new Exception("manifest: sha256");
        if (manifest.runs < MIN_RUNS || manifest.runs > MAX_RUNS) throw new Exception("manifest: runs");
        return manifest;
    }

    /** Parses and validates a payload into lines; throws rather than loading a bad table. */
    static List<Model.Line> parseSnapshot(JSONObject json) throws Exception {
        JSONArray runs = json.getJSONArray("runs");
        if (runs.length() < MIN_RUNS || runs.length() > MAX_RUNS) throw new Exception("run count");
        if (json.getInt("rev") <= 0) throw new Exception("Empty timetable");
        if (json.optJSONArray("lines") == null || json.getJSONArray("lines").length() == 0) {
            throw new Exception("Missing line index");
        }
        List<Model.Line> lines = new ArrayList<Model.Line>(runs.length());
        Set<String> ids = new HashSet<String>();
        for (int i = 0; i < runs.length(); i++) {
            JSONObject run = runs.getJSONObject(i);
            Model.Line line = new Model.Line();
            line.id = run.getString("id");
            line.from = run.getString("from");
            line.to = run.getString("to");
            line.src = "feed";
            Model.Train train = Model.trainFrom(run);
            if (line.id.isEmpty() || !ids.add(line.id) || line.from.isEmpty() || line.to.isEmpty()
                    || train.n.isEmpty() || train.dep.isEmpty() || train.arr.isEmpty()) {
                throw new Exception("Invalid or duplicate run");
            }
            if (train.days != null && train.nf) throw new Exception("days and nofri on one run");
            line.trains.add(train);
            lines.add(line);
        }
        return lines;
    }

    /** Verifies size, hash and revision of a payload against its manifest. */
    static JSONObject payload(String text, Manifest manifest) throws Exception {
        byte[] bytes = text.getBytes("UTF-8");
        if (manifest.bytes > 0 && bytes.length != manifest.bytes) throw new Exception("payload: bytes");
        if (!sha256(bytes).equals(manifest.sha256)) throw new Exception("payload: sha256");
        JSONObject json = new JSONObject(text);
        if (json.getInt("rev") != manifest.dataVersion) throw new Exception("payload: rev");
        return json;
    }

    /** 0 = use the bundled copy, 1 = use the downloaded copy. */
    static int pickSource(int embeddedRev, int downloadedRev, boolean downloadedExists) {
        return (!downloadedExists || downloadedRev < embeddedRev) ? 0 : 1;
    }

    /** Every station name that appears anywhere in the timetable, sorted. */
    static List<String> stations(List<Model.Line> lines) {
        java.util.TreeSet<String> names = new java.util.TreeSet<String>();
        for (Model.Line line : lines) {
            names.add(line.from);
            names.add(line.to);
            for (Model.Train train : line.trains) {
                for (Model.Stop stop : train.stops) {
                    if (stop.name != null && !stop.name.isEmpty()) names.add(stop.name);
                }
            }
        }
        return new ArrayList<String>(names);
    }

    static int floor(int a, int b) {
        return b > a ? b : a;
    }

    static String sha256(byte[] bytes) throws Exception {
        byte[] digest = MessageDigest.getInstance("SHA-256").digest(bytes);
        StringBuilder sb = new StringBuilder(64);
        for (byte b : digest) {
            int value = b & 255;
            if (value < 16) sb.append('0');
            sb.append(Integer.toHexString(value));
        }
        return sb.toString();
    }
}
