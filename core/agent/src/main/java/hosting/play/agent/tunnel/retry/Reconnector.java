package hosting.play.agent.tunnel.retry;

import io.netty.channel.EventLoop;
import java.time.Duration;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import org.checkerframework.checker.nullness.qual.Nullable;
import org.slf4j.Logger;

/**
 * Schedules reconnect attempts with backoff, must only be used from the connection's event loop
 * @author polar
 */
public final class Reconnector {
    private @Nullable ScheduledFuture<?> pending;
    private boolean stopped;

    private final Backoff backoff = new Backoff();

    private final Logger logger;
    private final EventLoop loop;
    private final String target;
    private final Runnable connect;

    public Reconnector(Logger logger, EventLoop loop, String target, Runnable connect) {
        this.logger = logger;
        this.loop = loop;
        this.target = target;
        this.connect = connect;
    }

    /**
     * @return whether the connection was stopped for good
     */
    public boolean stopped() {
        return this.stopped;
    }

    /**
     * Schedules the next attempt after the backoff delay, unless one is already scheduled
     */
    public void retry() {
        if (this.stopped || this.pending != null) return;

        final Duration delay = this.backoff.next();
        this.logger.debug("Reconnecting to {} in {}ms", this.target, delay.toMillis());
        this.pending = this.loop.schedule(this::attempt, delay.toMillis(), TimeUnit.MILLISECONDS);
    }

    /**
     * Resets the backoff once a connection succeeded
     */
    public void reset() {
        this.backoff.reset();
    }

    /**
     * Cancels the scheduled attempt and prevents any further ones
     */
    public void stop() {
        this.stopped = true;
        if (this.pending != null) this.pending.cancel(false);
    }

    private void attempt() {
        this.pending = null;
        if (!this.stopped) this.connect.run();
    }
}
