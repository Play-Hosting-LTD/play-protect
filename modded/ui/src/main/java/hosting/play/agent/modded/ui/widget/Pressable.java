package hosting.play.agent.modded.ui.widget;

import gg.essential.elementa.events.UIClickEvent;
import hosting.play.agent.modded.ui.style.ButtonStyle;

/**
 * A flat button that reacts to hover and left clicks
 * @author polar
 */
public abstract class Pressable extends Surface {
    private static final int LEFT_BUTTON = 0;

    private Runnable action = () -> {};
    private ButtonStyle style;
    private boolean enabled = true;
    private boolean hovered;

    protected Pressable(ButtonStyle style) {
        this.style = style;

        this.onMouseEnterRunnable(() -> this.hover(true));
        this.onMouseLeaveRunnable(() -> this.hover(false));
        this.onMouseClickConsumer(this::clicked);
    }

    /**
     * @param action what to run when this is clicked while enabled
     */
    public final void onClick(Runnable action) {
        this.action = action;
    }

    /**
     * @param style the colors of the button
     * @param enabled whether the button can be clicked
     */
    protected final void restyle(ButtonStyle style, boolean enabled) {
        if (style == this.style && enabled == this.enabled) return;

        this.style = style;
        this.enabled = enabled;
        this.repaint();
    }

    protected final void repaint() {
        final ButtonStyle.State state = ButtonStyle.State.of(this.hovered, this.enabled);

        this.paint(this.style.fill(state), this.style.outline(state));
        this.paintContent(this.style.content(state));
    }

    /**
     * @param color the color the label or icon should be drawn in
     */
    protected abstract void paintContent(java.awt.Color color);

    private void hover(boolean hovered) {
        this.hovered = hovered;
        this.repaint();
    }

    private void clicked(UIClickEvent event) {
        if (event.getMouseButton() != LEFT_BUTTON || !this.enabled) return;

        this.action.run();
    }
}
