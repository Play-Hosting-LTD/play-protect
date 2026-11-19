package hosting.play.agent.modded.tunnel;

import hosting.play.agent.api.SunException;
import hosting.play.agent.api.TunnelInfo;
import hosting.play.agent.network.ServerConnectionInjector;
import hosting.play.agent.tunnel.TunnelAgent;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * A tunnel to a server running inside the game, lasting until it is closed and never reused afterwards
 * @author santio
 */
public final class TunnelSession implements AutoCloseable {
    private static final Logger LOGGER = LoggerFactory.getLogger("playhosting");
    private static final Duration STATUS_INTERVAL = Duration.ofSeconds(2);
    private static final Duration READY_TIMEOUT = Duration.ofSeconds(30);
    private static final String TIMEOUT_REASON = "play.hosting did not respond in time";

    private final ServerConnectionInjector injector = new ServerConnectionInjector();

    private final LocalServer server;
    private final TunnelAgent agent;
    private final ScheduledFuture<?> statusTask;

    /**
     * Hooks into the server's network and starts connecting the tunnel, blocking briefly while binding a local listener
     * @param server the server players are tunneled to
     * @throws IllegalStateException if the server's network could not be hooked into
     */
    public TunnelSession(LocalServer server) {
        this.inject(server);

        final ModdedPlatform platform = new ModdedPlatform(server, LOGGER, new MemoryStorage(), this.injector);

        this.server = server;
        this.agent = new TunnelAgent(platform);
        this.statusTask = this.agent.group().scheduleAtFixedRate(
            this::updateStatus,
            0,
            STATUS_INTERVAL.toMillis(),
            TimeUnit.MILLISECONDS
        );

        this.agent.start();
    }

    /**
     * @return a future completing with the tunnel once players can join through it, or exceptionally with the reason
     * it could not be opened
     */
    public CompletableFuture<TunnelInfo> ready() {
        return this.agent.ready()
            .orTimeout(READY_TIMEOUT.toMillis(), TimeUnit.MILLISECONDS)
            .exceptionallyCompose(error -> CompletableFuture.failedFuture(this.describe(error)));
    }

    /**
     * Disconnects the tunnel and releases its resources, blocking for a few seconds at most
     */
    @Override
    public void close() {
        this.statusTask.cancel(false);
        this.agent.shutdown();
        this.injector.close();
    }

    private void inject(LocalServer server) {
        try {
            this.injector.inject(server.channel());
        } catch (ReflectiveOperationException | RuntimeException error) {
            this.injector.close();
            throw new IllegalStateException("Failed to hook into the world's network: " + error.getMessage(), error);
        }
    }

    private Throwable describe(Throwable error) {
        final Throwable cause = SunException.unwrap(error);
        if (cause instanceof TimeoutException) return new IllegalStateException(TIMEOUT_REASON, cause);

        return cause;
    }

    private void updateStatus() {
        try {
            this.agent.updateStatus(this.server.status());
        } catch (RuntimeException error) {
            LOGGER.warn("Failed to capture the server status", error);
        }
    }
}
