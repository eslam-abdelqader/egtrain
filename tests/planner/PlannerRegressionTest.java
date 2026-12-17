package eg.train;

import java.util.ArrayList;
import java.util.List;

/**
 * Regression test for station-to-station search across two different lines, with the transfer that
 * runs past midnight.
 *
 * The timetable is a fixed fixture written out below, not the live feed: the feed changes every day
 * and a test that reads it fails for reasons that are not regressions. The fixture is the trip the
 * user photographed on his own phone: المنصوره ← اسوان in three trains with two changes, the second
 * train crossing midnight, and the five-minute connection in الأقصر.
 *
 * Run it with tests/run-tests.sh, or on its own: java eg.train.PlannerRegressionTest
 */
public final class PlannerRegressionTest {

    static int failures = 0;
    static int checks = 0;

    public static void main(String[] args) {
        forwardThreeTrainsAcrossMidnight();
        reverseDirectionStillPlans();
        noDepartureFromBehind();
        if (failures > 0) {
            System.out.println("FAILED " + failures + " of " + checks + " checks");
            System.exit(1);
        }
        System.out.println("PASSED all " + checks + " checks");
    }

    // ---------------------------------------------------------------- the trip

    static void forwardThreeTrainsAcrossMidnight() {
        List<Model.Line> lines = fixture();
        // 21:00 on a Friday. 66 leaves المنصوره at 22:00 that night.
        Planner.Plan plan = Planner.plan(lines, "المنصوره", "اسوان", 21 * 60, 5, 1);

        if (!check("plan exists المنصوره -> اسوان", plan != null)) { return; }
        check("three trains", plan.legs.size() == 3);
        check("two changes", plan.changes() == 2);

        expectLeg(plan, 0, "66", "المنصوره", "طنطا", "22:00", "23:30");
        expectLeg(plan, 1, "934", "طنطا", "الاقصر", "23:48", "11:00");
        expectLeg(plan, 2, "1010", "الاقصر", "اسوان", "11:05", "14:20");

        // The 934 leg leaves at 23:48 and arrives at 11:00: the arrival clock is smaller than the
        // departure clock, so the plan is only right if the ride crossed midnight.
        Planner.Leg crossing = plan.legs.get(1);
        int dep = minutes(crossing.dep);
        int arr = minutes(crossing.arr);
        check("934 arrives on a smaller clock than it leaves (crosses midnight)", arr < dep);
        check("934 ride is 11h12m, not a negative hop", arr + 1440 - dep == 11 * 60 + 12);

        // The connection in الأقصر is exactly the minimum transfer: the plan must still be offered.
        int gap = minutes(plan.legs.get(2).dep) - minutes(plan.legs.get(1).arr);
        check("5-minute transfer in الأقصر is accepted", gap == Planner.MIN_TRANSFER);
    }

    static void reverseDirectionStillPlans() {
        List<Model.Line> lines = fixture();
        Planner.Plan plan = Planner.plan(lines, "اسوان", "المنصوره", 10 * 60, 5, 1);

        if (!check("plan exists اسوان -> المنصوره", plan != null)) { return; }
        check("reverse: three trains", plan.legs.size() == 3);
        expectLeg(plan, 0, "3007", "اسوان", "القاهره", "10:00", "22:35");
        expectLeg(plan, 1, "925", "القاهره", "طنطا", "22:40", "23:55");
        expectLeg(plan, 2, "47", "طنطا", "المنصوره", "04:45", "06:15");
    }

    /**
     * At 21:00 the only train out of اسوان in this fixture left at 10:00. The search must not hand
     * back a plan whose first leg is a train that already went: that is exactly what the midnight
     * wrap bug did, and it is how a whole direction looked broken on the phone.
     *
     * If overnight search is ever added on purpose (offering tomorrow's first train), this
     * expectation changes with it — deliberately, not by accident.
     */
    static void noDepartureFromBehind() {
        List<Model.Line> lines = fixture();
        Planner.Plan plan = Planner.plan(lines, "اسوان", "المنصوره", 21 * 60, 5, 1);
        check("no plan from اسوان at 21:00 (its train left at 10:00)", plan == null);
    }

    // ---------------------------------------------------------------- helpers

    static void expectLeg(Planner.Plan plan, int i, String train, String from, String to, String dep, String arr) {
        if (plan.legs.size() <= i) {
            check("leg " + i + " exists", false);
            return;
        }
        Planner.Leg l = plan.legs.get(i);
        check("leg " + i + " train " + train, train.equals(l.train));
        check("leg " + i + " from " + from, from.equals(l.from));
        check("leg " + i + " to " + to, to.equals(l.to));
        check("leg " + i + " departs " + dep, dep.equals(l.dep));
        check("leg " + i + " arrives " + arr, arr.equals(l.arr));
    }

    static boolean check(String what, boolean ok) {
        checks++;
        if (!ok) {
            failures++;
            System.out.println("  FAIL  " + what);
        }
        return ok;
    }

    static int minutes(String hhmm) {
        int c = hhmm.indexOf(':');
        return Integer.parseInt(hhmm.substring(0, c)) * 60 + Integer.parseInt(hhmm.substring(c + 1));
    }

    /** The fixed timetable. Nothing here is read from the feed or the network. */
    static List<Model.Line> fixture() {
        List<Model.Line> lines = new ArrayList<Model.Line>();
        lines.add(run("66-635", "66", "المنصوره", "طنطا", "22:00", "23:30"));
        lines.add(run("934-x323", "934", "طنطا", "الاقصر", "23:48", "11:00"));
        lines.add(run("1010-x15", "1010", "الاقصر", "اسوان", "11:05", "14:20"));
        lines.add(run("3007-x1", "3007", "اسوان", "القاهره", "10:00", "22:35"));
        lines.add(run("925-x1", "925", "القاهره", "طنطا", "22:40", "23:55"));
        lines.add(run("47-x1", "47", "طنطا", "المنصوره", "04:45", "06:15"));
        return lines;
    }

    static Model.Line run(String id, String train, String from, String to, String dep, String arr) {
        Model.Line l = new Model.Line();
        l.id = id;
        l.from = from;
        l.to = to;
        l.src = "fixture";
        Model.Train t = new Model.Train();
        t.n = train;
        t.dep = dep;
        t.arr = arr;
        l.trains.add(t);
        return l;
    }
}
