package eg.train;

/** Medium widget: the next departure plus one or two more. */
public class WidgetMedium extends WidgetBase {
    @Override
    int layoutId() {
        return R.layout.widget_medium;
    }

    @Override
    int minExtraRows() {
        return 1;
    }

    @Override
    int maxExtraRows() {
        return 2;
    }
}
