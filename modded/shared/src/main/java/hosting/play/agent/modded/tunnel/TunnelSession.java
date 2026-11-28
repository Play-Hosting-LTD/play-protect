package hosting.play.agent.modded.tunnel;

import hosting.play.agent.api.SunException;
import hosting.play.agent.network.ServerConnectionInjector;
import hosting.play.agent.tunnel.AgentState;
import hosting.play.agent.tunnel.TunnelAgent;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Consumer;
import org.checkerframework.checker.nullness.qual.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * A tunnel to a server running inside the game, every world reuses the same tunnel through the stored token
 * @author santio
 */
public final class TunnelSession implements AutoCloseable {
    private static final Logger LOGGER = LoggerFactory.getLogger("playhosting");
    private static final Duration READY_TIMEOUT = Duration.ofSeconds(30);
    private static final String TIMEOUT_REASON = "play.hosting did not respond in time";

    private final ServerConnectionInjector injector = new ServerConnectionInjector();

    private final TunnelAgent agent;

    /**
     * Hooks into the server's network and starts connecting the tunnel, blocking briefly while binding a local listener
     * @param server the server players are tunneled to
     * @throws IllegalStateException if the server's network could not be hooked into
     */
    public TunnelSession(LocalServer server) {
        this.inject(server);

        final FileStorage storage = new FileStorage(server.gameDirectory(), LOGGER);
        final ModdedPlatform platform = new ModdedPlatform(server, LOGGER, storage, this.injector);

        this.agent = new TunnelAgent(platform);
        this.agent.start();
    }

    /**
     * @return a future completing with the hostname once players can join through the tunnel, or exceptionally with
     * the reason it could not be opened
     */
    public CompletableFuture<String> ready() {
        return this.agent.ready()
            .orTimeout(READY_TIMEOUT.toMillis(), TimeUnit.MILLISECONDS)
            .exceptionallyCompose(error -> CompletableFuture.failedFuture(this.describe(error)));
    }

    /**
     * Registers a listener called off the game threads whenever the state of the tunnel changes
     * @param listener the listener to call with the new state
     */
    public void onStateChange(Consumer<AgentState> listener) {
        this.agent.onStateChange(listener);
    }

    /**
     * @return the current state of the tunnel
     */
    public AgentState state() {
        return this.agent.state();
    }

    /**
     * @return the hostname players currently join with, or null if the tunnel was never ready
     */
    public @Nullable String hostname() {
        return this.agent.hostname();
    }

    /**
     * @return the round trip time to play.hosting, or null if it is not connected or has not been measured yet
     */
    public @Nullable Duration latency() {
        return this.agent.latency();
    }

    /**
     * @return the reason the tunnel stopped, or null if it has not given up
     */
    public @Nullable String failure() {
        return this.agent.failure();
    }

    /**
     * Disconnects the tunnel and releases its resources, blocking for a few seconds at most
     */
    @Override
    public void close() {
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
}
