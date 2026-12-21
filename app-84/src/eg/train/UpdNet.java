package eg.train;

/* loaded from: classes.dex */
final class UpdNet {
    private static final int CONNECT_MS = 15000;
    private static final int HOPS = 6;
    private static final int READ_MS = 30000;
    private static final java.lang.String UA = "Mozilla/5.0 (Linux; Android 13; Mobile)";

    /* loaded from: classes.dex */
    interface Progress {
        void on(long j2, long j3);
    }

    /* loaded from: classes.dex */
    final class Result {
        long bytes;
        boolean ok;
        java.lang.String sha;
        java.lang.String why;

        Result() {
        }
    }

    private UpdNet() {
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    /* JADX WARN: Code restructure failed: missing block: B:127:0x00ca, code lost:
    
        r6 = -1;
     */
    /* JADX WARN: Code restructure failed: missing block: B:21:0x00a1, code lost:
    
        if (r8 == 200) goto L147;
     */
    /* JADX WARN: Code restructure failed: missing block: B:22:0x00a3, code lost:
    
        r3.why = "http " + r8;
     */
    /* JADX WARN: Code restructure failed: missing block: B:23:0x00b6, code lost:
    
        if (r10 == null) goto L37;
     */
    /* JADX WARN: Code restructure failed: missing block: B:33:0x00b8, code lost:
    
        r10.disconnect();
     */
    /* JADX WARN: Code restructure failed: missing block: B:37:0x00c5, code lost:
    
        r6 = r10.getContentLengthLong();
     */
    /* JADX WARN: Removed duplicated region for block: B:107:0x0199 A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /* JADX WARN: Removed duplicated region for block: B:120:0x01a9 A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /* JADX WARN: Removed duplicated region for block: B:72:0x0150 A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /* JADX WARN: Removed duplicated region for block: B:90:0x0177 A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
    public static eg.train.UpdNet.Result fetch(java.lang.String r16, java.io.File r17, java.lang.String r18, eg.train.UpdNet.Progress r19) {
        /*
            Method dump skipped, instructions count: 464
            To view this dump add '--comments-level debug' option
        */
        throw new UnsupportedOperationException("Method not decompiled: eg.train.UpdNet.fetch(java.lang.String, java.io.File, java.lang.String, eg.train.UpdNet$Progress):eg.train.UpdNet$Result");
    }

    private static java.lang.String hex(byte[] bArr) {
        java.lang.StringBuilder sb = new java.lang.StringBuilder(64);
        for (byte b2 : bArr) {
            int i2 = b2 & 255;
            if (i2 < 16) {
                sb.append('0');
            }
            sb.append(java.lang.Integer.toHexString(i2));
        }
        return sb.toString();
    }

    static boolean sameSha(java.lang.String str, java.lang.String str2) {
        if (str != null && str2 != null) {
            java.lang.String lowerCase = str.trim().toLowerCase();
            java.lang.String lowerCase2 = str2.trim().toLowerCase();
            if (lowerCase.length() == 64 && lowerCase2.length() == 64) {
                return lowerCase.equals(lowerCase2);
            }
        }
        return false;
    }
}
