package eg.train;

/* JADX INFO: Access modifiers changed from: package-private */
/* loaded from: classes.dex */
public final class Store {
    static final java.lang.String FEED_URL = "https://github.com/eslam-abdelqader/egtrain/releases/download/data/data.json";

    /* renamed from: c, reason: collision with root package name */
    final android.content.Context c;
    private volatile int embeddedRev;
    volatile boolean holdApply;
    private volatile int revision;
    volatile java.util.List<eg.train.Model.Line> lines = new java.util.ArrayList<eg.train.Model.Line>();
    volatile java.util.List<java.lang.String> stations = new java.util.ArrayList<java.lang.String>();
    final java.util.Map<java.lang.String, double[]> coords = new java.util.HashMap<java.lang.String, double[]>();
    private volatile int stamp = 1;

    /* JADX INFO: Access modifiers changed from: package-private */
    public Store(android.content.Context context) {
        this.c = context;
    }

    private static int changedRuns(java.util.List<eg.train.Model.Line> list, java.util.List<eg.train.Model.Line> list2) {
        java.util.HashMap hashMap = new java.util.HashMap();
        java.util.Iterator it = list.iterator();
        while (it.hasNext()) {
            eg.train.Model.Line line = (eg.train.Model.Line) it.next();
            hashMap.put(line.id, runSignature(line));
        }
        java.util.Iterator it2 = list2.iterator();
        int i2 = 0;
        while (it2.hasNext()) {
            eg.train.Model.Line line2 = (eg.train.Model.Line) it2.next();
            if (!runSignature(line2).equals(hashMap.remove(line2.id))) {
                i2++;
            }
        }
        return hashMap.size() + i2;
    }

    private java.io.File file() {
        return new java.io.File(this.c.getFilesDir(), "egt_data.json");
    }

    static eg.train.Model.Line findIn(java.util.List<eg.train.Model.Line> list, java.lang.String str, java.lang.String str2) {
        java.util.Iterator it = list.iterator();
        while (it.hasNext()) {
            eg.train.Model.Line line = (eg.train.Model.Line) it.next();
            if (eg.train.Fmt.norm(line.from).equals(eg.train.Fmt.norm(str)) && eg.train.Fmt.norm(line.to).equals(eg.train.Fmt.norm(str2))) {
                return line;
            }
        }
        return null;
    }

    private void loadCoords() {
        try {
            org.json.JSONObject jSONObject = new org.json.JSONObject(readAsset("coords.json"));
            java.util.Iterator<java.lang.String> keys = jSONObject.keys();
            while (keys.hasNext()) {
                java.lang.String next = keys.next();
                org.json.JSONArray jSONArray = jSONObject.getJSONArray(next);
                this.coords.put(next, new double[]{jSONArray.getDouble(0), jSONArray.getDouble(1), jSONArray.optDouble(2, 0.0d)});
            }
        } catch (java.lang.Throwable unused) {
        }
    }

    static boolean newer(int i2, int i3) {
        return i3 > i2;
    }

    static java.util.List<eg.train.Model.Line> parseSnapshot(org.json.JSONObject jSONObject) throws java.lang.Exception {
        return eg.train.Feed.parseSnapshot(jSONObject);
    }

    private android.content.SharedPreferences prefs() {
        return this.c.getSharedPreferences("egt_ui", 0);
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static byte[] readAll(java.io.InputStream inputStream) throws java.lang.Exception {
        java.io.ByteArrayOutputStream byteArrayOutputStream = new java.io.ByteArrayOutputStream(65536);
        byte[] bArr = new byte[16384];
        while (true) {
            int read = inputStream.read(bArr);
            if (read <= 0) {
                inputStream.close();
                return byteArrayOutputStream.toByteArray();
            }
            byteArrayOutputStream.write(bArr, 0, read);
        }
    }

    static java.lang.String readFile(java.io.File file) throws java.lang.Exception {
        return new java.lang.String(readAll(new java.io.FileInputStream(file)), "UTF-8");
    }

    private static java.lang.String runSignature(eg.train.Model.Line line) {
        return line.from + "\n" + line.to + "\n" + eg.train.Model.trainJson((eg.train.Model.Train) line.trains.get(0));
    }

    static java.util.List<java.lang.String> stationsIn(java.util.List list) {
        java.util.TreeSet treeSet = new java.util.TreeSet();
        java.util.Iterator it = list.iterator();
        while (it.hasNext()) {
            eg.train.Model.Line line = (eg.train.Model.Line) it.next();
            treeSet.add(line.from);
            treeSet.add(line.to);
            java.util.Iterator it2 = line.trains.iterator();
            while (it2.hasNext()) {
                for (java.lang.Object o2 : ((eg.train.Model.Train) it2.next()).stops) {
                    eg.train.Model.Stop stop = (eg.train.Model.Stop) o2;
                    java.lang.String str = stop.name;
                    if (str != null && !str.isEmpty()) {
                        treeSet.add(stop.name);
                    }
                }
            }
        }
        return new java.util.ArrayList(treeSet);
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public synchronized int[] applyFeed(java.lang.String str, eg.train.Feed.Manifest manifest) throws java.lang.Exception {
        org.json.JSONObject jSONObject = manifest == null ? new org.json.JSONObject(str) : eg.train.Feed.payload(str, manifest);
        int i2 = jSONObject.getInt("rev");
        if (!newer(this.revision, i2)) {
            return new int[]{0, 0};
        }
        java.util.List<eg.train.Model.Line> parseSnapshot = parseSnapshot(jSONObject);
        int length = jSONObject.getJSONArray("lines").length();
        java.util.List<java.lang.String> stationsIn = stationsIn(parseSnapshot);
        int changedRuns = changedRuns(this.lines, parseSnapshot);
        android.util.AtomicFile atomicFile = new android.util.AtomicFile(file());
        java.io.FileOutputStream startWrite = atomicFile.startWrite();
        try {
            startWrite.write(str.getBytes("UTF-8"));
            atomicFile.finishWrite(startWrite);
            if (this.holdApply) {
                return new int[]{0, 0};
            }
            this.stations = stationsIn;
            this.lines = parseSnapshot;
            this.revision = i2;
            this.stamp++;
            return new int[]{length, changedRuns};
        } catch (java.lang.Exception e2) {
            atomicFile.failWrite(startWrite);
            throw e2;
        }
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public int bestRev() {
        return eg.train.Feed.floor(this.embeddedRev, this.revision);
    }

    eg.train.Model.Line byId(java.lang.String str) {
        for (java.lang.Object o2 : this.lines) {
            eg.train.Model.Line line = (eg.train.Model.Line) o2;
            if (line.id.equals(str)) {
                return line;
            }
        }
        return null;
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public double[] coord(java.lang.String str) {
        return (double[]) this.coords.get(eg.train.Fmt.disp(str));
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public int dataStamp() {
        return this.stamp;
    }

    int embeddedRev() {
        return this.embeddedRev;
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public long feedCheckedAt() {
        return prefs().getLong("feedCheck", 0L);
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public void feedCheckedAt(long j2) {
        prefs().edit().putLong("feedCheck", j2).apply();
    }

    java.lang.String feedEtag() {
        return prefs().getString("feedEtag", "");
    }

    void feedEtag(java.lang.String str) {
        android.content.SharedPreferences.Editor edit = prefs().edit();
        if (str == null) {
            str = "";
        }
        edit.putString("feedEtag", str).apply();
    }

    int feedRev() {
        return this.revision;
    }

    eg.train.Model.Line find(java.lang.String str, java.lang.String str2) {
        return findIn(this.lines, str, str2);
    }

    java.lang.String lastFrom() {
        return prefs().getString("lastFrom", "");
    }

    void lastLine(java.lang.String str, java.lang.String str2) {
        prefs().edit().putString("lastFrom", str).putString("lastTo", str2).apply();
    }

    java.lang.String lastTo() {
        return prefs().getString("lastTo", "");
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public void load() {
        org.json.JSONObject jSONObject;
        loadCoords();
        try {
            org.json.JSONObject jSONObject2 = new org.json.JSONObject(readAsset("lines.json"));
            this.embeddedRev = jSONObject2.getInt("rev");
            try {
                jSONObject = new org.json.JSONObject(new java.lang.String(new android.util.AtomicFile(file()).readFully(), "UTF-8"));
            } catch (java.lang.Exception unused) {
                jSONObject = null;
            }
            if (eg.train.Feed.pickSource(jSONObject2.getInt("rev"), jSONObject == null ? 0 : jSONObject.optInt("rev", 0), jSONObject != null) != 1) {
                jSONObject = jSONObject2;
            }
            try {
                this.lines = parseSnapshot(jSONObject);
                jSONObject2 = jSONObject;
            } catch (java.lang.Exception unused2) {
                this.lines = parseSnapshot(jSONObject2);
            }
            this.stations = stationsIn(this.lines);
            this.revision = jSONObject2.getInt("rev");
            this.stamp++;
        } catch (java.lang.Exception unused3) {
        }
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public java.lang.String manifestEtag() {
        return prefs().getString("manEtag", "");
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public void manifestEtag(java.lang.String str) {
        android.content.SharedPreferences.Editor edit = prefs().edit();
        if (str == null) {
            str = "";
        }
        edit.putString("manEtag", str).apply();
    }

    java.lang.String readAsset(java.lang.String str) throws java.lang.Exception {
        return new java.lang.String(readAll(this.c.getAssets().open(str)), "UTF-8");
    }

    eg.train.Model.Line reverse(eg.train.Model.Line line) {
        if (line == null) {
            return null;
        }
        return find(line.to, line.from);
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public java.lang.String searchFrom() {
        return prefs().getString("sFrom", "");
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public void searchStations(java.lang.String str, java.lang.String str2) {
        prefs().edit().putString("sFrom", str).putString("sTo", str2).apply();
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public java.lang.String searchTo() {
        return prefs().getString("sTo", "");
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public java.util.List<java.lang.String> seqOf(eg.train.Model.Line line) {
        java.util.ArrayList arrayList = new java.util.ArrayList();
        for (eg.train.Model.Train train : line.trains) {
            if (train.stops.size() > arrayList.size()) {
                arrayList = new java.util.ArrayList();
                java.util.Iterator it = train.stops.iterator();
                while (it.hasNext()) {
                    arrayList.add(((eg.train.Model.Stop) it.next()).name);
                }
            }
        }
        java.util.ArrayList arrayList2 = new java.util.ArrayList();
        arrayList2.add(line.from);
        arrayList2.addAll(arrayList);
        arrayList2.add(line.to);
        return arrayList2;
    }
}
