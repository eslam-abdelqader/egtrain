package eg.train;

/* loaded from: classes.dex */
public class WidgetLarge extends eg.train.Widget {
    @Override // eg.train.Widget
    int layoutId() {
        return eg.train.R.layout.widget_large;
    }

    @Override // eg.train.Widget
    int maxExtraRows() {
        return 4;
    }

    @Override // eg.train.Widget
    int minExtraRows() {
        return 2;
    }
}
