package eg.train;

/* loaded from: classes.dex */
final class Planner {
    static final int MAX_DURATION = 1320;
    static final int MAX_PLAN = 2160;
    static final int MAX_RIDES = 3;
    static final int MIN_TRANSFER = 5;
    private static java.util.List<Trip> cached;
    private static java.util.List<eg.train.Model.Line> cachedInput;

    /* loaded from: classes.dex */
    static final class Leg {
        int[] days;
        boolean nf;
        java.lang.String train = "";
        java.lang.String from = "";
        java.lang.String to = "";
        java.lang.String dep = "";
        java.lang.String arr = "";

        Leg() {
        }
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    /* loaded from: classes.dex */
    public static final class Plan {
        final java.util.List<Leg> legs = new java.util.ArrayList<Leg>();

        Plan() {
        }

        int changes() {
            return this.legs.size() - 1;
        }
    }

    /* loaded from: classes.dex */
    static final class Prev {
        int alight;
        int board;
        java.lang.String key;
        int trip;

        private Prev() {
        }
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    /* loaded from: classes.dex */
    public static final class Timed {
        int[] days;
        boolean nf;

        /* renamed from: n, reason: collision with root package name */
        java.lang.String n = "";
        java.lang.String dep = "";
        java.lang.String arr = "";
        java.lang.String lineFrom = "";
        java.lang.String lineTo = "";

        Timed() {
        }
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    /* loaded from: classes.dex */
    public static final class Trip {
        int[] days;
        final java.util.List<java.lang.Integer> deps;
        java.lang.String from;
        final java.util.List<java.lang.String> keys;
        final java.util.List<java.lang.Integer> mins;
        final java.util.List<java.lang.String> names;
        boolean nf;
        java.lang.String to;
        java.lang.String train;

        private Trip() {
            this.names = new java.util.ArrayList();
            this.keys = new java.util.ArrayList();
            this.mins = new java.util.ArrayList();
            this.deps = new java.util.ArrayList();
        }
    }

    private Planner() {
    }

    private static boolean add(eg.train.Planner.Trip trip, java.lang.String str, java.lang.String str2, java.lang.String str3) {
        int hhmm = hhmm(str2);
        int hhmm2 = hhmm(str3);
        if (hhmm < 0 || hhmm2 < 0 || str == null || str.isEmpty()) {
            return false;
        }
        if (!trip.deps.isEmpty()) {
            java.util.List list = trip.deps;
            if (hhmm < ((java.lang.Integer) list.get(list.size() - 1)).intValue()) {
                hhmm += 1440;
            }
            if (hhmm2 < hhmm) {
                hhmm2 += 1440;
            }
            if (hhmm2 < hhmm || hhmm2 - ((java.lang.Integer) trip.deps.get(0)).intValue() > MAX_DURATION) {
                return false;
            }
        }
        trip.names.add(str);
        trip.keys.add(eg.train.Fmt.norm(eg.train.Fmt.disp(str)));
        trip.mins.add(java.lang.Integer.valueOf(hhmm));
        trip.deps.add(java.lang.Integer.valueOf(hhmm2));
        return true;
    }

    static java.lang.String clock(int i2) {
        int i3 = ((i2 % 1440) + 1440) % 1440;
        return eg.train.Fmt.pad(i3 / 60) + ":" + eg.train.Fmt.pad(i3 % 60);
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static java.util.List<Timed> direct(java.util.List<eg.train.Model.Line> list, java.lang.String str, java.lang.String str2, int i2, int i3) {
        return directForDay(list, str, str2, i2, i3, true);
    }

    private static java.util.List<Timed> directForDay(java.util.List<eg.train.Model.Line> list, java.lang.String str, java.lang.String str2, int i2, int i3, boolean z2) {
        int intValue;
        java.lang.String norm = eg.train.Fmt.norm(eg.train.Fmt.disp(str));
        java.lang.String norm2 = eg.train.Fmt.norm(eg.train.Fmt.disp(str2));
        java.util.ArrayList arrayList = new java.util.ArrayList();
        if (!norm.isEmpty() && !norm2.isEmpty() && !norm.equals(norm2)) {
            java.util.HashSet hashSet = new java.util.HashSet();
            for (eg.train.Planner.Trip trip : trips(list, i3)) {
                for (int i4 = 0; i4 < trip.keys.size() - 1; i4++) {
                    if (((java.lang.String) trip.keys.get(i4)).equals(norm)) {
                        int intValue2 = ((java.lang.Integer) trip.deps.get(i4)).intValue();
                        if (eg.train.Model.runsOn(trip.days, trip.nf, ((i2 + 7) - (intValue2 / 1440)) % 7) == z2) {
                            for (int i5 = i4 + 1; i5 < trip.keys.size(); i5++) {
                                if (((java.lang.String) trip.keys.get(i5)).equals(norm2) && (intValue = ((java.lang.Integer) trip.mins.get(i5)).intValue()) > intValue2) {
                                    java.lang.String clock = clock(intValue2);
                                    java.lang.String clock2 = clock(intValue);
                                    if (hashSet.add(trip.train + "|" + clock + "|" + clock2)) {
                                        eg.train.Planner.Timed timed = new eg.train.Planner.Timed();
                                        timed.n = trip.train;
                                        timed.dep = clock;
                                        timed.arr = clock2;
                                        timed.lineFrom = eg.train.Fmt.disp(trip.from);
                                        timed.lineTo = eg.train.Fmt.disp(trip.to);
                                        timed.nf = trip.nf;
                                        timed.days = trip.days;
                                        arrayList.add(timed);
                                    }
                                }
                            }
                        }
                    }
                }
            }
            java.util.Collections.sort(arrayList, new java.util.Comparator<Timed>() { // from class: eg.train.Planner.1
                @Override // java.util.Comparator
                public int compare(eg.train.Planner.Timed timed2, eg.train.Planner.Timed timed3) {
                    return eg.train.Fmt.mins(timed2.dep) - eg.train.Fmt.mins(timed3.dep);
                }
            });
        }
        return arrayList;
    }

    private static int hhmm(java.lang.String str) {
        if (str == null || str.length() != 5 || str.charAt(2) != ':') {
            return -1;
        }
        for (int i2 = 0; i2 < 5; i2++) {
            if (i2 != 2 && (str.charAt(i2) < '0' || str.charAt(i2) > '9')) {
                return -1;
            }
        }
        int parseInt = java.lang.Integer.parseInt(str.substring(0, 2));
        int parseInt2 = java.lang.Integer.parseInt(str.substring(3));
        if (parseInt >= 24 || parseInt2 >= 60) {
            return -1;
        }
        return (parseInt * 60) + parseInt2;
    }

    static java.lang.String[] next(java.util.List list, java.lang.String str, int i2, int i3, int i4) {
        int i5;
        int i6;
        int i7;
        java.lang.String norm = eg.train.Fmt.norm(eg.train.Fmt.disp(str));
        java.lang.String[] strArr = null;
        if (norm.length() == 0) {
            return null;
        }
        java.util.Iterator it = list.iterator();
        int i8 = Integer.MAX_VALUE;
        while (it.hasNext()) {
            eg.train.Model.Line line = (eg.train.Model.Line) it.next();
            for (eg.train.Model.Train train : line.trains) {
                if (eg.train.Model.runsOn(train, i3)) {
                    if (eg.train.Fmt.norm(eg.train.Fmt.disp(line.from)).equals(norm)) {
                        i6 = eg.train.Fmt.mins(train.dep);
                        i7 = i6;
                        i5 = 0;
                    } else {
                        i5 = -1;
                        i6 = 0;
                        i7 = 0;
                    }
                    for (int i9 = 0; i9 < train.stops.size() && i5 < 0; i9++) {
                        eg.train.Model.Stop stop = (eg.train.Model.Stop) train.stops.get(i9);
                        java.lang.String stopDep = eg.train.Model.stopDep(stop);
                        if (stopDep == null) {
                            stopDep = "";
                        }
                        int mins = eg.train.Fmt.mins(stopDep);
                        if (mins < i7) {
                            mins += 1440;
                        }
                        i7 = mins;
                        if (eg.train.Fmt.norm(eg.train.Fmt.disp(stop.name)).equals(norm)) {
                            i5 = i9 + 1;
                            i6 = i7;
                        }
                    }
                    if (i5 < 0) {
                        if (eg.train.Fmt.norm(eg.train.Fmt.disp(line.to)).equals(norm)) {
                            i6 = eg.train.Fmt.mins(train.arr);
                            if (i6 < i7) {
                                i6 += 1440;
                            }
                        }
                    }
                    int i10 = i6 < i2 ? i6 + 1440 : i6;
                    if (i10 < i8) {
                        strArr = new java.lang.String[]{train.n, clock(i6), line.to};
                        i8 = i10;
                    }
                }
            }
        }
        return strArr;
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static java.util.List<Timed> offDay(java.util.List<eg.train.Model.Line> list, java.lang.String str, java.lang.String str2, int i2, int i3) {
        return directForDay(list, str, str2, i2, i3, false);
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static eg.train.Planner.Plan plan(java.util.List<eg.train.Model.Line> list, java.lang.String str, java.lang.String str2, int i2, int i3, int i4) {
        java.util.List<int[]> list2;
        java.util.Iterator it;
        java.lang.Integer num;
        java.lang.String norm = eg.train.Fmt.norm(eg.train.Fmt.disp(str));
        java.lang.String norm2 = eg.train.Fmt.norm(eg.train.Fmt.disp(str2));
        if (norm.length() == 0 || norm2.length() == 0 || norm.equals(norm2)) {
            return null;
        }
        java.util.List<Trip> trips = trips(list, i4);
        java.util.HashMap hashMap = new java.util.HashMap();
        char c2 = 0;
        for (int i5 = 0; i5 < trips.size(); i5++) {
            eg.train.Planner.Trip trip = (eg.train.Planner.Trip) trips.get(i5);
            if (eg.train.Model.runsOn(trip.days, trip.nf, i3)) {
                for (int i6 = 0; i6 < trip.keys.size(); i6++) {
                    java.util.List list3 = (java.util.List) hashMap.get(trip.keys.get(i6));
                    if (list3 == null) {
                        list3 = new java.util.ArrayList();
                        hashMap.put((java.lang.String) trip.keys.get(i6), list3);
                    }
                    list3.add(new int[]{i5, i6});
                }
            }
        }
        if (!hashMap.containsKey(norm) || !hashMap.containsKey(norm2)) {
            return null;
        }
        java.util.HashMap hashMap2 = new java.util.HashMap();
        java.util.HashMap hashMap3 = new java.util.HashMap();
        java.util.HashMap hashMap4 = new java.util.HashMap();
        java.util.HashSet hashSet = new java.util.HashSet();
        hashMap2.put(norm, java.lang.Integer.valueOf(i2));
        hashMap3.put(norm, 0);
        hashSet.add(norm);
        int i7 = 1;
        int i8 = 1;
        java.util.HashMap hashMap5 = hashMap;
        while (i8 <= 3) {
            java.util.HashSet hashSet2 = new java.util.HashSet();
            java.util.Iterator it2 = hashSet.iterator();
            while (it2.hasNext()) {
                java.lang.String str3 = (java.lang.String) it2.next();
                java.lang.Integer num2 = (java.lang.Integer) hashMap2.get(str3);
                if (num2 != null && (list2 = (java.util.List) hashMap5.get(str3)) != null) {
                    hashMap5 = hashMap5;
                    for (int[] iArr : list2) {
                        eg.train.Planner.Trip trip2 = (eg.train.Planner.Trip) trips.get(iArr[c2]);
                        int i9 = iArr[i7];
                        int intValue = ((java.lang.Integer) trip2.deps.get(i9)).intValue();
                        while (intValue < num2.intValue() + (i8 > i7 ? 5 : 0)) {
                            intValue += 1440;
                        }
                        if (intValue - i2 <= MAX_PLAN) {
                            int i10 = i9 + 1;
                            hashMap5 = hashMap5;
                            while (i10 < trip2.names.size()) {
                                java.lang.String str4 = (java.lang.String) trip2.keys.get(i10);
                                java.util.HashMap hashMap6 = hashMap5;
                                int intValue2 = ((java.lang.Integer) trip2.mins.get(i10)).intValue();
                                if (intValue2 < intValue) {
                                    intValue2 += 1440;
                                }
                                int i11 = intValue;
                                if (intValue2 <= intValue) {
                                    it = it2;
                                } else {
                                    it = it2;
                                    if (intValue2 - i2 <= MAX_PLAN && ((num = (java.lang.Integer) hashMap2.get(str4)) == null || num.intValue() > intValue2)) {
                                        hashMap2.put(str4, java.lang.Integer.valueOf(intValue2));
                                        hashMap3.put(str4, java.lang.Integer.valueOf(i8));
                                        eg.train.Planner.Prev prev = new eg.train.Planner.Prev();
                                        prev.key = str3;
                                        prev.trip = iArr[0];
                                        prev.board = i9;
                                        prev.alight = i10;
                                        hashMap4.put(str4, prev);
                                        hashSet2.add(str4);
                                    }
                                }
                                i10++;
                                hashMap5 = hashMap6;
                                intValue = i11;
                                it2 = it;
                            }
                        }
                        c2 = 0;
                        i7 = 1;
                        hashMap5 = hashMap5;
                    }
                }
            }
            java.util.HashMap hashMap7 = hashMap5;
            if (hashSet2.isEmpty() || (hashMap2.containsKey(norm2) && !hashSet2.contains(norm2) && i8 >= 3)) {
                break;
            }
            i8++;
            hashSet = hashSet2;
            hashMap5 = hashMap7;
            c2 = 0;
            i7 = 1;
        }
        if (!hashMap2.containsKey(norm2)) {
            return null;
        }
        eg.train.Planner.Plan plan = new eg.train.Planner.Plan();
        int i12 = 0;
        java.lang.String str5 = norm2;
        while (!str5.equals(norm)) {
            int i13 = i12 + 1;
            if (i12 >= 5) {
                break;
            }
            eg.train.Planner.Prev prev2 = (eg.train.Planner.Prev) hashMap4.get(str5);
            if (prev2 == null) {
                return null;
            }
            eg.train.Planner.Trip trip3 = (eg.train.Planner.Trip) trips.get(prev2.trip);
            eg.train.Planner.Leg leg = new eg.train.Planner.Leg();
            leg.train = trip3.train;
            leg.days = trip3.days;
            leg.nf = trip3.nf;
            leg.from = eg.train.Fmt.disp((java.lang.String) trip3.names.get(prev2.board));
            leg.to = eg.train.Fmt.disp((java.lang.String) trip3.names.get(prev2.alight));
            leg.dep = clock(((java.lang.Integer) trip3.deps.get(prev2.board)).intValue());
            leg.arr = clock(((java.lang.Integer) trip3.mins.get(prev2.alight)).intValue());
            plan.legs.add(0, leg);
            i12 = i13;
            str5 = prev2.key;
        }
        if (plan.legs.isEmpty()) {
            return null;
        }
        java.util.ArrayList arrayList = new java.util.ArrayList();
        for (eg.train.Planner.Leg leg2 : plan.legs) {
            eg.train.Planner.Leg leg3 = arrayList.isEmpty() ? null : (eg.train.Planner.Leg) arrayList.get(arrayList.size() - 1);
            if (leg3 == null || !leg3.train.equals(leg2.train)) {
                arrayList.add(leg2);
            } else {
                leg3.to = leg2.to;
                leg3.arr = leg2.arr;
            }
        }
        plan.legs.clear();
        plan.legs.addAll(arrayList);
        return plan;
    }

    private static java.lang.String[] seqBetween(eg.train.Model.Line line, eg.train.Model.Train train, java.lang.String str, java.lang.String str2) {
        java.lang.String str3;
        java.lang.String stopArr;
        java.lang.String str4 = eg.train.Fmt.norm(eg.train.Fmt.disp(line.from)).equals(str) ? train.dep : null;
        for (eg.train.Model.Stop stop : train.stops) {
            java.lang.String str5 = stop.name;
            if (str5 != null) {
                java.lang.String norm = eg.train.Fmt.norm(eg.train.Fmt.disp(str5));
                if (str4 == null) {
                    if (norm.equals(str)) {
                        str4 = eg.train.Model.stopDep(stop);
                    }
                } else if (norm.equals(str2) && (stopArr = eg.train.Model.stopArr(stop)) != null && stopArr.length() > 0) {
                    return new java.lang.String[]{str4, stopArr};
                }
            }
        }
        if (str4 == null || !eg.train.Fmt.norm(eg.train.Fmt.disp(line.to)).equals(str2) || (str3 = train.arr) == null || str3.length() <= 0) {
            return null;
        }
        return new java.lang.String[]{str4, train.arr};
    }

    private static eg.train.Planner.Trip toTrip(eg.train.Model.Line line, eg.train.Model.Train train) {
        eg.train.Planner.Trip trip = new eg.train.Planner.Trip();
        trip.train = train.n;
        java.lang.String str = line.from;
        trip.from = str;
        trip.to = line.to;
        trip.nf = train.nf;
        trip.days = train.days;
        java.lang.String str2 = train.dep;
        if (!add(trip, str, str2, str2)) {
            return null;
        }
        for (eg.train.Model.Stop stop : train.stops) {
            if (!add(trip, stop.name, eg.train.Model.stopArr(stop), eg.train.Model.stopDep(stop))) {
                return null;
            }
        }
        java.lang.String str3 = line.to;
        java.lang.String str4 = train.arr;
        if (add(trip, str3, str4, str4)) {
            if (((java.lang.Integer) trip.mins.get(trip.mins.size() - 1)).intValue() > ((java.lang.Integer) trip.deps.get(0)).intValue()) {
                return trip;
            }
        }
        return null;
    }

    private static java.util.List<Trip> trips(java.util.List<eg.train.Model.Line> list) {
        java.util.ArrayList arrayList = new java.util.ArrayList();
        java.util.Iterator it = list.iterator();
        while (it.hasNext()) {
            eg.train.Model.Line line = (eg.train.Model.Line) it.next();
            java.util.Iterator it2 = line.trains.iterator();
            while (it2.hasNext()) {
                eg.train.Planner.Trip trip = toTrip(line, (eg.train.Model.Train) it2.next());
                if (trip != null) {
                    arrayList.add(trip);
                }
            }
        }
        return arrayList;
    }

    private static synchronized java.util.List<Trip> trips(java.util.List<eg.train.Model.Line> list, int i2) {
        synchronized (eg.train.Planner.class) {
            java.util.List list2 = cached;
            if (list2 != null && list == cachedInput) {
                return list2;
            }
            java.util.List<Trip> trips = trips(list);
            cached = trips;
            cachedInput = list;
            return trips;
        }
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static int untimedCount(java.util.List list, java.lang.String str, java.lang.String str2, int i2) {
        java.lang.String norm = eg.train.Fmt.norm(eg.train.Fmt.disp(str));
        java.lang.String norm2 = eg.train.Fmt.norm(eg.train.Fmt.disp(str2));
        int i3 = 0;
        if (norm.length() != 0 && norm2.length() != 0 && !norm.equals(norm2)) {
            java.util.HashSet hashSet = new java.util.HashSet();
            java.util.Iterator it = list.iterator();
            while (it.hasNext()) {
                eg.train.Model.Line line = (eg.train.Model.Line) it.next();
                for (eg.train.Model.Train train : line.trains) {
                    if (seqBetween(line, train, norm, norm2) == null) {
                        boolean equals = eg.train.Fmt.norm(eg.train.Fmt.disp(line.from)).equals(norm);
                        boolean equals2 = eg.train.Fmt.norm(eg.train.Fmt.disp(line.to)).equals(norm2);
                        if (!equals) {
                            java.util.Iterator it2 = train.stops.iterator();
                            while (true) {
                                if (!it2.hasNext()) {
                                    break;
                                }
                                java.lang.String str3 = ((eg.train.Model.Stop) it2.next()).name;
                                if (str3 != null && eg.train.Fmt.norm(eg.train.Fmt.disp(str3)).equals(norm)) {
                                    equals = true;
                                    break;
                                }
                            }
                        }
                        if (!equals2) {
                            java.util.Iterator it3 = train.stops.iterator();
                            while (true) {
                                if (!it3.hasNext()) {
                                    break;
                                }
                                java.lang.String str4 = ((eg.train.Model.Stop) it3.next()).name;
                                if (str4 != null && eg.train.Fmt.norm(eg.train.Fmt.disp(str4)).equals(norm2)) {
                                    equals2 = true;
                                    break;
                                }
                            }
                        }
                        if (equals && equals2 && hashSet.add(train.n)) {
                            i3++;
                        }
                    }
                }
            }
        }
        return i3;
    }

    static boolean validRun(eg.train.Model.Line line, eg.train.Model.Train train) {
        return toTrip(line, train) != null;
    }
}
