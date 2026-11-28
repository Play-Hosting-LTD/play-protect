package hosting.play.agent.modded.ui;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;

/**
 * How a piece of text is drawn
 * @author santio
 */
@Getter
@Accessors(fluent = true)
@RequiredArgsConstructor
public enum TextStyle {
    TITLE("pixelify_sans/bold.ttf", 20, 0.7F),
    BOLD("inter/semibold.ttf", 11, 0.727F),
    REGULAR("inter/regular.ttf", 11, 0.727F),
    SMALL("inter/regular.ttf", 9, 0.727F),
    LABEL("inter/semibold.ttf", 8, 0.727F),
    MONO("jetbrains_mono/medium.ttf", 13, 0.73F),
    MONO_SMALL("jetbrains_mono/medium.ttf", 9, 0.73F),
    ;

    private final String font;
    private final int size;
    private final float capHeight;

    /**
     * @return the height of a capital letter rounded to whole units, which text is vertically aligned by
     */
    public int height() {
        return Math.round(this.size * this.capHeight);
    }
}
