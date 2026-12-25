package eg.train;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Station-to-station routing over the timetable.
 *
 * Two questions are answered here:
 *
 * <ul>
 *   <li>{@link #direct} — trains that run from A to B without changing, with real clock
 *       times at both ends. This is what the search list and the widget show.</li>
 *   <li>{@link #plan} — when nothing runs direct, the fastest itinerary with up to
 *       {@value #MAX_RIDES} trains and a minimum connection of {@value #MIN_TRANSFER}
 *       minutes. Labels are "earliest arrival so far at this station"; the search runs in
 *       up to three rounds (one per train) and is bounded by {@value #MAX_PLAN} minutes.</li>
 * </ul>
 *
 * Everything is computed on minutes from midnight, and a run that passes midnight keeps
 * counting upwards (a stop at 01:10 on the next day is 1510, not 70). That is what makes
 * the overnight connections come out right.
 */
final class Planner {

    /** A single ride may not take longer than this (22 h) — longer means bad data. */
    static final int MAX_DURATION = 1320;
    /** The whole itinerary may not extend further than this from the requested time (36 h). */
    static final int MAX_PLAN = 2160;
    static final int MAX_RIDES = 3;
    static final int MIN_TRANSFER = 5;

    private Planner() {
    }

    /** A train from A to B as the search list shows it. */
    static final class Timed {
        String n = "";
        String dep = "";
        String arr = "";
        String lineFrom = "";
        String lineTo = "";
        int[] days;
        boolean nf;
    }

    /** One train of a multi-train itinerary. */
    static final class Leg {
        String train = "";
        String from = "";
        String to = "";
        String dep = "";
        String arr = "";
        int[] days;
        boolean nf;
    }

    /** An itinerary of one or more legs, in travel order. */
    static final class Plan {
        final List<Leg> legs = new ArrayList<Leg>();

        int changes() {
            return legs.size() - 1;
        }
    }

    /**
     * A train expanded into a walkable sequence of stations, with minutes-from-midnight for
     * arrival and departure at each one. Built once per data revision and cached.
     */
    private static final class Ride {
        String train;
        String from;
        String to;
        int[] days;
        boolean nf;
        final List<String> names = new ArrayList<String>();
        final List<String> keys = new ArrayList<String>();
        final List<Integer> mins = new ArrayList<Integer>();
        final List<Integer> deps = new ArrayList<Integer>();
    }

    /** Back-pointer used to rebuild a plan once the search has settled. */
    private static final class Step {
        String key;
        int ride;
        int board;
        int alight;
    }

    private static List<Ride> cachedRides;
    private static List<Model.Line> cachedSource;

    // ------------------------------------------------------------------ public API

    /** Trains from {@code from} to {@code to} that actually run on {@code dayIndex}. */
    static List<Timed> direct(List<Model.Line> lines, String from, String to, int dayIndex, int stamp) {
        return scan(lines, from, to, dayIndex, stamp, true);
    }

    /** Trains that cover the pair on some other day — shown as "on these days only". */
    static List<Timed> offDay(List<Model.Line> lines, String from, String to, int dayIndex, int stamp) {
        return scan(lines, from, to, dayIndex, stamp, false);
    }

    /**
     * The day's list as one sequence: trains that run today and trains that do not, in clock
     * order together. A train that is off today keeps its place in the day — it does not drop to
     * the end of the list, where it reads as a train after midnight.
     */
    static List<Timed> dayList(List<Timed> running, List<Timed> offDay) {
        List<Timed> all = new ArrayList<Timed>(running.size() + offDay.size());
        all.addAll(running);
        all.addAll(offDay);
        Collections.sort(all, new Comparator<Timed>() {
            @Override
            public int compare(Timed a, Timed b) {
                return Fmt.mins(a.dep) - Fmt.mins(b.dep);
            }
        });
        return all;
    }

    /**
     * Fastest itinerary with changes, or null when there is none.
     *
     * @param nowMinutes minutes since midnight right now
     * @param dayIndex   Calendar day of week minus one
     */
    static Plan plan(List<Model.Line> lines, String from, String to, int nowMinutes, int dayIndex, int stamp) {
        String fromKey = Fmt.norm(Fmt.disp(from));
        String toKey = Fmt.norm(Fmt.disp(to));
        if (fromKey.length() == 0 || toKey.length() == 0 || fromKey.equals(toKey)) return null;

        List<Ride> rides = ridesFor(lines, stamp);
        Map<String, List<int[]>> boardings = new HashMap<String, List<int[]>>();
        for (int r = 0; r < rides.size(); r++) {
            Ride ride = rides.get(r);
            if (!Model.runsOn(ride.days, ride.nf, dayIndex)) continue;
            for (int i = 0; i < ride.keys.size(); i++) {
                String key = ride.keys.get(i);
                List<int[]> list = boardings.get(key);
                if (list == null) {
                    list = new ArrayList<int[]>();
                    boardings.put(key, list);
                }
                list.add(new int[]{r, i});
            }
        }
        if (!boardings.containsKey(fromKey) || !boardings.containsKey(toKey)) return null;

        Map<String, Integer> bestArrival = new HashMap<String, Integer>();
        Map<String, Step> cameFrom = new HashMap<String, Step>();
        Set<String> frontier = new HashSet<String>();
        bestArrival.put(fromKey, Integer.valueOf(nowMinutes));
        frontier.add(fromKey);

        for (int round = 1; round <= MAX_RIDES; round++) {
            Set<String> next = new HashSet<String>();
            for (String station : frontier) {
                Integer arrival = bestArrival.get(station);
                List<int[]> boardingsHere = boardings.get(station);
                if (arrival == null || boardingsHere == null) continue;
                for (int[] at : boardingsHere) {
                    Ride ride = rides.get(at[0]);
                    int board = at[1];
                    int departure = ride.deps.get(board).intValue();
                    int earliest = arrival.intValue() + (round > 1 ? MIN_TRANSFER : 0);
                    while (departure < earliest) departure += 1440;
                    if (departure - nowMinutes > MAX_PLAN) continue;
                    for (int alight = board + 1; alight < ride.names.size(); alight++) {
                        int arrive = ride.mins.get(alight).intValue();
                        if (arrive < departure) arrive += 1440;
                        if (arrive <= departure || arrive - nowMinutes > MAX_PLAN) continue;
                        String key = ride.keys.get(alight);
                        Integer known = bestArrival.get(key);
                        if (known != null && known.intValue() <= arrive) continue;
                        bestArrival.put(key, Integer.valueOf(arrive));
                        Step step = new Step();
                        step.key = station;
                        step.ride = at[0];
                        step.board = board;
                        step.alight = alight;
                        cameFrom.put(key, step);
                        next.add(key);
                    }
                }
            }
            if (next.isEmpty()) break;
            if (bestArrival.containsKey(toKey) && !next.contains(toKey) && round >= MAX_RIDES) break;
            frontier = next;
        }
        if (!bestArrival.containsKey(toKey)) return null;

        Plan plan = new Plan();
        String cursor = toKey;
        int hops = 0;
        while (!cursor.equals(fromKey)) {
            if (hops++ >= 5) return null;
            Step step = cameFrom.get(cursor);
            if (step == null) return null;
            Ride ride = rides.get(step.ride);
            Leg leg = new Leg();
            leg.train = ride.train;
            leg.days = ride.days;
            leg.nf = ride.nf;
            leg.from = Fmt.disp(ride.names.get(step.board));
            leg.to = Fmt.disp(ride.names.get(step.alight));
            leg.dep = clock(ride.deps.get(step.board).intValue());
            leg.arr = clock(ride.mins.get(step.alight).intValue());
            plan.legs.add(0, leg);
            cursor = step.key;
        }
        if (plan.legs.isEmpty()) return null;

        // The search may board the same train twice across rounds; fold those together.
        List<Leg> merged = new ArrayList<Leg>();
        for (Leg leg : plan.legs) {
            Leg last = merged.isEmpty() ? null : merged.get(merged.size() - 1);
            if (last != null && last.train.equals(leg.train)) {
                last.to = leg.to;
                last.arr = leg.arr;
            } else {
                merged.add(leg);
            }
        }
        plan.legs.clear();
        plan.legs.addAll(merged);
        return plan;
    }

    /** How many trains pass both stations but have no usable times for the pair. */
    static int untimedCount(List<Model.Line> lines, String from, String to, int stamp) {
        String fromKey = Fmt.norm(Fmt.disp(from));
        String toKey = Fmt.norm(Fmt.disp(to));
        if (fromKey.length() == 0 || toKey.length() == 0 || fromKey.equals(toKey)) return 0;
        Set<String> counted = new HashSet<String>();
        int total = 0;
        for (Model.Line line : lines) {
            for (Model.Train train : line.trains) {
                if (seqBetween(line, train, fromKey, toKey) != null) continue;
                boolean boardsHere = Fmt.norm(Fmt.disp(line.from)).equals(fromKey) || visits(train, fromKey);
                boolean alightsHere = Fmt.norm(Fmt.disp(line.to)).equals(toKey) || visits(train, toKey);
                if (boardsHere && alightsHere && counted.add(train.n)) total++;
            }
        }
        return total;
    }

    // ------------------------------------------------------------------ scanning

    private static List<Timed> scan(List<Model.Line> lines, String from, String to, int dayIndex,
                                    int stamp, boolean runningNow) {
        String fromKey = Fmt.norm(Fmt.disp(from));
        String toKey = Fmt.norm(Fmt.disp(to));
        List<Timed> out = new ArrayList<Timed>();
        if (fromKey.length() == 0 || toKey.length() == 0 || fromKey.equals(toKey)) return out;
        Set<String> seen = new HashSet<String>();
        for (Ride ride : ridesFor(lines, stamp)) {
            for (int i = 0; i < ride.keys.size() - 1; i++) {
                if (!ride.keys.get(i).equals(fromKey)) continue;
                int departure = ride.deps.get(i).intValue();
                // A run whose stops pass midnight starts on an earlier day.
                int runsToday = Model.runsOn(ride.days, ride.nf, ((dayIndex + 7) - (departure / 1440)) % 7) ? 1 : 0;
                if ((runsToday == 1) != runningNow) continue;
                for (int j = i + 1; j < ride.keys.size(); j++) {
                    if (!ride.keys.get(j).equals(toKey)) continue;
                    int arrival = ride.mins.get(j).intValue();
                    if (arrival <= departure) continue;
                    String depClock = clock(departure);
                    String arrClock = clock(arrival);
                    if (!seen.add(ride.train + "|" + depClock + "|" + arrClock)) continue;
                    Timed timed = new Timed();
                    timed.n = ride.train;
                    timed.dep = depClock;
                    timed.arr = arrClock;
                    timed.lineFrom = Fmt.disp(ride.from);
                    timed.lineTo = Fmt.disp(ride.to);
                    timed.nf = ride.nf;
                    timed.days = ride.days;
                    out.add(timed);
                }
            }
        }
        Collections.sort(out, new Comparator<Timed>() {
            @Override
            public int compare(Timed a, Timed b) {
                return Fmt.mins(a.dep) - Fmt.mins(b.dep);
            }
        });
        return out;
    }

    // ------------------------------------------------------------------ ride construction

    private static synchronized List<Ride> ridesFor(List<Model.Line> lines, int stamp) {
        if (cachedRides != null && lines == cachedSource) return cachedRides;
        List<Ride> built = new ArrayList<Ride>();
        for (Model.Line line : lines) {
            for (Model.Train train : line.trains) {
                Ride ride = toRide(line, train);
                if (ride != null) built.add(ride);
            }
        }
        cachedRides = built;
        cachedSource = lines;
        return built;
    }

    private static Ride toRide(Model.Line line, Model.Train train) {
        Ride ride = new Ride();
        ride.train = train.n;
        ride.from = line.from;
        ride.to = line.to;
        ride.nf = train.nf;
        ride.days = train.days;
        if (!add(ride, line.from, train.dep, train.dep)) return null;
        for (Model.Stop stop : train.stops) {
            if (!add(ride, stop.name, Model.stopArr(stop), Model.stopDep(stop))) return null;
        }
        if (!add(ride, line.to, train.arr, train.arr)) return null;
        // A run has to move forward: arrival after departure, or it is not usable.
        return ride.mins.get(ride.mins.size() - 1).intValue() > ride.deps.get(0).intValue() ? ride : null;
    }

    private static boolean add(Ride ride, String name, String arr, String dep) {
        int arrive = hhmm(arr);
        int depart = hhmm(dep);
        if (arrive < 0 || depart < 0 || name == null || name.isEmpty()) return false;
        if (!ride.deps.isEmpty()) {
            int previousDeparture = ride.deps.get(ride.deps.size() - 1).intValue();
            if (arrive < previousDeparture) arrive += 1440;
            if (depart < arrive) depart += 1440;
            if (depart < arrive || depart - ride.deps.get(0).intValue() > MAX_DURATION) return false;
        }
        ride.names.add(name);
        ride.keys.add(Fmt.norm(Fmt.disp(name)));
        ride.mins.add(Integer.valueOf(arrive));
        ride.deps.add(Integer.valueOf(depart));
        return true;
    }

    /** Departure and arrival clock strings for a pair on one train, or null. */
    private static String[] seqBetween(Model.Line line, Model.Train train, String fromKey, String toKey) {
        String departure = Fmt.norm(Fmt.disp(line.from)).equals(fromKey) ? train.dep : null;
        for (Model.Stop stop : train.stops) {
            String name = stop.name;
            if (name == null) continue;
            String key = Fmt.norm(Fmt.disp(name));
            if (departure == null) {
                if (key.equals(fromKey)) departure = Model.stopDep(stop);
            } else if (key.equals(toKey)) {
                String arrival = Model.stopArr(stop);
                if (arrival != null && arrival.length() > 0) return new String[]{departure, arrival};
            }
        }
        if (departure == null || !Fmt.norm(Fmt.disp(line.to)).equals(toKey)) return null;
        String arrival = train.arr;
        return (arrival == null || arrival.length() == 0) ? null : new String[]{departure, arrival};
    }

    private static boolean visits(Model.Train train, String key) {
        for (Model.Stop stop : train.stops) {
            String name = stop.name;
            if (name != null && Fmt.norm(Fmt.disp(name)).equals(key)) return true;
        }
        return false;
    }

    private static int hhmm(String clock) {
        if (clock == null || clock.length() != 5 || clock.charAt(2) != ':') return -1;
        for (int i = 0; i < 5; i++) {
            if (i == 2) continue;
            char c = clock.charAt(i);
            if (c < '0' || c > '9') return -1;
        }
        int hour = Integer.parseInt(clock.substring(0, 2));
        int minute = Integer.parseInt(clock.substring(3));
        if (hour >= 24 || minute >= 60) return -1;
        return hour * 60 + minute;
    }

    /** Minutes from midnight back to "HH:MM", wrapping a trip that ran past midnight. */
    static String clock(int minutes) {
        int m = ((minutes % 1440) + 1440) % 1440;
        return Fmt.pad(m / 60) + ":" + Fmt.pad(m % 60);
    }
}
