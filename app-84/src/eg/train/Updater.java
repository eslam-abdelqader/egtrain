package eg.train;

/* loaded from: classes.dex */
final class Updater {
    static final java.lang.String VERSION_URL = "https://raw.githubusercontent.com/eslam-abdelqader/egtrain/refs/heads/main/version.json";

    /* loaded from: classes.dex */
    interface Version {
        void on(int i2, java.lang.String str, java.lang.String str2, java.lang.String str3);
    }

    private Updater() {
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static void check(android.content.Context context, final eg.train.Updater.Version version) {
        eg.train.Net.get("https://raw.githubusercontent.com/eslam-abdelqader/egtrain/refs/heads/main/version.json?t=" + java.lang.System.currentTimeMillis(), new eg.train.Net.Cb() { // from class: eg.train.Updater.1
            @Override // eg.train.Net.Cb
            public void done(int i2, java.lang.String str) {
                if (i2 != 200) {
                    version.on(-1, null, null, null);
                    return;
                }
                try {
                    org.json.JSONObject jSONObject = new org.json.JSONObject(str);
                    version.on(jSONObject.optInt("versionCode", -1), jSONObject.optString("versionName", ""), jSONObject.optString("url", ""), jSONObject.optString("sha256", ""));
                } catch (java.lang.Throwable unused) {
                    version.on(-1, null, null, null);
                }
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static int versionCode(android.content.Context context) {
        try {
            return context.getPackageManager().getPackageInfo(context.getPackageName(), 0).versionCode;
        } catch (java.lang.Exception unused) {
            return 0;
        }
    }
}
