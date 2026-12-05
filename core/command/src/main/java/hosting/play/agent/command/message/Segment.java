package hosting.play.agent.command.message;

import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * A run of text in a message sharing one style
 * @param text the text shown
 * @param color the color of the text
 * @param bold whether the text is bold
 * @param click what clicking the text does, or null if nothing
 * @param hover the text shown when hovering, or null if none
 * @author polar
 */
public record Segment(String text, MessageColor color, boolean bold, @Nullable Click click, @Nullable String hover) {

    /**
     * What clicking a segment does
     * @param action the kind of action
     * @param value the text copied, command run or link opened
     * @author polar
     */
    public record Click(Action action, String value) {

        public enum Action {
            COPY,
            RUN,
            OPEN,
        }
    }
}
