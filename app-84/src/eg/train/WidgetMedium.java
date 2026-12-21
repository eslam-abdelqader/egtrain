package eg.train;

/* loaded from: classes.dex */
public class WidgetMedium extends eg.train.Widget {
    @Override // eg.train.Widget
    int layoutId() {
        return eg.train.R.layout.widget_medium;
    }

    @Override // eg.train.Widget
    int maxExtraRows() {
        return 2;
    }

    @Override // eg.train.Widget
    int minExtraRows() {
        return 1;
    }
}
