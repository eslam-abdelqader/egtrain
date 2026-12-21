package eg.train;

/** Small widget: the next departure only. */
public class WidgetSmall extends WidgetBase {
    @Override
    int layoutId() {
        return R.layout.widget_small;
    }

    @Override
    int minExtraRows() {
        return 0;
    }

    @Override
    int maxExtraRows() {
        return 0;
    }
}
