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
    static final class Result {
        long bytes;
        boolean ok;
        java.lang.String sha;
        java.lang.String why;

        Result() {
        }
    }

    private UpdNet() {
    }

    /* Package-visible: downloads url into out, checking the size and the sha256 when the
       server sends a length or the caller passes an expected hash. Writes to out.part and
       renames only when everything matched, so a bad download never replaces a good file. */
    public static eg.train.UpdNet.Result fetch(java.lang.String url, java.io.File out, java.lang.String expectedSha, eg.train.UpdNet.Progress p) {
        eg.train.UpdNet.Result r = new eg.train.UpdNet.Result();
        java.io.File part = new java.io.File(out.getAbsolutePath() + ".part");
        java.lang.String u = url;
        int hop = 0;
        while (hop <= HOPS) {
            java.net.HttpURLConnection c = null;
            try {
                c = (java.net.HttpURLConnection) new java.net.URL(u).openConnection();
                c.setInstanceFollowRedirects(false);
                c.setConnectTimeout(CONNECT_MS);
                c.setReadTimeout(READ_MS);
                c.setUseCaches(false);
                c.setRequestProperty("User-Agent", UA);
                int code = c.getResponseCode();
                if (code == 301 || code == 302 || code == 303 || code == 307 || code == 308) {
                    java.lang.String loc = c.getHeaderField("Location");
                    c.disconnect();
                    c = null;
                    if (loc == null || loc.length() == 0) {
                        r.why = "redirect";
                        break;
                    }
                    u = new java.net.URL(new java.net.URL(u), loc).toString();
                    hop++;
                    continue;
                }
                if (code != 200) {
                    r.why = "http " + code;
                    break;
                }
                long total;
                try {
                    total = c.getContentLengthLong();
                } catch (java.lang.Throwable t) {
                    total = -1L;
                }
                if (total <= 0) {
                    total = c.getContentLength();
                }
                java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256");
                java.io.File parent = out.getParentFile();
                if (parent != null && !parent.exists()) {
                    parent.mkdirs();
                }
                java.io.InputStream in = c.getInputStream();
                java.io.FileOutputStream fos = new java.io.FileOutputStream(part);
                byte[] buf = new byte[16384];
                long done = 0;
                int lastPct = -2;
                int n;
                while ((n = in.read(buf)) > 0) {
                    fos.write(buf, 0, n);
                    md.update(buf, 0, n);
                    done += n;
                    if (p != null) {
                        int pct = total > 0 ? (int) ((100 * done) / total) : -1;
                        if (pct != lastPct) {
                            p.on(done, total);
                            lastPct = pct;
                        }
                    }
                }
                fos.flush();
                fos.close();
                in.close();
                r.bytes = done;
                r.sha = hex(md.digest());
                if (total > 0 && done != total) {
                    r.why = "size";
                    break;
                }
                if (expectedSha != null && expectedSha.trim().length() > 0 && !sameSha(expectedSha, r.sha)) {
                    r.why = "sha";
                    break;
                }
                if (!part.renameTo(out)) {
                    out.delete();
                    if (!part.renameTo(out)) {
                        r.why = "write";
                        break;
                    }
                }
                r.ok = true;
                break;
            } catch (java.lang.Throwable t) {
                r.why = t.getClass().getSimpleName() + ": " + t.getMessage();
                break;
            } finally {
                if (c != null) {
                    try {
                        c.disconnect();
                    } catch (java.lang.Throwable ignore) {
                    }
                }
            }
        }
        if (!r.ok) {
            part.delete();
        }
        return r;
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
