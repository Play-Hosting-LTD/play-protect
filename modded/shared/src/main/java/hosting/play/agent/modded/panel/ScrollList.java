package hosting.play.agent.modded.panel;

import hosting.play.agent.modded.ui.Rect;
import hosting.play.agent.modded.ui.Shapes;
import hosting.play.agent.modded.ui.Theme;
import hosting.play.agent.modded.ui.Ui;

/**
 * The scroll position of a vertically scrolling list, clipping its rows to the visible area
 * @author santio
 */
final class ScrollList {
    private double offset;

    void reset() {
        this.offset = 0;
    }

    /**
     * Applies any scrolling and starts clipping to the area, must be followed by {@link #end}
     * @param contentHeight the height of every row combined
     * @return the y position to draw the first row at
     */
    int begin(Ui ui, Rect area, int contentHeight) {
        final int overflow = Math.max(0, contentHeight - area.height());

        this.offset = Math.clamp(this.offset - ui.scrolled(area) * 20, 0, overflow);
        ui.clip(area);

        return area.y() - (int) this.offset;
    }

    /**
     * Stops clipping and draws a scrollbar beside the area if the rows overflow it
     */
    void end(Ui ui, Rect area, int contentHeight) {
        ui.unclip();
        if (contentHeight <= area.height()) return;

        final int thumbHeight = Math.max(16, area.height() * area.height() / contentHeight);
        final int travel = area.height() - thumbHeight;
        final int thumbY = area.y() + (int) (travel * this.offset / (contentHeight - area.height()));

        Shapes.rounded(ui.canvas(), new Rect(area.right() + 3, thumbY, 3, thumbHeight), 1.5F, Theme.INPUT_BORDER);
    }

    /**
     * @return whether a row is at least partly inside the area, rows outside it can be skipped
     */
    boolean visible(Rect area, int rowY, int rowHeight) {
        return rowY + rowHeight > area.y() && rowY < area.bottom();
    }
}
