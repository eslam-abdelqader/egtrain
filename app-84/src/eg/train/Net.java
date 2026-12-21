package eg.train;

/* loaded from: classes.dex */
final class Net {
    static final java.lang.String UA = "Mozilla/5.0 (Linux; Android 13; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36";
    private static final java.util.Map<java.lang.String, java.util.Map<java.lang.String, java.lang.String>> JAR = new java.util.HashMap<java.lang.String, java.util.Map<java.lang.String, java.lang.String>>();
    private static final android.os.Handler UI = new android.os.Handler(android.os.Looper.getMainLooper());

    /* JADX INFO: Access modifiers changed from: package-private */
    /* loaded from: classes.dex */
    public interface Cb {
        void done(int i2, java.lang.String str);
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    /* loaded from: classes.dex */
    public interface Cb3 {
        void done(int i2, java.lang.String str, java.lang.String str2);
    }

    Net() {
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static synchronized java.lang.String cookieHeader(java.lang.String str) {
        synchronized (eg.train.Net.class) {
            java.util.Map<java.lang.String, java.lang.String> map = JAR.get(host(str));
            if (map != null && !map.isEmpty()) {
                java.lang.StringBuilder sb = new java.lang.StringBuilder();
                for (java.util.Map.Entry entry : map.entrySet()) {
                    if (sb.length() > 0) {
                        sb.append("; ");
                    }
                    sb.append((java.lang.String) entry.getKey());
                    sb.append('=');
                    sb.append((java.lang.String) entry.getValue());
                }
                return sb.toString();
            }
            return "";
        }
    }

    static void get(java.lang.String str, int i2, int i3, eg.train.Net.Cb cb) {
        request(str, "GET", null, cb, i2, i3);
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static void get(java.lang.String str, eg.train.Net.Cb cb) {
        request(str, "GET", null, cb);
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static void get(java.lang.String str, java.lang.String str2, eg.train.Net.Cb3 cb3) {
        request2(str, "GET", null, str2, cb3, 25000, 70000);
    }

    private static java.lang.String host(java.lang.String str) {
        try {
            return new java.net.URL(str).getHost();
        } catch (java.lang.Exception unused) {
            return "";
        }
    }

    static void post(java.lang.String str, java.lang.String str2, int i2, int i3, eg.train.Net.Cb cb) {
        request(str, "POST", str2, cb, i2, i3);
    }

    static void post(java.lang.String str, java.lang.String str2, eg.train.Net.Cb cb) {
        request(str, "POST", str2, cb);
    }

    static java.lang.String readAll(java.io.InputStream inputStream) throws java.lang.Exception {
        if (inputStream == null) {
            return "";
        }
        java.io.ByteArrayOutputStream byteArrayOutputStream = new java.io.ByteArrayOutputStream(65536);
        byte[] bArr = new byte[16384];
        while (true) {
            int read = inputStream.read(bArr);
            if (read <= 0) {
                inputStream.close();
                return new java.lang.String(byteArrayOutputStream.toByteArray(), "UTF-8");
            }
            byteArrayOutputStream.write(bArr, 0, read);
        }
    }

    static void request(java.lang.String str, java.lang.String str2, java.lang.String str3, eg.train.Net.Cb cb) {
        request(str, str2, str3, cb, 25000, 70000);
    }

    static void request(java.lang.String str, java.lang.String str2, java.lang.String str3, final eg.train.Net.Cb cb, int i2, int i3) {
        request2(str, str2, str3, null, new eg.train.Net.Cb3() { // from class: eg.train.Net.1
            @Override // eg.train.Net.Cb3
            public void done(int i4, java.lang.String str4, java.lang.String str5) {
                cb.done(i4, str4);
            }
        }, i2, i3);
    }

    static void request2(final java.lang.String str, final java.lang.String str2, final java.lang.String str3, final java.lang.String str4, final eg.train.Net.Cb3 cb3, final int i2, final int i3) {
        new java.lang.Thread(new java.lang.Runnable() { // from class: eg.train.Net.2
            /* JADX WARN: Removed duplicated region for block: B:40:0x011a  */
            @Override // java.lang.Runnable
            /*
                Code decompiled incorrectly, please refer to instructions dump.
                To view partially-correct add '--show-bad-code' argument
            */
            public void run() {
                /*
                    Method dump skipped, instructions count: 303
                    To view this dump add '--comments-level debug' option
                */
                throw new UnsupportedOperationException("Method not decompiled: eg.train.Net.AnonymousClass2.run():void");
            }
        }).start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static synchronized void storeCookies(java.lang.String str, java.util.Map<java.lang.String, java.util.List<java.lang.String>> map) {
        synchronized (eg.train.Net.class) {
            if (map == null) {
                return;
            }
            java.lang.String host = host(str);
            java.util.Map<java.lang.String, java.util.Map<java.lang.String, java.lang.String>> map2 = JAR;
            java.util.Map<java.lang.String, java.lang.String> map3 = map2.get(host);
            if (map3 == null) {
                map3 = new java.util.HashMap<java.lang.String, java.lang.String>();
                map2.put(host, map3);
            }
            for (java.util.Map.Entry entry : map.entrySet()) {
                if (entry.getKey() != null && ((java.lang.String) entry.getKey()).equalsIgnoreCase("Set-Cookie") && entry.getValue() != null) {
                    for (java.lang.String str2 : (java.util.List<java.lang.String>) entry.getValue()) {
                        if (str2 != null) {
                            int indexOf = str2.indexOf(59);
                            if (indexOf >= 0) {
                                str2 = str2.substring(0, indexOf);
                            }
                            int indexOf2 = str2.indexOf(61);
                            if (indexOf2 > 0) {
                                java.lang.String trim = str2.substring(0, indexOf2).trim();
                                java.lang.String trim2 = str2.substring(indexOf2 + 1).trim();
                                if (trim.length() > 0) {
                                    map3.put(trim, trim2);
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
