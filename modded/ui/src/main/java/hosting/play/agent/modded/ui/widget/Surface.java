package hosting.play.agent.modded.ui.widget;

import gg.essential.elementa.components.UIBlock;
import hosting.play.agent.modded.ui.Layout;
import java.awt.Color;
import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * A flat rectangle with a one pixel outline
 * @author polar
 */
public class Surface extends UIBlock {
    private static final float OUTLINE = 1F;

    private final UIBlock fill = new UIBlock();
    private @Nullable Color fillColor;
    private @Nullable Color outlineColor;

    public Surface() {
        this.fill.setX(Layout.px(OUTLINE));
        this.fill.setY(Layout.px(OUTLINE));
        this.fill.setWidth(Layout.fillLess(OUTLINE * 2));
        this.fill.setHeight(Layout.fillLess(OUTLINE * 2));
        this.addChild(this.fill);
    }

    /**
     * @param fill the color inside the outline
     * @param outline the color of the outline
     */
    public final void paint(Color fill, Color outline) {
        if (!fill.equals(this.fillColor)) this.fill.setColor(fill);
        if (!outline.equals(this.outlineColor)) this.setColor(outline);

        this.fillColor = fill;
        this.outlineColor = outline;
    }
}
