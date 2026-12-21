package eg.train;

/* loaded from: classes.dex */
final class WidgetRows {
    static final int HEAD = 142;
    static final int ROW = 36;

    private WidgetRows() {
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static int extraFor(int i2, int i3, int i4) {
        int round = java.lang.Math.round((i2 - 142) / 36.0f);
        if (round >= i3) {
            i3 = round;
        }
        return i3 > i4 ? i4 : i3;
    }
}
