package hosting.play.agent.modded.ui.widget;

import gg.essential.elementa.UIComponent;
import gg.essential.elementa.components.Window;
import hosting.play.agent.modded.ui.Layout;
import hosting.play.agent.modded.ui.style.TextStyle;
import hosting.play.agent.modded.ui.style.Theme;
import java.util.function.Supplier;
import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * A small floating box shown below a component while it is hovered
 * @author polar
 */
public final class Tooltip extends Surface {
    private static final float PADDING = 4F;
    private static final float GAP = 3F;
    private static final TextStyle STYLE = TextStyle.BODY;

    private final Text text = new Text(STYLE, "", Theme.TEXT_HIGHLIGHT);
    private final UIComponent target;
    private final Supplier<@Nullable String> content;
    private @Nullable Window window;
    private float placedX = Float.NaN;
    private float placedY = Float.NaN;

    private Tooltip(UIComponent target, Supplier<@Nullable String> content) {
        this.target = target;
        this.content = content;
        this.paint(Theme.GUI_BACKGROUND, Theme.MODAL_OUTLINE);
        this.setHeight(Layout.px(STYLE.height() + PADDING * 2));

        this.text.setX(Layout.px(PADDING));
        this.text.setY(Layout.centerText());
        this.addChild(this.text);
    }

    /**
     * Shows a tooltip below the component while it is hovered
     * @param content the text to show, or null for none
     */
    public static void attach(UIComponent target, Supplier<@Nullable String> content) {
        final Tooltip tooltip = new Tooltip(target, content);

        target.onMouseEnterRunnable(tooltip::open);
        target.onMouseLeaveRunnable(tooltip::close);
    }

    @Override
    public void animationFrame() {
        super.animationFrame();
        if (this.window == null) return;

        final @Nullable String current = this.content.get();
        if (current == null) {
            this.close();
            return;
        }

        this.place(current);
    }

    private void open() {
        if (this.window != null || this.content.get() == null) return;

        final Window window = Window.Companion.of(this.target);
        this.window = window;

        Window.Companion.enqueueRenderOperation(() -> {
            window.addChild(this);
            this.setFloating(true);
        });
    }

    private void close() {
        final @Nullable Window window = this.window;
        if (window == null) return;

        this.window = null;

        Window.Companion.enqueueRenderOperation(() -> {
            this.setFloating(false);
            window.removeChild(this);
        });
    }

    private void place(String current) {
        final @Nullable Window window = this.window;
        if (window == null) return;

        final float width = STYLE.width(current) + PADDING * 2;
        final float height = STYLE.height() + PADDING * 2;
        final float below = this.target.getBottom() + GAP;
        final float y = below + height > window.getBottom() ? this.target.getTop() - GAP - height : below;
        final float x = Math.max(GAP, Math.min(this.target.getLeft(), window.getRight() - width - GAP));

        if (!current.equals(this.text.shown())) {
            this.text.show(current);
            this.setWidth(Layout.px(width));
        }

        if (x == this.placedX && y == this.placedY) return;

        this.placedX = x;
        this.placedY = y;
        this.setX(Layout.px(x));
        this.setY(Layout.px(y));
    }
}
