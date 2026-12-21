package eg.train;

/** Large widget: the next departure plus up to four more. */
public class WidgetLarge extends WidgetBase {
    @Override
    int layoutId() {
        return R.layout.widget_large;
    }

    @Override
    int minExtraRows() {
        return 2;
    }

    @Override
    int maxExtraRows() {
        return 4;
    }
}
