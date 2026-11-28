package hosting.play.agent.tunnel;

import hosting.play.agent.api.JoinToken;
import hosting.play.agent.api.SunClient;
import hosting.play.agent.api.SunException;
import hosting.play.agent.api.TunnelInfo;
import hosting.play.agent.platform.AgentPlatform;
import io.netty.channel.EventLoop;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.util.concurrent.DefaultThreadFactory;
import java.net.http.WebSocket;
import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.experimental.Accessors;
import org.checkerframework.checker.nullness.qual.Nullable;
import org.slf4j.Logger;

/**
 * The tunnel agent keeps a single connection to play.hosting central open, and links every player central sends to
 * the local server
 * @author santio
 */
@Accessors(fluent = true)
public final class TunnelAgent {
    static final String TOKEN_INVALID = "The tunnel token is invalid, it may have been rotated. Set a new token in the config, or clear it to create a new tunnel";
    static final String TOKEN_REJECTED = "play.hosting keeps rejecting the connection token, please try again later";
    static final String TUNNEL_SUSPENDED = "The tunnel is suspended";
    static final String REPLACED = "Another server connected with the same tunnel token and took over the tunnel, every server needs its own tunnel";
    static final String HOSTNAME_NOT_ALLOWED = "play.hosting does not allow this tunnel to use its hostname";

    private static final Duration RETRY_INTERVAL = Duration.ofSeconds(30);
    private static final Duration SHUTDOWN_TIMEOUT = Duration.ofSeconds(2);

    @Getter private final AgentPlatform platform;
    @Getter private final EventLoopGroup group;
    @Getter private final Logger logger;

    @Getter private volatile AgentState state = AgentState.STOPPED;
    @Getter private volatile @Nullable String hostname;
    @Getter private volatile @Nullable String failure;
    @Getter private volatile @Nullable Duration latency;

    private volatile @Nullable String token;
    private @Nullable ScheduledFuture<?> retry;
    private @Nullable CentralConnection central;
    private @Nullable SunConnection socket;

    private final CompletableFuture<String> ready = new CompletableFuture<>();
    private final List<Consumer<AgentState>> listeners = new CopyOnWriteArrayList<>();

    @Getter(AccessLevel.PACKAGE) private final EventLoop loop;
    private final SunClient sun;
    private boolean running;

    public TunnelAgent(AgentPlatform platform) {
        final int threads = Math.clamp(Runtime.getRuntime().availableProcessors(), 2, 4);

        this.platform = platform;
        this.logger = platform.logger();
        this.group = new NioEventLoopGroup(threads, new DefaultThreadFactory("playhosting-agent", true));
        this.loop = this.group.next();
        this.sun = new SunClient(platform.storage().apiUrl(), platform.software());
    }

    /**
     * Starts the agent, creating a tunnel first if no token is configured
     */
    public void start() {
        this.loop.execute(() -> {
            if (this.running) return;

            this.running = true;
            this.failure = null;
            this.transition(AgentState.CONNECTING);
            this.authenticate();
        });
    }

    /**
     * Disconnects from play.hosting and releases all resources, the agent cannot be started again afterwards
     */
    public void shutdown() {
        this.ready.cancel(false);

        this.loop.submit(() -> {
            this.running = false;
            this.listeners.clear();
            this.transition(AgentState.STOPPED);
            this.stopTasks();
        }).awaitUninterruptibly(SHUTDOWN_TIMEOUT.toMillis());

        this.group.shutdownGracefully(0, SHUTDOWN_TIMEOUT.toMillis(), TimeUnit.MILLISECONDS)
            .awaitUninterruptibly(SHUTDOWN_TIMEOUT.toMillis() * 2);

        this.sun.close();
    }

    /**
     * Completes with the hostname once central accepts the agent, or exceptionally on the first error before that,
     * the agent itself keeps retrying until it is shut down
     * @return a future completing with the hostname players can join through
     */
    public CompletableFuture<String> ready() {
        return this.ready.copy();
    }

    /**
     * Registers a listener called on the agent's event loop whenever its state changes, must not block
     * @param listener the listener to call with the new state
     */
    public void onStateChange(Consumer<AgentState> listener) {
        this.listeners.add(listener);
    }

    /**
     * Requests a fresh join token from sun for the next connection to central
     * @return the issued join token
     */
    CompletableFuture<JoinToken> join() {
        final String current = Objects.requireNonNull(this.token, "agent is not authenticated");
        return this.sun.join(current);
    }

    /**
     * Fetches the tunnel the agent is authenticated as
     * @return the current tunnel
     */
    CompletableFuture<TunnelInfo> tunnel() {
        final String current = Objects.requireNonNull(this.token, "agent is not authenticated");
        return this.sun.tunnel(current);
    }

    /**
     * Opens the agent websocket to sun
     * @param listener the listener receiving the messages sun sends
     * @return the opened websocket
     */
    CompletableFuture<WebSocket> connectSocket(WebSocket.Listener listener) {
        final String current = Objects.requireNonNull(this.token, "agent is not authenticated");
        return this.sun.connect(current, listener);
    }

    /**
     * Stops the agent for good after an error it cannot recover from by retrying
     * @param state the state describing the error
     * @param reason the reason shown to the user
     */
    void fail(AgentState state, String reason) {
        this.loop.execute(() -> {
            if (!this.running) return;

            this.running = false;
            this.failure = reason;
            this.logger.error(reason);
            this.transition(state);
            this.ready.completeExceptionally(new IllegalStateException(reason));

            this.stopTasks();
        });
    }

    /**
     * Stops the agent if sun rejected the tunnel token or the tunnel is suspended
     * @param error the error a sun request failed with
     * @return whether the agent was stopped
     */
    boolean rejectedBySun(Throwable error) {
        final int status = Objects.requireNonNullElse(SunException.statusOf(error), 0);

        switch (status) {
            case SunException.UNAUTHORIZED -> this.fail(AgentState.UNAUTHORIZED, TOKEN_INVALID);
            case SunException.SUSPENDED -> this.fail(AgentState.SUSPENDED, TUNNEL_SUSPENDED);
            default -> {
                return false;
            }
        }

        return true;
    }

    /**
     * Logs a failure the agent recovers from by retrying, failing {@link #ready()} if the tunnel was never ready
     * @param reason the reason shown to the user
     */
    void retrying(String reason) {
        this.logger.warn(reason);
        this.ready.completeExceptionally(new IllegalStateException(reason));
    }

    /**
     * Called once central accepted a connection
     * @param hostname the hostname players join with
     */
    void connected(String hostname) {
        if (!this.running) return;

        if (!hostname.equals(this.hostname)) this.logger.info("Players can join at {}", hostname);
        this.hostname = hostname;

        this.ready.complete(hostname);
        this.transition(AgentState.CONNECTED);
    }

    /**
     * Called once an accepted connection to central was lost, before reconnecting
     */
    void disconnected() {
        if (this.running) this.transition(AgentState.RECONNECTING);
    }

    /**
     * Called whenever central answers a ping sent on an accepted connection
     * @param latency the round trip time of the ping
     */
    void measured(Duration latency) {
        this.latency = latency;
    }

    private void transition(AgentState state) {
        if (this.state == state) return;

        this.state = state;
        if (state != AgentState.CONNECTED) this.latency = null;

        for (final Consumer<AgentState> listener : this.listeners) {
            try {
                listener.accept(state);
            } catch (RuntimeException error) {
                this.logger.warn("A tunnel state listener failed", error);
            }
        }
    }

    private void authenticate() {
        if (!this.running) return;

        final @Nullable String stored = this.platform.storage().token();
        if (stored == null || stored.isBlank()) {
            this.logger.info("No tunnel token is configured, creating a new tunnel");
            this.createTunnel();
            return;
        }

        this.token = stored;

        if (!this.platform.replacesInvalidTunnel()) {
            this.begin();
            return;
        }

        this.sun.tunnel(stored).whenCompleteAsync((tunnel, error) -> {
            if (!this.running) return;

            final boolean invalid = error != null && Objects.equals(SunException.statusOf(error), SunException.UNAUTHORIZED);
            if (!invalid) {
                this.begin();
                return;
            }

            this.logger.info("The stored tunnel no longer exists, creating a new tunnel");
            this.createTunnel();
        }, this.loop);
    }

    private void createTunnel() {
        if (!this.running) return;

        this.sun.createTunnel(this.platform.tunnelTtl()).whenCompleteAsync((created, error) -> {
            if (!this.running) return;

            if (error != null) {
                this.retrying("Failed to create a tunnel: " + SunException.unwrap(error).getMessage());
                this.retry = this.loop.schedule(this::createTunnel, RETRY_INTERVAL.toMillis(), TimeUnit.MILLISECONDS);
                return;
            }

            this.platform.storage().saveToken(created.token());
            this.token = created.token();
            this.logger.info("Created tunnel {}", created.id());

            this.begin();
        }, this.loop);
    }

    private void begin() {
        final CentralConnection connection = new CentralConnection(this);
        final SunConnection socket = new SunConnection(this);

        this.central = connection;
        this.socket = socket;

        socket.start();
        connection.start();
    }

    private void stopTasks() {
        if (this.retry != null) this.retry.cancel(false);
        if (this.central != null) this.central.close();
        if (this.socket != null) this.socket.close();

        this.retry = null;
        this.central = null;
        this.socket = null;
    }
}
