package hosting.play.agent.command.message;

import java.util.ArrayList;
import java.util.List;

/**
 * A chat message independent of the platform it is sent on
 * @param segments the styled runs of text, in order
 * @author polar
 */
public record Message(List<Segment> segments) {

    public static Builder builder() {
        return new Builder();
    }

    /**
     * @return a message made of a single run of text
     */
    public static Message of(String text, MessageColor color) {
        return builder().text(text, color).build();
    }

    /**
     * Builds a {@link Message}
     * @author polar
     */
    public static final class Builder {
        private final List<Segment> segments = new ArrayList<>();

        public Builder text(String text, MessageColor color) {
            this.segments.add(new Segment(text, color, false, null, null));
            return this;
        }

        public Builder bold(String text, MessageColor color) {
            this.segments.add(new Segment(text, color, true, null, null));
            return this;
        }

        /**
         * Adds text the sender can click to copy
         */
        public Builder copyable(String text, MessageColor color) {
            this.segments.add(new Segment(text, color, false, new Segment.Click(Segment.Click.Action.COPY, text), "Click to copy"));
            return this;
        }

        /**
         * Adds text the sender can click to run a command
         * @param command the command to run, including the leading slash
         */
        public Builder command(String text, MessageColor color, String command) {
            this.segments.add(new Segment(text, color, false, new Segment.Click(Segment.Click.Action.RUN, command), "Click to run " + command));
            return this;
        }

        /**
         * Adds text the sender can click to open a link in their browser
         * @param url the link to open
         */
        public Builder link(String text, MessageColor color, String url) {
            this.segments.add(new Segment(text, color, false, new Segment.Click(Segment.Click.Action.OPEN, url), "Click to open in your browser"));
            return this;
        }

        public Builder newline() {
            return this.text("\n", MessageColor.TEXT);
        }

        public Message build() {
            return new Message(List.copyOf(this.segments));
        }
    }
}
