package hosting.play.agent.modded.ui.style;

import java.awt.Color;
import lombok.Getter;
import lombok.experimental.Accessors;

/**
 * The meaning a tag or status carries, setting the color of its text and the tint behind it
 * @author polar
 */
@Getter
@Accessors(fluent = true)
public enum Tone {
    NEUTRAL(Theme.TEXT_HIGHLIGHT, Theme.COMPONENT_HIGHLIGHT),
    MUTED(Theme.TEXT_MUTED, Theme.COMPONENT_BACKGROUND),
    ACCENT(Theme.ACCENT, Theme.COMPONENT_SELECTED),
    SUCCESS(Theme.ONLINE, Theme.rgb(0x13261A)),
    WARNING(Theme.ORANGE, Theme.rgb(0x2C1D0E)),
    DANGER(Theme.RED, Theme.rgb(0x2C1312)),
    ;

    private final Color text;
    private final Color background;

    Tone(Color text, Color background) {
        this.text = text;
        this.background = background;
    }
}
