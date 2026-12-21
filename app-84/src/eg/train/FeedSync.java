package eg.train;

/* JADX INFO: Access modifiers changed from: package-private */
/* loaded from: classes.dex */
public final class FeedSync {
    static final int FAILED = 2;
    static final int SAME = 0;
    private static final android.os.Handler UI = new android.os.Handler(android.os.Looper.getMainLooper());
    static final int UPDATED = 1;
    private static boolean busy;

    /* JADX INFO: Access modifiers changed from: package-private */
    /* renamed from: eg.train.FeedSync$2, reason: invalid class name */
    /* loaded from: classes.dex */
    public static class AnonymousClass2 implements eg.train.Net.Cb3 {
        final /* synthetic */ eg.train.FeedSync.Done val$cb;
        final /* synthetic */ eg.train.Feed.Manifest val$m;
        final /* synthetic */ java.lang.String val$metag;
        final /* synthetic */ eg.train.Store val$store;

        AnonymousClass2(eg.train.FeedSync.Done done, eg.train.Store store, eg.train.Feed.Manifest manifest, java.lang.String str) {
            this.val$cb = done;
            this.val$store = store;
            this.val$m = manifest;
            this.val$metag = str;
        }

        @Override // eg.train.Net.Cb3
        public void done(int i2, final java.lang.String str, java.lang.String str2) {
            if (i2 != 200 || str == null || str.length() == 0) {
                eg.train.FeedSync.finish(this.val$cb, 2, 0, 0);
            } else {
                new java.lang.Thread(new java.lang.Runnable() { // from class: eg.train.FeedSync.2.1
                    @Override // java.lang.Runnable
                    public void run() {
                        int[] iArrTmp;
                        final java.lang.Throwable[] th = new java.lang.Throwable[1];
                        try {
                            eg.train.FeedSync.AnonymousClass2 anonymousClass2 = eg.train.FeedSync.AnonymousClass2.this;
                            iArrTmp = anonymousClass2.val$store.applyFeed(str, anonymousClass2.val$m);
                        } catch (java.lang.Throwable th2) {
                            iArrTmp = null;
                            th[0] = th2;
                        }
                        final int[] iArr = iArrTmp;
                        if (th[0] == null) {
                            eg.train.FeedSync.AnonymousClass2 anonymousClass22 = eg.train.FeedSync.AnonymousClass2.this;
                            anonymousClass22.val$store.manifestEtag(anonymousClass22.val$metag);
                        }
                        eg.train.FeedSync.UI.post(new java.lang.Runnable() { // from class: eg.train.FeedSync.2.1.1
                            @Override // java.lang.Runnable
                            public void run() {
                                int[] iArr2;
                                boolean unused = eg.train.FeedSync.busy = false;
                                if (th[0] != null || (iArr2 = iArr) == null) {
                                    eg.train.FeedSync.AnonymousClass2.this.val$cb.done(2, 0, 0);
                                    return;
                                }
                                if (iArr2[0] == 0) {
                                    eg.train.FeedSync.AnonymousClass2.this.val$cb.done(0, 0, 0);
                                    return;
                                }
                                eg.train.Widget.refreshAll(eg.train.FeedSync.AnonymousClass2.this.val$store.c);
                                eg.train.FeedSync.Done done = eg.train.FeedSync.AnonymousClass2.this.val$cb;
                                int[] iArr3 = iArr;
                                done.done(1, iArr3[0], iArr3[1]);
                            }
                        });
                    }
                }).start();
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    /* loaded from: classes.dex */
    public interface Done {
        void done(int i2, int i3, int i4);
    }

    FeedSync() {
    }

    static boolean busy() {
        return busy;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void fetch(eg.train.Store store, eg.train.Feed.Manifest manifest, java.lang.String str, eg.train.FeedSync.Done done) {
        eg.train.Net.get(manifest.url, null, new eg.train.FeedSync.AnonymousClass2(done, store, manifest, str));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void finish(final eg.train.FeedSync.Done done, final int i2, final int i3, final int i4) {
        busy = false;
        UI.post(new java.lang.Runnable() { // from class: eg.train.FeedSync.3
            @Override // java.lang.Runnable
            public void run() {
                done.done(i2, i3, i4);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static void sync(eg.train.Store store, eg.train.FeedSync.Done done) {
        sync(store, false, done);
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static void sync(final eg.train.Store store, boolean z2, final eg.train.FeedSync.Done done) {
        if (busy) {
            return;
        }
        busy = true;
        eg.train.Net.get("https://raw.githubusercontent.com/eslam-abdelqader/egtrain/refs/heads/main/data-version.json", z2 ? null : store.manifestEtag(), new eg.train.Net.Cb3() { // from class: eg.train.FeedSync.1
            @Override // eg.train.Net.Cb3
            public void done(int i2, java.lang.String str, java.lang.String str2) {
                store.feedCheckedAt(java.lang.System.currentTimeMillis());
                if (i2 == 304) {
                    eg.train.FeedSync.finish(done, 0, 0, 0);
                    return;
                }
                if (i2 != 200) {
                    eg.train.FeedSync.finish(done, 2, 0, 0);
                    return;
                }
                try {
                    eg.train.Feed.Manifest manifest = eg.train.Feed.manifest(str);
                    if (manifest.dataVersion > store.bestRev()) {
                        eg.train.FeedSync.fetch(store, manifest, str2, done);
                    } else {
                        store.manifestEtag(str2);
                        eg.train.FeedSync.finish(done, 0, 0, 0);
                    }
                } catch (java.lang.Throwable unused) {
                    eg.train.FeedSync.finish(done, 2, 0, 0);
                }
            }
        });
    }
}
