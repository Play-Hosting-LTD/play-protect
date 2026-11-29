package hosting.play.agent.modded.ui.widget;

import gg.essential.elementa.UIComponent;
import gg.essential.elementa.components.UIBlock;
import hosting.play.agent.modded.ui.Layout;
import hosting.play.agent.modded.ui.style.Theme;
import java.awt.Color;

/**
 * The flat background behind a list row, lighting up while the row is hovered
 * @author polar
 */
public final class RowBackground extends UIBlock {
    private Color resting = Theme.TRANSPARENT;
    private boolean hovered;

    public RowBackground(UIComponent row, float inset) {
        super(Theme.TRANSPARENT);

        this.setY(Layout.px(inset));
        this.setWidth(Layout.fraction(1F));
        this.setHeight(Layout.fillLess(inset * 2));

        row.onMouseEnterRunnable(() -> this.hover(true));
        row.onMouseLeaveRunnable(() -> this.hover(false));
    }

    /**
     * @param highlighted whether the row stands out even while not hovered
     */
    public void highlight(boolean highlighted) {
        final Color resting = highlighted ? Theme.COMPONENT_SELECTED : Theme.TRANSPARENT;
        if (resting.equals(this.resting)) return;

        this.resting = resting;
        this.repaint();
    }

    private void hover(boolean hovered) {
        this.hovered = hovered;
        this.repaint();
    }

    private void repaint() {
        this.setColor(this.hovered ? Theme.COMPONENT_HIGHLIGHT : this.resting);
    }
}
