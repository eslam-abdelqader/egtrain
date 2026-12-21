package eg.train;

/* loaded from: classes.dex */
final class UpdateLogic {
    private static final java.util.regex.Pattern CODE = java.util.regex.Pattern.compile("\"versionCode\"\\s*:\\s*(\\d+)");

    private UpdateLogic() {
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static long parseExpires(java.lang.String str) {
        if (str == null) {
            return 0L;
        }
        java.lang.String trim = str.trim();
        if (trim.length() == 0) {
            return 0L;
        }
        try {
            if (trim.length() == 10) {
                java.text.SimpleDateFormat simpleDateFormat = new java.text.SimpleDateFormat("yyyy-MM-dd");
                simpleDateFormat.setTimeZone(java.util.TimeZone.getTimeZone("UTC"));
                simpleDateFormat.setLenient(false);
                return (simpleDateFormat.parse(trim).getTime() + 86400000) - 1;
            }
            java.lang.String replace = trim.replace(" ", "T");
            if (!replace.endsWith("Z")) {
                replace = replace.concat("Z");
            }
            java.text.SimpleDateFormat simpleDateFormat2 = new java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'");
            simpleDateFormat2.setTimeZone(java.util.TimeZone.getTimeZone("UTC"));
            simpleDateFormat2.setLenient(false);
            return simpleDateFormat2.parse(replace).getTime();
        } catch (java.lang.Throwable unused) {
            return -1L;
        }
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static int parseVersionCode(java.lang.String str) {
        if (str == null) {
            return -1;
        }
        java.util.regex.Matcher matcher = CODE.matcher(str);
        if (!matcher.find()) {
            return -1;
        }
        try {
            return java.lang.Integer.parseInt(matcher.group(1));
        } catch (java.lang.Throwable unused) {
            return -1;
        }
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static boolean shouldNotify(int i2, int i3, int i4) {
        return i2 > 0 && i2 > i3 && i2 > i4;
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static boolean shouldShow(java.lang.String str, long j2, java.util.Set set, long j3) {
        if (str == null || str.trim().length() == 0) {
            return false;
        }
        if ((set == null || !set.contains(str.trim())) && j2 >= 0) {
            return j2 == 0 || j2 > j3;
        }
        return false;
    }
}
