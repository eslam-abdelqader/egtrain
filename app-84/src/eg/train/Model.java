package eg.train;

/* loaded from: classes.dex */
final class Model {

    /* loaded from: classes.dex */
    static final class Line {
        long at;
        java.lang.String id = "";
        java.lang.String from = "";
        java.lang.String to = "";
        java.lang.String date = "";
        java.lang.String src = "bundle";
        java.util.List<Train> trains = new java.util.ArrayList<Train>();

        boolean has(eg.train.Model.Train train) {
            return false;
        }
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    /* loaded from: classes.dex */
    public static final class Stop {
        java.lang.String arr;
        java.lang.String dep;
        java.lang.String name;

        Stop(java.lang.String str, java.lang.String str2) {
            this(str, str2, null);
        }

        Stop(java.lang.String str, java.lang.String str2, java.lang.String str3) {
            this.name = str;
            this.arr = str2;
            this.dep = str3;
        }
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    /* loaded from: classes.dex */
    public static final class Train {
        int[] days;
        boolean nf;

        /* renamed from: n, reason: collision with root package name */
        java.lang.String n = "";
        java.lang.String dep = "";
        java.lang.String arr = "";
        java.util.List<Stop> stops = new java.util.ArrayList<Stop>();

        Train() {
        }
    }

    Model() {
    }

    static eg.train.Model.Line lineFrom(org.json.JSONObject jSONObject) {
        eg.train.Model.Line line = new eg.train.Model.Line();
        line.id = jSONObject.optString("id", "");
        line.from = jSONObject.optString("from", "");
        line.to = jSONObject.optString("to", "");
        line.date = jSONObject.optString("date", "");
        line.src = jSONObject.optString("src", "bundle");
        line.at = jSONObject.optLong("at", 0L);
        org.json.JSONArray optJSONArray = jSONObject.optJSONArray("trains");
        if (optJSONArray != null) {
            for (int i2 = 0; i2 < optJSONArray.length(); i2++) {
                org.json.JSONObject optJSONObject = optJSONArray.optJSONObject(i2);
                if (optJSONObject != null) {
                    line.trains.add(trainFrom(optJSONObject));
                }
            }
        }
        return line;
    }

    static org.json.JSONObject lineJson(eg.train.Model.Line line) {
        org.json.JSONObject jSONObject = new org.json.JSONObject();
        try {
            jSONObject.put("id", line.id);
            jSONObject.put("from", line.from);
            jSONObject.put("to", line.to);
            jSONObject.put("date", line.date);
            jSONObject.put("src", line.src);
            jSONObject.put("at", line.at);
            org.json.JSONArray jSONArray = new org.json.JSONArray();
            java.util.Iterator it = line.trains.iterator();
            while (it.hasNext()) {
                jSONArray.put(trainJson((eg.train.Model.Train) it.next()));
            }
            jSONObject.put("trains", jSONArray);
        } catch (java.lang.Exception unused) {
        }
        return jSONObject;
    }

    private static int[] readDays(org.json.JSONObject jSONObject) {
        org.json.JSONArray optJSONArray = jSONObject.optJSONArray("days");
        if (optJSONArray == null || optJSONArray.length() == 0) {
            return null;
        }
        int length = optJSONArray.length();
        int[] iArr = new int[length];
        int i2 = 0;
        for (int i3 = 0; i3 < optJSONArray.length(); i3++) {
            int optInt = optJSONArray.optInt(i3, -1);
            if (optInt >= 0 && optInt <= 6) {
                iArr[i2] = optInt;
                i2++;
            }
        }
        if (i2 == 0) {
            return null;
        }
        if (i2 == length) {
            return iArr;
        }
        int[] iArr2 = new int[i2];
        java.lang.System.arraycopy(iArr, 0, iArr2, 0, i2);
        return iArr2;
    }

    private static boolean readNf(org.json.JSONObject jSONObject) {
        java.lang.Object opt = jSONObject.opt("nofri");
        if (opt == null) {
            opt = jSONObject.opt("nf");
        }
        if (opt instanceof java.lang.Boolean) {
            return ((java.lang.Boolean) opt).booleanValue();
        }
        if (opt instanceof java.lang.Number) {
            return ((java.lang.Number) opt).intValue() == 1;
        }
        if (!(opt instanceof java.lang.String)) {
            return false;
        }
        java.lang.String trim = ((java.lang.String) opt).trim();
        return "1".equals(trim) || "true".equalsIgnoreCase(trim);
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static boolean runsOn(eg.train.Model.Train train, int i2) {
        return runsOn(train.days, train.nf, i2);
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static boolean runsOn(int[] iArr, boolean z2, int i2) {
        if (z2 && i2 == 5) {
            return false;
        }
        if (iArr == null) {
            return true;
        }
        for (int i3 : iArr) {
            if (i3 == i2) {
                return true;
            }
        }
        return false;
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static java.lang.String stopArr(eg.train.Model.Stop stop) {
        java.lang.String str = stop.arr;
        return (str == null || str.length() <= 0) ? stop.dep : stop.arr;
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static java.lang.String stopDep(eg.train.Model.Stop stop) {
        java.lang.String str = stop.dep;
        return (str == null || str.length() <= 0) ? stop.arr : stop.dep;
    }

    static eg.train.Model.Stop stopFrom(java.lang.Object obj) {
        if (obj instanceof java.lang.String) {
            return new eg.train.Model.Stop((java.lang.String) obj, null);
        }
        org.json.JSONObject jSONObject = (org.json.JSONObject) obj;
        java.lang.String optString = jSONObject.optString("arr", "");
        java.lang.String optString2 = jSONObject.optString("dep", "");
        java.lang.String optString3 = jSONObject.optString("name", "");
        if (optString.length() == 0) {
            optString = null;
        }
        return new eg.train.Model.Stop(optString3, optString, optString2.length() != 0 ? optString2 : null);
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static eg.train.Model.Train trainFrom(org.json.JSONObject jSONObject) {
        eg.train.Model.Train train = new eg.train.Model.Train();
        train.n = jSONObject.optString("n", "");
        train.dep = jSONObject.optString("dep", "");
        train.arr = jSONObject.optString("arr", "");
        train.nf = readNf(jSONObject);
        train.days = readDays(jSONObject);
        org.json.JSONArray optJSONArray = jSONObject.optJSONArray("s");
        if (optJSONArray != null) {
            for (int i2 = 0; i2 < optJSONArray.length(); i2++) {
                java.lang.Object opt = optJSONArray.opt(i2);
                if (opt != null && opt != org.json.JSONObject.NULL) {
                    train.stops.add(stopFrom(opt));
                }
            }
        }
        return train;
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static org.json.JSONObject trainJson(eg.train.Model.Train train) {
        org.json.JSONObject jSONObject = new org.json.JSONObject();
        try {
            jSONObject.put("n", train.n);
            jSONObject.put("dep", train.dep);
            jSONObject.put("arr", train.arr);
            jSONObject.put("nf", train.nf ? 1 : 0);
            if (train.days != null) {
                org.json.JSONArray jSONArray = new org.json.JSONArray();
                for (int i2 : train.days) {
                    jSONArray.put(i2);
                }
                jSONObject.put("days", jSONArray);
            }
            org.json.JSONArray jSONArray2 = new org.json.JSONArray();
            for (eg.train.Model.Stop stop : train.stops) {
                if (stop.arr == null && stop.dep == null) {
                    jSONArray2.put(stop.name);
                } else {
                    org.json.JSONObject jSONObject2 = new org.json.JSONObject();
                    jSONObject2.put("name", stop.name);
                    java.lang.String str = stop.arr;
                    if (str != null) {
                        jSONObject2.put("arr", str);
                    }
                    java.lang.String str2 = stop.dep;
                    if (str2 != null) {
                        jSONObject2.put("dep", str2);
                    }
                    jSONArray2.put(jSONObject2);
                }
            }
            jSONObject.put("s", jSONArray2);
        } catch (java.lang.Exception unused) {
        }
        return jSONObject;
    }
}
