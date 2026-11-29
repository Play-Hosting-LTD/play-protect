package hosting.play.agent.tunnel.retry;

import java.time.Duration;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Exponential backoff with random jitter, 1 second doubling up to 30 seconds
 * @author santio
 */
public final class Backoff {
    private static final long INITIAL_MILLIS = 1_000;
    private static final long MAXIMUM_MILLIS = 30_000;
    private static final int MAXIMUM_EXPONENT = 5;

    private int attempts;

    /**
     * @return the delay before the next attempt
     */
    public Duration next() {
        final int exponent = Math.min(this.attempts, MAXIMUM_EXPONENT);
        final long ceiling = Math.min(MAXIMUM_MILLIS, INITIAL_MILLIS << exponent);
        final long delay = ThreadLocalRandom.current().nextLong(ceiling / 2, ceiling + 1);

        this.attempts++;
        return Duration.ofMillis(delay);
    }

    public void reset() {
        this.attempts = 0;
    }
}
