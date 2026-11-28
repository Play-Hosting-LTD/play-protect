package hosting.play.agent.modded.ui;

import lombok.experimental.UtilityClass;

/**
 * Draws anti-aliased shapes in screen pixels out of filled rectangles
 * @author santio
 */
@UtilityClass
public class Shapes {

    /**
     * Fills a rectangle with rounded corners, the radius is clamped so a radius of half the height draws a pill
     */
    public void rounded(Canvas canvas, Rect area, float radius, int color) {
        final int x = canvas.pixels(area.x());
        final int y = canvas.pixels(area.y());

        roundedPixels(canvas, x, y, canvas.pixels(area.right()) - x, canvas.pixels(area.bottom()) - y, radius * canvas.pixelScale(), color);
    }

    /**
     * Fills a rounded rectangle with a border one unit wide rounded to whole pixels, both colors must be opaque
     */
    public void rounded(Canvas canvas, Rect area, float radius, int fill, int border) {
        final int x = canvas.pixels(area.x());
        final int y = canvas.pixels(area.y());
        final int width = canvas.pixels(area.right()) - x;
        final int height = canvas.pixels(area.bottom()) - y;
        final int thickness = Math.max(1, canvas.pixels(1));
        final float pixelRadius = radius * canvas.pixelScale();

        roundedPixels(canvas, x, y, width, height, pixelRadius, border);
        roundedPixels(canvas, x + thickness, y + thickness, width - thickness * 2, height - thickness * 2, Math.max(0, pixelRadius - thickness), fill);
    }

    private void roundedPixels(Canvas canvas, int x, int y, int width, int height, float radius, int color) {
        final float clamped = Math.min(radius, Math.min(width, height) / 2F);
        final int rows = (int) Math.ceil(clamped);

        for (int row = 0; row < rows; row++) {
            final int solid = cornerRow(canvas, x, y, width, height, clamped, row, color);

            canvas.fillPixels(x + solid, y + row, width - solid * 2, 1, color);
            canvas.fillPixels(x + solid, y + height - 1 - row, width - solid * 2, 1, color);
        }

        canvas.fillPixels(x, y + rows, width, height - rows * 2, color);
    }

    /**
     * Draws the partially covered pixels of one row in all four corners
     * @return how many pixels in from the edge the row is fully covered
     */
    private int cornerRow(Canvas canvas, int x, int y, int width, int height, float radius, int row, int color) {
        final float dy = radius - (row + 0.5F);
        final int columns = (int) Math.ceil(radius);

        for (int column = 0; column < columns; column++) {
            final float dx = radius - (column + 0.5F);
            final float coverage = Math.clamp(radius - (float) Math.sqrt(dx * dx + dy * dy) + 0.5F, 0F, 1F);
            if (coverage >= 1) return column;
            if (coverage <= 0) continue;

            final int faded = fade(color, coverage);
            canvas.fillPixels(x + column, y + row, 1, 1, faded);
            canvas.fillPixels(x + width - 1 - column, y + row, 1, 1, faded);
            canvas.fillPixels(x + column, y + height - 1 - row, 1, 1, faded);
            canvas.fillPixels(x + width - 1 - column, y + height - 1 - row, 1, 1, faded);
        }

        return columns;
    }

    private int fade(int color, float coverage) {
        final int alpha = Math.round((color >>> 24) * coverage);
        return alpha << 24 | color & 0xFFFFFF;
    }
}
