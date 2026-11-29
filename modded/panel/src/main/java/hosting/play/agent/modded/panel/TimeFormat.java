package hosting.play.agent.modded.panel;

import java.time.Duration;
import lombok.experimental.UtilityClass;

/**
 * Formats durations compactly for the host panel, such as {@code 1h 42m}
 * @author santio
 */
@UtilityClass
public class TimeFormat {

    /**
     * @param duration the duration to format
     * @return the duration in its two largest units, or seconds when under a minute
     */
    public String compact(Duration duration) {
        final long hours = duration.toHours();
        final int minutes = duration.toMinutesPart();

        if (hours > 0) return hours + "h " + minutes + "m";
        if (minutes > 0) return minutes + "m";

        return duration.toSecondsPart() + "s";
    }
}
