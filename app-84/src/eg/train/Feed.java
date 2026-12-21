package eg.train;

/* loaded from: classes.dex */
final class Feed {
    static final java.lang.String MANIFEST_URL = "https://raw.githubusercontent.com/eslam-abdelqader/egtrain/refs/heads/main/data-version.json";
    static final int MAX_RUNS = 3000;
    static final int MIN_RUNS = 800;
    static final java.lang.String PAYLOAD_URL = "https://github.com/eslam-abdelqader/egtrain/releases/download/data/data.json";

    /* JADX INFO: Access modifiers changed from: package-private */
    /* loaded from: classes.dex */
    public static final class Manifest {
        long bytes;
        int dataVersion;
        int runs;
        int withStops;
        java.lang.String url = "";
        java.lang.String sha256 = "";

        Manifest() {
        }
    }

    private Feed() {
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static int floor(int i2, int i3) {
        return i3 > i2 ? i3 : i2;
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static eg.train.Feed.Manifest manifest(java.lang.String str) throws java.lang.Exception {
        org.json.JSONObject jSONObject = new org.json.JSONObject(str);
        eg.train.Feed.Manifest manifest = new eg.train.Feed.Manifest();
        manifest.dataVersion = jSONObject.getInt("dataVersion");
        manifest.url = jSONObject.optString("url", "").trim();
        manifest.sha256 = jSONObject.optString("sha256", "").trim().toLowerCase(java.util.Locale.US);
        manifest.bytes = jSONObject.optLong("bytes", 0L);
        manifest.runs = jSONObject.optInt("runs", 0);
        manifest.withStops = jSONObject.optInt("withStops", 0);
        if (manifest.dataVersion <= 0) {
            throw new java.lang.Exception("manifest: dataVersion");
        }
        if (manifest.url.length() == 0) {
            manifest.url = PAYLOAD_URL;
        }
        if (!manifest.url.startsWith("https://")) {
            throw new java.lang.Exception("manifest: url");
        }
        if (manifest.sha256.length() != 64) {
            throw new java.lang.Exception("manifest: sha256");
        }
        int i2 = manifest.runs;
        if (i2 < MIN_RUNS || i2 > MAX_RUNS) {
            throw new java.lang.Exception("manifest: runs");
        }
        return manifest;
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static java.util.List parseSnapshot(org.json.JSONObject jSONObject) throws java.lang.Exception {
        org.json.JSONArray jSONArray = jSONObject.getJSONArray("runs");
        if (jSONArray.length() < MIN_RUNS || jSONArray.length() > MAX_RUNS) {
            throw new java.lang.Exception("run count");
        }
        if (jSONObject.getInt("rev") <= 0) {
            throw new java.lang.Exception("Empty timetable");
        }
        if (jSONObject.optJSONArray("lines") == null || jSONObject.getJSONArray("lines").length() == 0) {
            throw new java.lang.Exception("Missing line index");
        }
        java.util.ArrayList arrayList = new java.util.ArrayList(jSONArray.length());
        java.util.HashSet hashSet = new java.util.HashSet();
        for (int i2 = 0; i2 < jSONArray.length(); i2++) {
            org.json.JSONObject jSONObject2 = jSONArray.getJSONObject(i2);
            eg.train.Model.Line line = new eg.train.Model.Line();
            line.id = jSONObject2.getString("id");
            line.from = jSONObject2.getString("from");
            line.to = jSONObject2.getString("to");
            line.src = "feed";
            eg.train.Model.Train trainFrom = eg.train.Model.trainFrom(jSONObject2);
            if (line.id.isEmpty() || !hashSet.add(line.id) || line.from.isEmpty() || line.to.isEmpty() || trainFrom.n.isEmpty() || trainFrom.dep.isEmpty() || trainFrom.arr.isEmpty()) {
                throw new java.lang.Exception("Invalid or duplicate run");
            }
            if (trainFrom.days != null && trainFrom.nf) {
                throw new java.lang.Exception("days and nofri on one run");
            }
            line.trains.add(trainFrom);
            arrayList.add(line);
        }
        return arrayList;
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static org.json.JSONObject payload(java.lang.String str, eg.train.Feed.Manifest manifest) throws java.lang.Exception {
        byte[] bytes = str.getBytes("UTF-8");
        long j2 = manifest.bytes;
        if (j2 > 0 && bytes.length != j2) {
            throw new java.lang.Exception("payload: bytes");
        }
        if (!sha256(bytes).equals(manifest.sha256)) {
            throw new java.lang.Exception("payload: sha256");
        }
        org.json.JSONObject jSONObject = new org.json.JSONObject(str);
        if (jSONObject.getInt("rev") == manifest.dataVersion) {
            return jSONObject;
        }
        throw new java.lang.Exception("payload: rev");
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static int pickSource(int i2, int i3, boolean z2) {
        return (!z2 || i3 < i2) ? 0 : 1;
    }

    static java.lang.String sha256(byte[] bArr) throws java.lang.Exception {
        byte[] digest = java.security.MessageDigest.getInstance("SHA-256").digest(bArr);
        java.lang.StringBuilder sb = new java.lang.StringBuilder(64);
        for (byte b2 : digest) {
            int i2 = b2 & 255;
            if (i2 < 16) {
                sb.append('0');
            }
            sb.append(java.lang.Integer.toHexString(i2));
        }
        return sb.toString();
    }
}
