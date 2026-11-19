package hosting.play.agent.tunnel;

import hosting.play.agent.api.AgentDetails;
import hosting.play.agent.api.Pop;
import hosting.play.agent.api.SunClient;
import hosting.play.agent.api.SunException;
import hosting.play.agent.api.Ticket;
import hosting.play.agent.api.TunnelInfo;
import hosting.play.agent.platform.AgentPlatform;
import hosting.play.agent.protocol.Frame;
import hosting.play.agent.protocol.FrameType;
import hosting.play.agent.protocol.Protocol;
import hosting.play.agent.protocol.message.Status;
import io.netty.channel.EventLoop;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.util.concurrent.DefaultThreadFactory;
import java.security.GeneralSecurityException;
import java.time.Duration;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import lombok.Getter;
import lombok.experimental.Accessors;
import org.checkerframework.checker.nullness.qual.Nullable;
import org.slf4j.Logger;

/**
 * The tunnel agent keeps a control connection to every PoP sun assigns to this tunnel, and bridges players to the
 * local server through them
 * @author santio
 */
@Accessors(fluent = true)
public final class TunnelAgent {
    static final String TOKEN_INVALID = "The tunnel token is invalid, it may have been rotated. Set a new token in the config, or clear it to create a new tunnel";
    static final String TUNNEL_SUSPENDED = "The tunnel is suspended";

    private static final Duration POLL_INTERVAL = Duration.ofMinutes(3);
    private static final Duration RETRY_INTERVAL = Duration.ofSeconds(30);
    private static final Duration SHUTDOWN_TIMEOUT = Duration.ofSeconds(2);

    @Getter private final AgentPlatform platform;
    @Getter private final EventLoopGroup group;
    @Getter private final Logger logger;

    @Getter private volatile @Nullable AgentDetails details;
    @Getter private volatile @Nullable Status status;
    @Getter private volatile @Nullable String failure;
    @Getter private volatile @Nullable PopTrust trust;

    private volatile @Nullable String token;
    private volatile @Nullable Status reportedStatus;
    private @Nullable ScheduledFuture<?> poll;

    private final CompletableFuture<TunnelInfo> ready = new CompletableFuture<>();
    private final Map<String, PopConnection> connections = new ConcurrentHashMap<>();

    private final EventLoop loop;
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
            this.running = true;
            this.failure = null;
            this.authenticate();
        });
    }

    /**
     * Disconnects from every PoP and releases all resources, the agent cannot be started again afterwards
     */
    public void shutdown() {
        this.ready.cancel(false);

        this.loop.submit(() -> {
            this.running = false;
            this.cancelPoll();
            this.closeAll();
        }).awaitUninterruptibly(SHUTDOWN_TIMEOUT.toMillis());

        this.group.shutdownGracefully(0, SHUTDOWN_TIMEOUT.toMillis(), TimeUnit.MILLISECONDS)
            .awaitUninterruptibly(SHUTDOWN_TIMEOUT.toMillis() * 2);

        this.sun.close();
    }

    /**
     * Completes with the tunnel once the first PoP accepts the agent, or exceptionally on the first error before that,
     * the agent itself keeps retrying until it is shut down
     * @return a future completing with the tunnel players can join through
     */
    public CompletableFuture<TunnelInfo> ready() {
        return this.ready.copy();
    }

    /**
     * Updates the status PoPs answer server list pings with, only sending it on if it changed
     * @param status the current status of the server
     */
    public void updateStatus(Status status) {
        final @Nullable Status previous = this.reportedStatus;
        if (status.equals(previous)) return;

        if (previous == null || previous.bedrock().state() != status.bedrock().state()) {
            this.logBedrock(status.bedrock());
        }

        final Status fitted = this.fit(status);
        this.reportedStatus = status;
        this.status = fitted;

        this.connections.values().forEach(connection -> connection.sendStatus(fitted));
    }

    private void logBedrock(Status.Bedrock bedrock) {
        switch (bedrock.state()) {
            case READY -> this.logger.info("Bedrock players can join through port {}", bedrock.port());
            case STARTING -> this.logger.info("Waiting for {} to start its Bedrock listener", bedrock.software());
            case DISABLED -> this.logger.warn("{} is installed but not enabled, Bedrock players cannot join", bedrock.software());
            case MISSING -> this.logger.info("Geyser is not installed, Bedrock players cannot join");
        }
    }

    private Status fit(Status status) {
        final int size = Frame.json(FrameType.STATUS, status).payload().length;
        if (size <= Protocol.MAX_JSON_PAYLOAD || status.favicon() == null) return status;

        this.logger.warn("The server icon is too large to send to play.hosting, players will see the default icon");
        return new Status(status.online(), status.max(), status.motd(), status.description(), status.version(), null, status.bedrock());
    }

    /**
     * @return a snapshot of every PoP the agent is assigned to, sorted by name
     */
    public List<PopSnapshot> pops() {
        return this.connections.values().stream()
            .map(connection -> new PopSnapshot(connection.pop().displayName(), connection.connected()))
            .sorted(Comparator.comparing(PopSnapshot::name))
            .toList();
    }

    CompletableFuture<Ticket> ticket(String pop) {
        final String current = Objects.requireNonNull(this.token, "agent is not authenticated");
        return this.sun.ticket(current, pop);
    }

    void fail(String reason) {
        this.loop.execute(() -> {
            if (!this.running) return;

            this.running = false;
            this.failure = reason;
            this.logger.error(reason);
            this.ready.completeExceptionally(new IllegalStateException(reason));

            this.cancelPoll();
            this.closeAll();
        });
    }

    /**
     * Logs a failure the agent recovers from by retrying, failing {@link #ready()} if the tunnel was never ready
     * @param reason the reason shown to the user
     */
    void retrying(String reason) {
        this.logger.warn(reason);
        this.ready.completeExceptionally(new IllegalStateException(reason));
    }

    void connected() {
        final @Nullable AgentDetails current = this.details;
        if (current != null) this.ready.complete(current.tunnel());
    }

    void drop(PopConnection connection) {
        this.connections.remove(connection.pop().id(), connection);
        connection.close();
    }

    private void authenticate() {
        if (!this.running) return;

        final @Nullable String stored = this.platform.storage().token();
        if (stored != null && !stored.isBlank()) {
            this.token = stored;
            this.refresh();
            return;
        }

        this.logger.info("No tunnel token is configured, creating a new tunnel");
        this.sun.createTunnel().whenCompleteAsync((created, error) -> {
            if (!this.running) return;

            if (error != null) {
                this.retrying("Failed to create a tunnel: " + SunException.unwrap(error).getMessage());
                this.schedule(this::authenticate, RETRY_INTERVAL);
                return;
            }

            this.platform.storage().saveToken(created.token());
            this.token = created.token();
            this.logger.info("Created tunnel {}", created.id());

            this.refresh();
        }, this.loop);
    }

    private void refresh() {
        this.poll = null;

        final @Nullable String current = this.token;
        if (!this.running || current == null) return;

        this.sun.details(current).whenCompleteAsync((details, error) -> {
            if (!this.running) return;

            if (error != null) {
                this.refreshFailed(error);
                return;
            }

            this.apply(details);
            this.schedule(this::refresh, POLL_INTERVAL);
        }, this.loop);
    }

    private void refreshFailed(Throwable error) {
        final int status = Objects.requireNonNullElse(SunException.statusOf(error), 0);
        switch (status) {
            case SunException.UNAUTHORIZED -> this.fail(TOKEN_INVALID);
            case SunException.SUSPENDED -> this.fail(TUNNEL_SUSPENDED);
            default -> {
                this.retrying("Failed to reach sun: " + SunException.unwrap(error).getMessage());
                this.schedule(this::refresh, RETRY_INTERVAL);
            }
        }
    }

    private void apply(AgentDetails details) {
        final @Nullable AgentDetails previous = this.details;
        this.details = details;

        final String hostname = details.tunnel().hostname();
        if (previous == null || !previous.tunnel().hostname().equals(hostname)) {
            this.logger.info("Players can join at {}", hostname);
        }

        final boolean exposed = details.warningList().contains(AgentDetails.ORIGIN_EXPOSED);
        final boolean wasExposed = previous != null && previous.warningList().contains(AgentDetails.ORIGIN_EXPOSED);
        if (exposed && !wasExposed) {
            this.logger.warn(
                "Your server is reachable directly from the internet on port {}, players can bypass the tunnel. Consider closing the port in your firewall",
                this.platform.javaPort()
            );
        }

        if (this.loadTrust(details.certificateAuthority())) this.reconcile(details.popList());
    }

    private boolean loadTrust(@Nullable String authority) {
        final @Nullable PopTrust current = this.trust;
        if (current != null && Objects.equals(current.authority(), authority)) return true;

        try {
            this.trust = PopTrust.create(authority);
            return true;
        } catch (GeneralSecurityException error) {
            this.logger.error("Failed to load the PoP certificate authority: {}", error.getMessage());
            return current != null;
        }
    }

    private void reconcile(List<Pop> pops) {
        final Map<String, Pop> assigned = new HashMap<>();
        for (final Pop pop : pops) {
            assigned.putIfAbsent(pop.id(), pop);
        }

        for (final PopConnection connection : List.copyOf(this.connections.values())) {
            if (assigned.containsKey(connection.pop().id())) continue;

            this.logger.info("Disconnecting from PoP {}, it is no longer assigned", connection.pop().displayName());
            this.drop(connection);
        }

        for (final Pop pop : assigned.values()) {
            this.connections.computeIfAbsent(pop.id(), id -> {
                final PopConnection connection = new PopConnection(this, pop);
                connection.start();
                return connection;
            });
        }
    }

    private void schedule(Runnable task, Duration delay) {
        this.cancelPoll();
        this.poll = this.loop.schedule(task, delay.toMillis(), TimeUnit.MILLISECONDS);
    }

    private void cancelPoll() {
        if (this.poll != null) this.poll.cancel(false);
        this.poll = null;
    }

    private void closeAll() {
        for (final PopConnection connection : this.connections.values()) {
            connection.close();
        }

        this.connections.clear();
    }

    /**
     * A snapshot of the connection to a single PoP
     * @param name the name of the PoP
     * @param connected whether the control connection is established
     * @author santio
     */
    public record PopSnapshot(String name, boolean connected) {}
}
