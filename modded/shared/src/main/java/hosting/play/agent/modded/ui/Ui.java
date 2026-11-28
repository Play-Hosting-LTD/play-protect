package hosting.play.agent.modded.ui;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import lombok.Getter;
import lombok.experimental.Accessors;
import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * An immediate mode interface, widgets are drawn every frame and report whether they were interacted with, input
 * received between frames is queued and handed to the first widget drawn under it
 * @author santio
 */
@Accessors(fluent = true)
public final class Ui {
    public static final float MAX_SCALE = 3F;
    private static final String ELLIPSIS = "...";
    private static final float TOGGLE_SECONDS = 0.15F;
    private static final float MAX_FRAME_SECONDS = 0.1F;

    @Getter private final UiPlatform platform;

    private @Nullable Canvas canvas;
    private @Nullable TextInput focused;
    private @Nullable Click click;
    private @Nullable String tooltip;

    private final Deque<Rect> clips = new ArrayDeque<>();
    private final Map<Object, Float> toggles = new HashMap<>();

    private Cursor cursor = Cursor.DEFAULT;
    private double scroll;
    private int mouseX;
    private int mouseY;
    private long frameNanos;
    private float frameSeconds;

    public Ui(UiPlatform platform) {
        this.platform = platform;
    }

    /**
     * Picks how many screen pixels make up one interface unit, in steps of a half, so the interface fills most of
     * the window regardless of Minecraft's GUI scale
     * @param pixelWidth the width of the window in screen pixels
     * @param pixelHeight the height of the window in screen pixels
     * @return the pixel scale to draw at
     */
    public static float scale(int pixelWidth, int pixelHeight) {
        final float fit = Math.min(pixelWidth / 860F, pixelHeight / 620F);
        return Math.clamp((float) Math.floor(fit * 2) / 2, 1F, MAX_SCALE);
    }

    /**
     * Queues a click to be handed to the widget drawn under it next frame
     */
    public void click(double pixelX, double pixelY) {
        this.click = new Click(pixelX, pixelY);
    }

    /**
     * Queues a scroll to be handed to the scrollable area under the mouse next frame
     * @param amount how far the wheel moved, positive when scrolling up
     */
    public void scroll(double amount) {
        this.scroll += amount;
    }

    /**
     * @return whether a text field was focused to receive the text
     */
    public boolean type(String text) {
        final @Nullable TextInput input = this.focused;
        if (input == null) return false;

        input.type(text);
        return true;
    }

    /**
     * @return whether a text field was focused and handled the key
     */
    public boolean press(Key key) {
        final @Nullable TextInput input = this.focused;
        if (input == null) return false;

        if (key == Key.ESCAPE) {
            this.focused = null;
            return true;
        }

        return input.press(key, this.platform);
    }

    /**
     * Starts drawing a frame, must be followed by {@link #end()}
     */
    public void begin(Canvas canvas, double mousePixelX, double mousePixelY) {
        this.canvas = canvas;
        this.mouseX = (int) (mousePixelX / canvas.pixelScale());
        this.mouseY = (int) (mousePixelY / canvas.pixelScale());
        this.cursor = Cursor.DEFAULT;
        this.tooltip = null;

        final long now = System.nanoTime();
        this.frameSeconds = this.frameNanos == 0 ? 0 : Math.min((now - this.frameNanos) / 1_000_000_000F, MAX_FRAME_SECONDS);
        this.frameNanos = now;
    }

    /**
     * Finishes drawing a frame, drawing the tooltip on top and dropping any input no widget used
     */
    public void end() {
        if (this.click != null) this.focused = null;

        final @Nullable String text = this.tooltip;
        if (text != null) this.drawTooltip(text);

        this.canvas().cursor(this.cursor);
        this.click = null;
        this.scroll = 0;
        this.canvas = null;
        this.clips.clear();
    }

    /**
     * @return the canvas of the frame being drawn
     * @throws IllegalStateException if no frame is being drawn
     */
    public Canvas canvas() {
        final @Nullable Canvas current = this.canvas;
        if (current == null) throw new IllegalStateException("No frame is being drawn");

        return current;
    }

    public String translate(String key, Object... arguments) {
        return this.platform.translate(key, arguments);
    }

    public void tooltip(String text) {
        this.tooltip = text;
    }

    public void cursor(Cursor cursor) {
        this.cursor = cursor;
    }

    /**
     * Restricts drawing and interaction to the given area until {@link #unclip()} is called
     */
    public void clip(Rect area) {
        this.clips.push(area);
        this.canvas().pushClip(area);
    }

    public void unclip() {
        this.clips.pop();
        this.canvas().popClip();
    }

    /**
     * @return whether the mouse is over the given area and not clipped away
     */
    public boolean hovered(Rect area) {
        return area.contains(this.mouseX, this.mouseY) && this.visible(this.mouseX, this.mouseY);
    }

    /**
     * Consumes the queued click if it landed on the given area
     * @return whether the area was clicked
     */
    public boolean clicked(Rect area) {
        final @Nullable Click current = this.click;
        if (current == null) return false;

        final float scale = this.canvas().pixelScale();
        final int x = (int) (current.pixelX() / scale);
        final int y = (int) (current.pixelY() / scale);
        if (!area.contains(x, y) || !this.visible(x, y)) return false;

        this.click = null;
        return true;
    }

    /**
     * Consumes the queued scroll if the mouse is over the given area
     * @return how far to scroll, positive when scrolling up
     */
    public double scrolled(Rect area) {
        if (!this.hovered(area)) return 0;

        final double amount = this.scroll;
        this.scroll = 0;

        return amount;
    }

    /**
     * Draws text with the top of its capital letters at the given position
     */
    public void text(String text, int x, int y, int color, TextStyle style) {
        final Canvas current = this.canvas();
        final Raster raster = Rasterizer.instance().text(text, style, current.pixelScale());

        current.image(raster, current.pixels(x) + raster.offsetX(), current.pixels(y) + raster.offsetY(), color);
    }

    public int textWidth(String text, TextStyle style) {
        return Rasterizer.instance().textWidth(text, style, this.canvas().pixelScale());
    }

    /**
     * Draws an icon {@link Icon#SIZE} units square tinted with the given color
     */
    public void icon(Icon icon, int x, int y, int color) {
        final Canvas current = this.canvas();
        current.image(Rasterizer.instance().icon(icon, current.pixelScale()), current.pixels(x), current.pixels(y), color);
    }

    /**
     * @return the y position to draw text at so its capital letters are vertically centered in the area
     */
    public int textY(Rect area, TextStyle style) {
        return area.y() + (area.height() - style.height()) / 2;
    }

    /**
     * Shortens text with an ellipsis so it fits within the given width
     */
    public String ellipsize(String text, int maxWidth, TextStyle style) {
        if (this.textWidth(text, style) <= maxWidth) return text;

        final int available = maxWidth - this.textWidth(ELLIPSIS, style);
        int length = text.length();

        while (length > 0 && this.textWidth(text.substring(0, length), style) > available) {
            length--;
        }

        return text.substring(0, length).stripTrailing() + ELLIPSIS;
    }

    /**
     * Draws text shortened to fit within the given width, showing the full text as a tooltip when it was shortened
     */
    public void truncated(String text, int x, int y, int maxWidth, int color, TextStyle style) {
        final String shown = this.ellipsize(text, maxWidth, style);
        this.text(shown, x, y, color, style);

        if (shown.equals(text)) return;
        if (this.hovered(new Rect(x, y, maxWidth, style.height()))) this.tooltip(text);
    }

    /**
     * @return whether the button was clicked
     */
    public boolean button(Rect area, String label, Tone tone) {
        final boolean hovered = this.hovered(area);
        final String shown = this.ellipsize(label, area.width() - 8, TextStyle.LABEL);
        final int x = area.x() + (area.width() - this.textWidth(shown, TextStyle.LABEL)) / 2;

        if (hovered) this.cursor(Cursor.POINTER);

        Shapes.rounded(this.canvas(), area, 4, hovered ? tone.hover() : tone.background(), tone.border());
        this.text(shown, x, this.textY(area, TextStyle.LABEL), tone.text(), TextStyle.LABEL);

        return this.clicked(area);
    }

    /**
     * @param tooltip the text to show while hovering the button, if any
     * @param enabled whether the button can be clicked
     * @return whether the button was clicked while enabled
     */
    public boolean button(Rect area, Icon icon, Tone tone, @Nullable String tooltip, boolean enabled) {
        final boolean hovered = this.hovered(area);
        final int background = enabled && hovered ? tone.hover() : tone.background();
        final Rect inner = area.center(Icon.SIZE, Icon.SIZE);

        Shapes.rounded(this.canvas(), area, 4, background, enabled ? tone.border() : Theme.DIVIDER);
        this.icon(icon, inner.x(), inner.y(), enabled ? tone.text() : Theme.TEXT_FAINT);

        if (hovered) {
            this.cursor(enabled ? Cursor.POINTER : Cursor.NOT_ALLOWED);
            if (tooltip != null) this.tooltip(tooltip);
        }

        return this.clicked(area) && enabled;
    }

    /**
     * Draws a switch right aligned and vertically centered in the area, sliding between states
     * @param key identifies the switch across frames so its animation can continue
     * @return whether the switch was clicked
     */
    public boolean toggle(Object key, Rect area, boolean enabled) {
        final float progress = this.toggleProgress(key, enabled);
        final float eased = progress * progress * (3 - 2 * progress);
        final Rect track = new Rect(area.right() - 26, area.centerY() - 6, 24, 13);
        final int knobX = Math.round(track.x() + 2 + (track.width() - 13) * eased);
        final Rect knob = new Rect(knobX, track.y() + 2, 9, 9);

        Shapes.rounded(this.canvas(), track, 6.5F, blend(Theme.TOGGLE_OFF, Theme.TOGGLE_ON, eased));
        Shapes.rounded(this.canvas(), knob, 4.5F, Theme.TOGGLE_KNOB);

        if (this.hovered(area)) this.cursor(Cursor.POINTER);
        return this.clicked(area);
    }

    /**
     * Moves the toggle with the given key towards its target state
     * @return how far the toggle is from off at 0 to on at 1
     */
    private float toggleProgress(Object key, boolean enabled) {
        final float target = enabled ? 1F : 0F;
        final float previous = this.toggles.getOrDefault(key, target);
        final float step = this.frameSeconds / TOGGLE_SECONDS;
        final float progress = previous < target
            ? Math.min(target, previous + step)
            : Math.max(target, previous - step);

        this.toggles.put(key, progress);
        return progress;
    }

    private static int blend(int from, int to, float amount) {
        int result = 0;

        for (int shift = 0; shift < 32; shift += 8) {
            final int start = (from >>> shift) & 0xFF;
            final int end = (to >>> shift) & 0xFF;
            final int channel = Math.round(start + (end - start) * amount);

            result |= channel << shift;
        }

        return result;
    }

    /**
     * Draws a pill shaped label with its left edge at x and vertically centered on y
     * @param dot whether to lead the label with a status dot
     * @return the width the badge took up
     */
    public int badge(int x, int centerY, int height, String label, TextStyle style, Tone tone, boolean dot) {
        final int padding = height / 2 - 1;
        final int dotSize = dot ? 6 : 0;
        final int textX = x + padding + (dot ? dotSize + 5 : 0);
        final int width = textX - x + this.textWidth(label, style) + padding;
        final Rect area = new Rect(x, centerY - height / 2, width, height);

        Shapes.rounded(this.canvas(), area, height / 2F, tone.background(), tone.border());
        if (dot) Shapes.rounded(this.canvas(), new Rect(x + padding, centerY - dotSize / 2, dotSize, dotSize), dotSize / 2F, tone.text());

        this.text(label, textX, this.textY(area, style), tone.text(), style);
        return width;
    }

    /**
     * Draws a single line text field, focusing it when clicked
     */
    public void textField(Rect area, TextInput input, String placeholder) {
        final boolean focused = this.focused == input;
        final int textX = area.x() + 7;
        final int textY = this.textY(area, TextStyle.SMALL);
        final int available = area.width() - 14;

        Shapes.rounded(this.canvas(), area, 4, Theme.INPUT, focused ? Theme.INPUT_FOCUSED_BORDER : Theme.INPUT_BORDER);

        if (input.value().isEmpty() && !focused) {
            this.text(this.ellipsize(placeholder, available, TextStyle.SMALL), textX, textY, Theme.TEXT_FAINT, TextStyle.SMALL);
        } else {
            this.fieldText(input.value(), textX, textY, available, focused);
        }

        if (this.hovered(area)) this.cursor(Cursor.TEXT);
        if (this.clicked(area)) this.focused = input;
    }

    private void fieldText(String value, int x, int y, int available, boolean focused) {
        int start = 0;

        while (start < value.length() && this.textWidth(value.substring(start), TextStyle.SMALL) > available) {
            start++;
        }

        final String shown = value.substring(start);
        this.text(shown, x, y, Theme.TEXT, TextStyle.SMALL);

        final boolean caretVisible = System.currentTimeMillis() / 500 % 2 == 0;
        if (!focused || !caretVisible) return;

        final int caretX = x + this.textWidth(shown, TextStyle.SMALL) + 1;
        this.canvas().fill(caretX, y - 2, 1, TextStyle.SMALL.height() + 4, Theme.TEXT);
    }

    private void drawTooltip(String text) {
        final Canvas current = this.canvas();
        final int width = this.textWidth(text, TextStyle.SMALL) + 14;
        final int height = TextStyle.SMALL.height() + 12;
        final int x = Math.min(this.mouseX + 10, current.width() - width - 4);
        final int y = this.mouseY + height + 14 > current.height() ? this.mouseY - height - 6 : this.mouseY + 14;
        final Rect area = new Rect(x, y, width, height);

        Shapes.rounded(current, area, 4, Tone.NEUTRAL.background(), Tone.NEUTRAL.border());
        this.text(text, x + 7, this.textY(area, TextStyle.SMALL), Theme.TEXT, TextStyle.SMALL);
    }

    private boolean visible(int x, int y) {
        for (final Rect clip : this.clips) {
            if (!clip.contains(x, y)) return false;
        }

        return true;
    }

    /**
     * A click waiting to be handed to a widget, in screen pixels
     * @author santio
     */
    private record Click(double pixelX, double pixelY) {}
}
