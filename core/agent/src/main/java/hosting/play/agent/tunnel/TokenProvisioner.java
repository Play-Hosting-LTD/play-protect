package hosting.play.agent.tunnel;

import hosting.play.agent.platform.AgentPlatform;
import hosting.play.agent.protect.ProtectClient;
import hosting.play.agent.protect.ProtectException;
import io.netty.channel.EventLoop;
import java.time.Duration;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import org.checkerframework.checker.nullness.qual.Nullable;
import org.slf4j.Logger;

/**
 * Finds or creates the tunnel token, must only be used from the agent's event loop
 * @author polar
 */
final class TokenProvisioner {
    private static final Duration RETRY_INTERVAL = Duration.ofSeconds(30);

    private @Nullable ScheduledFuture<?> retry;
    private boolean stopped;

    private final CompletableFuture<String> token = new CompletableFuture<>();

    private final AgentPlatform platform;
    private final ProtectClient protect;
    private final EventLoop loop;
    private final TunnelEvents events;
    private final Logger logger;

    TokenProvisioner(AgentPlatform platform, ProtectClient protect, EventLoop loop, TunnelEvents events) {
        this.platform = platform;
        this.protect = protect;
        this.loop = loop;
        this.events = events;
        this.logger = platform.logger();
    }

    /**
     * @return the token, once found or created
     */
    CompletableFuture<String> provision() {
        this.loop.execute(this::authenticate);
        return this.token;
    }

    void stop() {
        this.stopped = true;
        if (this.retry != null) this.retry.cancel(false);
    }

    private void authenticate() {
        if (this.stopped) return;

        final @Nullable String stored = this.platform.storage().token();
        if (stored == null || stored.isBlank()) {
            this.logger.info("No tunnel token is configured, creating a new tunnel");
            this.createTunnel();
            return;
        }

        if (!this.platform.replacesInvalidTunnel()) {
            this.token.complete(stored);
            return;
        }

        this.protect.tunnel(stored).whenCompleteAsync((tunnel, error) -> {
            if (this.stopped) return;

            final boolean invalid = error != null && Objects.equals(ProtectException.statusOf(error), ProtectException.UNAUTHORIZED);
            if (!invalid) {
                this.token.complete(stored);
                return;
            }

            this.logger.info("The stored tunnel no longer exists, creating a new tunnel");
            this.createTunnel();
        }, this.loop);
    }

    private void createTunnel() {
        if (this.stopped) return;

        this.protect.createTunnel(this.platform.tunnelTtl()).whenCompleteAsync((created, error) -> {
            if (this.stopped) return;

            if (error != null) {
                this.events.retrying("Failed to create a tunnel: " + ProtectException.unwrap(error).getMessage());
                this.retry = this.loop.schedule(this::createTunnel, RETRY_INTERVAL.toMillis(), TimeUnit.MILLISECONDS);
                return;
            }

            this.platform.storage().saveToken(created.token());
            this.logger.info("Created tunnel {}", created.id());

            this.token.complete(created.token());
        }, this.loop);
    }
}
