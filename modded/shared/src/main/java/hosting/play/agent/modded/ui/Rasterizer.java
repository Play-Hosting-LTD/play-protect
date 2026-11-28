package hosting.play.agent.modded.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontFormatException;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.font.FontRenderContext;
import java.awt.font.LineMetrics;
import java.awt.font.TextAttribute;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.Getter;
import lombok.experimental.Accessors;
import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * Draws text and icons into images at the exact pixel size they are shown at, so they stay sharp at any scale without
 * relying on Minecraft's font renderer, must only be used from the render thread
 * @author santio
 */
@Accessors(fluent = true)
public final class Rasterizer {
    @Getter private static final Rasterizer instance = new Rasterizer();
    private Rasterizer() {}

    private static final FontRenderContext CONTEXT = new FontRenderContext(null, true, true);

    private final Map<String, Font> files = new HashMap<>();
    private final Map<FontKey, Font> fonts = new HashMap<>();
    private final Map<Object, Raster> rasters = new LinkedHashMap<>(64, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Object, Raster> eldest) {
            return this.size() > 512;
        }
    };

    /**
     * @return the width of the text in interface units
     */
    public int textWidth(String text, TextStyle style, float scale) {
        final double pixels = this.font(style, scale).getStringBounds(text, CONTEXT).getWidth();
        return (int) Math.ceil(pixels / scale);
    }

    /**
     * @return the text drawn at the given scale, with its offset placing the top of capital letters at the origin
     */
    public Raster text(String text, TextStyle style, float scale) {
        return this.rasters.computeIfAbsent(new TextKey(text, style, scale), key -> this.drawText(text, style, scale));
    }

    /**
     * @return the icon drawn {@link Icon#SIZE} units square at the given scale
     */
    public Raster icon(Icon icon, float scale) {
        return this.rasters.computeIfAbsent(new IconKey(icon, scale), key -> this.drawIcon(icon, scale));
    }

    private Raster drawText(String text, TextStyle style, float scale) {
        final Font font = this.font(style, scale);
        final LineMetrics metrics = font.getLineMetrics(text, CONTEXT);
        final int ascent = (int) Math.ceil(metrics.getAscent());
        final int width = (int) Math.ceil(font.getStringBounds(text, CONTEXT).getWidth()) + 2;
        final int height = ascent + (int) Math.ceil(metrics.getDescent());
        final int capHeight = (int) Math.round(font.createGlyphVector(CONTEXT, "H").getVisualBounds().getHeight());

        final BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        final Graphics2D graphics = this.graphics(image);

        graphics.setFont(font);
        graphics.drawString(text, 1F, ascent);
        graphics.dispose();

        return new Raster(width, height, -1, capHeight - ascent, this.pixels(image, 0.8));
    }

    private Raster drawIcon(Icon icon, float scale) {
        final int size = Math.round(Icon.SIZE * scale);
        final BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        final Graphics2D graphics = this.graphics(image);

        graphics.scale(size / 24D, size / 24D);
        graphics.setStroke(new BasicStroke(2F, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        this.shapes(icon).forEach(graphics::draw);
        graphics.dispose();

        return new Raster(size, size, 0, 0, this.pixels(image, 1));
    }

    private Graphics2D graphics(BufferedImage image) {
        final Graphics2D graphics = image.createGraphics();

        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        graphics.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        graphics.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        graphics.setColor(Color.WHITE);

        return graphics;
    }

    /**
     * Reads the image's pixels, raising partial coverage by the given gamma so light text on dark backgrounds keeps
     * its weight
     */
    private int[] pixels(BufferedImage image, double gamma) {
        final int[] pixels = image.getRGB(0, 0, image.getWidth(), image.getHeight(), null, 0, image.getWidth());

        for (int index = 0; index < pixels.length; index++) {
            final double coverage = (pixels[index] >>> 24) / 255D;
            final int alpha = (int) Math.round(Math.pow(coverage, gamma) * 255);

            pixels[index] = alpha << 24 | 0xFFFFFF;
        }

        return pixels;
    }

    private Font font(TextStyle style, float scale) {
        return this.fonts.computeIfAbsent(new FontKey(style, scale), key -> this.file(style.font()).deriveFont(Map.of(
            TextAttribute.SIZE, style.size() * scale,
            TextAttribute.KERNING, TextAttribute.KERNING_ON
        )));
    }

    private Font file(String name) {
        return this.files.computeIfAbsent(name, key -> {
            try (final @Nullable InputStream stream = Rasterizer.class.getResourceAsStream("/playhosting/fonts/" + name)) {
                if (stream == null) throw new IllegalStateException("Missing font " + name);

                return Font.createFont(Font.TRUETYPE_FONT, stream);
            } catch (IOException error) {
                throw new UncheckedIOException("Failed to read font " + name, error);
            } catch (FontFormatException error) {
                throw new IllegalStateException("Invalid font " + name, error);
            }
        });
    }

    private List<Shape> shapes(Icon icon) {
        return switch (icon) {
            case CLOSE -> List.of(new Line2D.Float(18, 6, 6, 18), new Line2D.Float(6, 6, 18, 18));
            case COPY -> {
                final Path2D.Float back = new Path2D.Float();
                back.moveTo(4, 16);
                back.quadTo(2, 16, 2, 14);
                back.lineTo(2, 4);
                back.quadTo(2, 2, 4, 2);
                back.lineTo(14, 2);
                back.quadTo(16, 2, 16, 4);

                yield List.of(new RoundRectangle2D.Float(8, 8, 14, 14, 4, 4), back);
            }
            case SHIELD -> {
                final Path2D.Float shield = new Path2D.Float();
                shield.moveTo(12, 22);
                shield.curveTo(17, 20.2F, 20, 17.5F, 20, 13);
                shield.lineTo(20, 6);
                shield.quadTo(20, 5, 19, 5);
                shield.curveTo(16.5F, 5, 14.3F, 3.9F, 12, 2);
                shield.curveTo(9.7F, 3.9F, 7.5F, 5, 5, 5);
                shield.quadTo(4, 5, 4, 6);
                shield.lineTo(4, 13);
                shield.curveTo(4, 17.5F, 7, 20.2F, 12, 22);
                shield.closePath();

                yield List.of(shield);
            }
            case KICK -> {
                final Path2D.Float door = new Path2D.Float();
                door.moveTo(9, 21);
                door.lineTo(5, 21);
                door.quadTo(3, 21, 3, 19);
                door.lineTo(3, 5);
                door.quadTo(3, 3, 5, 3);
                door.lineTo(9, 3);

                final Path2D.Float arrow = new Path2D.Float();
                arrow.moveTo(16, 17);
                arrow.lineTo(21, 12);
                arrow.lineTo(16, 7);

                yield List.of(door, arrow, new Line2D.Float(21, 12, 9, 12));
            }
            case BAN -> List.of(new Ellipse2D.Float(2, 2, 20, 20), new Line2D.Float(4.93F, 4.93F, 19.07F, 19.07F));
        };
    }

    private record FontKey(TextStyle style, float scale) {}

    private record TextKey(String text, TextStyle style, float scale) {}

    private record IconKey(Icon icon, float scale) {}
}
