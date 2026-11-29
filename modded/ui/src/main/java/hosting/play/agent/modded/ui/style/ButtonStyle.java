package hosting.play.agent.modded.ui.style;

import java.awt.Color;

/**
 * The colors of a button, which brightens and gains a gold outline while hovered
 * @author polar
 */
public enum ButtonStyle {
    NEUTRAL(Theme.rgb(0x3A3833), Theme.rgb(0x4E4B44)),
    SELECTED(Theme.rgb(0x6E5D33), Theme.rgb(0x8E7944)),
    SUCCESS(Theme.rgb(0x2D6A42), Theme.rgb(0x3A8454)),
    WARNING(Theme.rgb(0x7A4A1C), Theme.rgb(0x97602A)),
    DANGER(Theme.rgb(0x8E3A36), Theme.rgb(0xA94741)),
    ;

    private static final Color OUTLINE = Theme.rgb(0x100F0D);
    private static final Color HOVER_OUTLINE = Theme.ACCENT;
    private static final Color DISABLED_FILL = Theme.rgb(0x262522);
    private static final Color DISABLED_OUTLINE = OUTLINE;

    private final Color fill;
    private final Color hoverFill;

    ButtonStyle(Color fill, Color hoverFill) {
        this.fill = fill;
        this.hoverFill = hoverFill;
    }

    public Color fill(State state) {
        return switch (state) {
            case IDLE -> this.fill;
            case HOVERED -> this.hoverFill;
            case DISABLED -> DISABLED_FILL;
        };
    }

    public Color outline(State state) {
        return switch (state) {
            case IDLE -> OUTLINE;
            case HOVERED -> HOVER_OUTLINE;
            case DISABLED -> DISABLED_OUTLINE;
        };
    }

    public Color content(State state) {
        return state == State.DISABLED ? Theme.TEXT_DISABLED : Theme.TEXT_HIGHLIGHT;
    }

    /**
     * What a button is currently doing
     * @author polar
     */
    public enum State {
        IDLE,
        HOVERED,
        DISABLED,
        ;

        public static State of(boolean hovered, boolean enabled) {
            if (!enabled) return DISABLED;
            return hovered ? HOVERED : IDLE;
        }
    }
}
