package hosting.play.agent.modded.ui.widget;

import gg.essential.elementa.components.UIContainer;
import hosting.play.agent.modded.ui.Layout;
import hosting.play.agent.modded.ui.style.TextStyle;
import java.awt.Color;
import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * A line of text that ellipsizes to fit its width, with the full text as a tooltip
 * @author polar
 */
public final class Label extends UIContainer {
    private final Text text;
    private final TextStyle style;
    private String full = "";
    private float fittedWidth = -1;

    public Label(TextStyle style, Color color) {
        this.style = style;
        this.text = new Text(style, "", color);
        this.addChild(this.text);

        this.setHeight(Layout.px(style.height()));
        Tooltip.attach(this, this::hidden);
    }

    /**
     * @param text the full text to show
     */
    public void show(String text) {
        if (text.equals(this.full)) return;

        this.full = text;
        this.fittedWidth = -1;
    }

    /**
     * @param text the full text to show
     * @param color the color of the text
     */
    public void show(String text, Color color) {
        this.show(text);
        this.text.paint(color);
    }

    @Override
    public void animationFrame() {
        super.animationFrame();

        final float width = this.getWidth();
        if (width == this.fittedWidth) return;

        this.fittedWidth = width;
        this.text.show(this.style.fit(this.full, width));
    }

    /**
     * @return the full text if it had to be shortened, otherwise nothing to show as a tooltip
     */
    private @Nullable String hidden() {
        return this.text.shown().equals(this.full) ? null : this.full;
    }
}
