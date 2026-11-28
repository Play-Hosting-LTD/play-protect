package hosting.play.agent.modded.ui;

import java.util.UUID;

/**
 * The drawing primitives the interface is built from, implemented for each Minecraft version, positions are in
 * interface units of {@link #pixelScale()} screen pixels each and colors are ARGB
 * @author santio
 */
public interface Canvas {

    /**
     * @return how many screen pixels make up one interface unit, at most {@link Ui#MAX_SCALE}
     */
    float pixelScale();

    int width();

    int height();

    /**
     * @param units a position or length in interface units
     * @return the same position or length in screen pixels, rounded so edges land on whole pixels
     */
    default int pixels(int units) {
        return Math.round(units * this.pixelScale());
    }

    /**
     * Fills a rectangle with its edges rounded to whole screen pixels
     */
    default void fill(int x, int y, int width, int height, int color) {
        final int left = this.pixels(x);
        final int top = this.pixels(y);

        this.fillPixels(left, top, this.pixels(x + width) - left, this.pixels(y + height) - top, color);
    }

    /**
     * Fills a rectangle with a vertical gradient between two colors
     */
    void gradient(int x, int y, int width, int height, int top, int bottom);

    /**
     * Fills a rectangle positioned and sized in screen pixels, for edges finer than an interface unit
     */
    void fillPixels(int x, int y, int width, int height, int color);

    /**
     * Draws a raster pixel for pixel at a position in screen pixels, tinted with the given color, implementations
     * should cache whatever they upload for it by identity
     */
    void image(Raster raster, int x, int y, int color);

    /**
     * Draws the face of a player's skin, falling back to a default skin when it is not known
     */
    void face(UUID player, int x, int y, int size);

    /**
     * Restricts drawing to the given area until {@link #popClip()} is called, nesting with any current clip
     */
    void pushClip(Rect area);

    void popClip();

    void cursor(Cursor cursor);
}
