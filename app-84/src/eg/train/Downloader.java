package eg.train;

/* loaded from: classes.dex */
final class Downloader {
    private static final android.os.Handler UI = new android.os.Handler(android.os.Looper.getMainLooper());
    private static volatile boolean running;

    /* renamed from: eg.train.Downloader$1, reason: invalid class name */
    /* loaded from: classes.dex */
    static class AnonymousClass1 implements java.lang.Runnable {
        final /* synthetic */ eg.train.Downloader.Cb val$cb;
        final /* synthetic */ java.io.File val$out;
        final /* synthetic */ java.lang.String val$sha;
        final /* synthetic */ java.lang.String val$url;

        AnonymousClass1(java.io.File file, java.lang.String str, java.lang.String str2, eg.train.Downloader.Cb cb) {
            this.val$out = file;
            this.val$url = str;
            this.val$sha = str2;
            this.val$cb = cb;
        }

        @Override // java.lang.Runnable
        public void run() {
            java.io.File[] listFiles;
            try {
                java.io.File parentFile = this.val$out.getParentFile();
                if (parentFile != null && (listFiles = parentFile.listFiles()) != null) {
                    for (int i2 = 0; i2 < listFiles.length; i2++) {
                        if (!listFiles[i2].equals(this.val$out)) {
                            listFiles[i2].delete();
                        }
                    }
                }
                if (this.val$out.exists()) {
                    this.val$out.delete();
                }
                final eg.train.UpdNet.Result fetch = eg.train.UpdNet.fetch(this.val$url, this.val$out, this.val$sha, new eg.train.UpdNet.Progress() { // from class: eg.train.Downloader.1.1
                    @Override // eg.train.UpdNet.Progress
                    public void on(final long j2, final long j3) {
                        eg.train.Downloader.UI.post(new java.lang.Runnable() { // from class: eg.train.Downloader.1.1.1
                            @Override // java.lang.Runnable
                            public void run() {
                                eg.train.Downloader.Cb cb = eg.train.Downloader.AnonymousClass1.this.val$cb;
                                long j4 = j3;
                                cb.progress(j4 > 0 ? (int) ((j2 * 100) / j4) : -1, j2, j4);
                            }
                        });
                    }
                });
                boolean unused = eg.train.Downloader.running = false;
                eg.train.Downloader.UI.post(new java.lang.Runnable() { // from class: eg.train.Downloader.1.2
                    @Override // java.lang.Runnable
                    public void run() {
                        eg.train.Downloader.Cb cb = eg.train.Downloader.AnonymousClass1.this.val$cb;
                        eg.train.UpdNet.Result result = fetch;
                        cb.done(result.ok, result.why);
                    }
                });
            } catch (java.lang.Throwable unused2) {
                boolean unused3 = eg.train.Downloader.running = false;
                eg.train.Downloader.UI.post(new java.lang.Runnable() { // from class: eg.train.Downloader.1.3
                    @Override // java.lang.Runnable
                    public void run() {
                        eg.train.Downloader.AnonymousClass1.this.val$cb.done(false, "net");
                    }
                });
            }
        }
    }

    /* loaded from: classes.dex */
    interface Cb {
        void done(boolean z2, java.lang.String str);

        void progress(int i2, long j2, long j3);
    }

    private Downloader() {
    }

    static boolean busy() {
        return running;
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static void start(android.content.Context context, java.lang.String str, java.lang.String str2, eg.train.Downloader.Cb cb) {
        if (running || str == null || str.length() == 0) {
            return;
        }
        running = true;
        new java.lang.Thread(new eg.train.Downloader.AnonymousClass1(eg.train.ApkProvider.file(context), str, str2, cb)).start();
    }
}
