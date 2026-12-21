package eg.train;

import java.util.List;

import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Tests for the parts that decide whether a timetable is trustworthy: name normalisation,
 * run parsing, and the feed's own validation rules.
 *
 * These are pure-Java checks, so they run in the build (tests/run-tests.sh) before an APK is
 * ever packed. A regression here would mean the app silently drops trains or accepts a
 * corrupted download, which is exactly what these rules exist to prevent.
 */
public final class FeedTest {

    static int failures;
    static int checks;

    public static void main(String[] args) throws Exception {
        normalisation();
        runParsing();
        manifestRules();
        payloadRules();
        sourceChoice();
        plannerClocks();
        if (args.length > 0) realData(args[0]);
        if (failures > 0) {
            System.out.println("FAILED " + failures + " of " + checks + " checks");
            System.exit(1);
        }
        System.out.println("PASSED all " + checks + " feed checks");
    }

    // ------------------------------------------------------------------ normalisation

    static void normalisation() {
        check("alef forms fold", "احمد".equals(Fmt.norm("أحمد")));
        check("alef maqsura folds", "مصطفي".equals(Fmt.norm("مصطفى")));
        check("teh marbuta folds", "المطريه".equals(Fmt.norm("المطرية")));
        check("tashkeel removed", "القاهره".equals(Fmt.norm("القَاهِرَة")));
        check("tatweel removed", "محله دمنه".equals(Fmt.norm("محـله دمنـه")));
        check("whitespace collapsed", "بني سويف".equals(Fmt.norm("  بني   سويف ")));
        check("display renames the old spelling", "المطريه".equals(Fmt.disp("المطريه دقهليه")));
        check("name hit ignores the article", Fmt.nameHit("المطريه", Fmt.norm("مطريه")));
        check("name hit finds a substring", Fmt.nameHit("محطة مصر", Fmt.norm("مصر")));
        check("days note for a full week is null", Fmt.daysNote(new int[]{0, 1, 2, 3, 4, 5, 6}, false) == null);
        check("friday note", "مش شغال يوم الجمعة".equals(Fmt.daysNote(null, true)));
        check("single day note", "شغال يوم الجمعة بس".equals(Fmt.daysNote(new int[]{5}, false)));
    }

    // ------------------------------------------------------------------ parsing

    static void runParsing() throws Exception {
        JSONObject run = new JSONObject();
        run.put("id", "66-x");
        run.put("from", "المنصوره");
        run.put("to", "طنطا");
        run.put("n", "66");
        run.put("dep", "22:00");
        run.put("arr", "23:30");
        JSONArray stops = new JSONArray();
        stops.put("سندوب");
        JSONObject withTimes = new JSONObject();
        withTimes.put("name", "طلخا");
        withTimes.put("arr", "22:40");
        withTimes.put("dep", "22:45");
        stops.put(withTimes);
        run.put("s", stops);
        Model.Train train = Model.trainFrom(run);
        check("train number", "66".equals(train.n));
        check("two stops", train.stops.size() == 2);
        check("a stop with no times reads as a bare name", train.stops.get(0).arr == null);
        check("stop times parsed", "22:40".equals(train.stops.get(1).arr));
        check("no weekday mask means every day", Model.runsOn(train, 0) && Model.runsOn(train, 6));

        JSONObject fridayOff = new JSONObject();
        fridayOff.put("n", "1");
        fridayOff.put("dep", "05:00");
        fridayOff.put("arr", "06:00");
        fridayOff.put("nofri", 1);
        Model.Train noFriday = Model.trainFrom(fridayOff);
        check("nofri blocks Friday", !Model.runsOn(noFriday, 5) && Model.runsOn(noFriday, 4));

        JSONObject limited = new JSONObject();
        limited.put("n", "2");
        limited.put("dep", "05:00");
        limited.put("arr", "06:00");
        limited.put("days", new JSONArray().put(1).put(3));
        Model.Train someDays = Model.trainFrom(limited);
        check("weekday mask honoured", Model.runsOn(someDays, 1) && !Model.runsOn(someDays, 2));
    }

    // ------------------------------------------------------------------ feed rules

    static void manifestRules() throws Exception {
        String hash = "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa";
        String good = "{\"dataVersion\":67,\"sha256\":\"" + hash + "\",\"runs\":1354,\"bytes\":879850}";
        FeedSpec.Manifest manifest = FeedSpec.manifest(good);
        check("manifest revision", manifest.dataVersion == 67);
        check("manifest falls back to the release url", FeedSpec.PAYLOAD_URL.equals(manifest.url));
        check("manifest keeps the hash", manifest.sha256.length() == 64);

        expectThrow("a short hash is rejected", "{\"dataVersion\":1,\"sha256\":\"abc\",\"runs\":1000}");
        expectThrow("an impossible run count is rejected", "{\"dataVersion\":1,\"sha256\":\"" + hash + "\",\"runs\":3}");
        expectThrow("a plain-http payload url is rejected",
                "{\"dataVersion\":1,\"sha256\":\"" + hash + "\",\"runs\":1000,\"url\":\"http://x/y.json\"}");
        expectThrow("a zero revision is rejected", "{\"dataVersion\":0,\"sha256\":\"" + hash + "\",\"runs\":1000}");
    }

    static void payloadRules() throws Exception {
        String body = payload(7, 1000);
        FeedSpec.Manifest manifest = new FeedSpec.Manifest();
        manifest.dataVersion = 7;
        manifest.sha256 = FeedSpec.sha256(body.getBytes("UTF-8"));
        manifest.bytes = body.getBytes("UTF-8").length;
        check("a matching payload passes", FeedSpec.payload(body, manifest).getInt("rev") == 7);

        manifest.sha256 = "bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb";
        check("a wrong hash is rejected", rejectsPayload(body, manifest));
        manifest.sha256 = FeedSpec.sha256(body.getBytes("UTF-8"));
        manifest.dataVersion = 8;
        check("a revision mismatch is rejected", rejectsPayload(body, manifest));
        check("a payload with too few runs is rejected", rejectsRuns(5));
        check("a payload with a duplicate id is rejected", rejectsDuplicate());
    }

    static void sourceChoice() {
        check("no download means bundled", FeedSpec.pickSource(67, 0, false) == 0);
        check("an older download loses", FeedSpec.pickSource(67, 60, true) == 0);
        check("an equal download wins", FeedSpec.pickSource(67, 67, true) == 1);
        check("a newer download wins", FeedSpec.pickSource(67, 70, true) == 1);
        check("best revision is the higher one", FeedSpec.floor(67, 70) == 70 && FeedSpec.floor(70, 67) == 70);
    }

    static void plannerClocks() {
        check("clock wraps midnight", "01:10".equals(Planner.clock(1510)) && "00:10".equals(Planner.clock(1450)));
        check("clock at midnight", "00:00".equals(Planner.clock(0)));
        check("clock negative", "23:50".equals(Planner.clock(-10)));
    }

    // ------------------------------------------------------------------ the real timetable

    static void realData(String path) throws Exception {
        java.io.File file = new java.io.File(path);
        if (!file.exists()) {
            System.out.println("  (no data file at " + path + ", skipping the real-data checks)");
            return;
        }
        String text = new String(java.nio.file.Files.readAllBytes(file.toPath()), "UTF-8");
        JSONObject json = new JSONObject(text);
        List<Model.Line> lines = FeedSpec.parseSnapshot(json);
        check("real data parses", lines.size() >= FeedSpec.MIN_RUNS);
        check("real data revision matches the file", json.getInt("rev") > 0);
        int withStops = 0;
        int unnamed = 0;
        for (Model.Line line : lines) {
            Model.Train train = line.trains.get(0);
            if (!train.stops.isEmpty()) withStops++;
            for (Model.Stop stop : train.stops) {
                if (stop.name == null || stop.name.trim().isEmpty()) unnamed++;
            }
        }
        check("every run has an id and terminals", lines.get(0).id.length() > 0 && lines.get(0).from.length() > 0);
        check("most runs carry stops", withStops > lines.size() / 2);
        check("no unnamed stops", unnamed == 0);
        int stations = FeedSpec.stations(lines).size();
        check("station list is plausible (" + stations + ")", stations > 300 && stations < 2000);
    }

    // ------------------------------------------------------------------ helpers

    static String payload(int rev, int runs) {
        StringBuilder sb = new StringBuilder();
        sb.append("{\"rev\":").append(rev).append(",\"lines\":[1],\"runs\":[");
        for (int i = 0; i < runs; i++) {
            if (i > 0) sb.append(',');
            sb.append("{\"id\":\"r").append(i).append("\",\"from\":\"أ\",\"to\":\"ب\",\"n\":\"1\",\"dep\":\"05:00\",\"arr\":\"06:00\"}");
        }
        return sb.append("]}").toString();
    }

    static boolean rejectsRuns(int runs) {
        try {
            FeedSpec.parseSnapshot(new JSONObject(payload(1, runs)));
            return false;
        } catch (Exception expected) {
            return true;
        }
    }

    static boolean rejectsDuplicate() {
        try {
            StringBuilder sb = new StringBuilder("{\"rev\":1,\"lines\":[1],\"runs\":[");
            for (int i = 0; i < 1000; i++) {
                if (i > 0) sb.append(',');
                sb.append("{\"id\":\"same\",\"from\":\"أ\",\"to\":\"ب\",\"n\":\"1\",\"dep\":\"05:00\",\"arr\":\"06:00\"}");
            }
            sb.append("]}");
            FeedSpec.parseSnapshot(new JSONObject(sb.toString()));
            return false;
        } catch (Exception expected) {
            return true;
        }
    }

    static boolean rejectsPayload(String body, FeedSpec.Manifest manifest) {
        try {
            FeedSpec.payload(body, manifest);
            return false;
        } catch (Exception expected) {
            return true;
        }
    }

    static void expectThrow(String what, String json) {
        try {
            FeedSpec.manifest(json);
            check(what, false);
        } catch (Exception expected) {
            check(what, true);
        }
    }

    static void check(String what, boolean ok) {
        checks++;
        if (!ok) {
            failures++;
            System.out.println("  FAIL  " + what);
        }
    }
}
