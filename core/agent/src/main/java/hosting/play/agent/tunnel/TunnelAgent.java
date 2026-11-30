package hosting.play.agent.tunnel;

import hosting.play.agent.platform.AgentPlatform;
import hosting.play.agent.platform.LocalBackend;
import hosting.play.agent.protect.ProtectClient;
import hosting.play.agent.protect.ProtectSession;
import hosting.play.agent.tunnel.central.CentralConnection;
import hosting.play.agent.tunnel.protect.ProtectConnection;
import hosting.play.agent.tunnel.session.SessionLinker;
import io.netty.channel.EventLoop;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.util.concurrent.DefaultThreadFactory;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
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
    private static final Duration SHUTDOWN_TIMEOUT = Duration.ofSeconds(2);

    @Getter private volatile AgentState state = AgentState.STOPPED;
    @Getter private volatile @Nullable String hostname;
    @Getter private volatile @Nullable String failure;
    @Getter private volatile @Nullable Duration latency;

    private @Nullable TokenProvisioner provisioner;
    private @Nullable CentralConnection central;
    private @Nullable ProtectConnection socket;

    private final CompletableFuture<String> ready = new CompletableFuture<>();
    private final List<Consumer<AgentState>> listeners = new CopyOnWriteArrayList<>();
    private final List<CompletableFuture<AgentState>> settling = new ArrayList<>();
    private final TunnelEvents events = new Events();

    private final AgentPlatform platform;
    private final LocalBackend backend;
    private final Logger logger;
    private final EventLoopGroup group;
    private final EventLoop loop;
    private ProtectClient protect;
    private String apiUrl;
    private boolean started;
    private boolean running;

    public TunnelAgent(AgentPlatform platform, LocalBackend backend) {
        final int threads = Math.clamp(Runtime.getRuntime().availableProcessors(), 2, 4);

        this.platform = platform;
        this.backend = backend;
        this.logger = platform.logger();
        this.group = new NioEventLoopGroup(threads, new DefaultThreadFactory("playhosting-agent", true));
        this.loop = this.group.next();
        this.apiUrl = platform.storage().apiUrl();
        this.protect = new ProtectClient(this.apiUrl, platform.software());
    }

    /**
     * Starts the agent, creating a tunnel first if no token is configured
     */
    public void start() {
        this.loop.execute(() -> {
            this.started = true;
            this.begin();
        });
    }

    /**
     * Disconnects from play.hosting and connects again, also recovering from a failure
     * @return a future completing with the state the agent settles in, once connected, failed or stopped
     */
    public CompletableFuture<AgentState> restart() {
        return this.settle(this::restartNow);
    }

    /**
     * Forgets the tunnel token and connects with a newly created tunnel, so players join through a new hostname
     * @return a future completing with the state the agent settles in, once connected, failed or stopped
     */
    public CompletableFuture<AgentState> reset() {
        return this.settle(() -> {
            this.platform.storage().clearToken();
            this.hostname = null;
            return this.restartNow();
        });
    }

    /**
     * Reloads the stored settings and connects again with them
     * @return a future completing with the state the agent settles in, once connected, failed or stopped
     */
    public CompletableFuture<AgentState> reload() {
        return this.settle(() -> {
            try {
                this.platform.storage().reload();
            } catch (RuntimeException error) {
                this.logger.error("Failed to reload the settings", error);
                return false;
            }

            return this.restartNow();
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

        this.protect.close();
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

    private void begin() {
        if (this.running) return;

        this.running = true;
        this.failure = null;
        this.transition(AgentState.CONNECTING);

        final TokenProvisioner provisioner = new TokenProvisioner(this.platform, this.protect, this.loop, this.events);
        this.provisioner = provisioner;
        provisioner.provision().thenAcceptAsync(token -> {
            if (this.provisioner == provisioner) this.connect(token);
        }, this.loop);
    }

    private CompletableFuture<AgentState> settle(BooleanSupplier restart) {
        final CompletableFuture<AgentState> settled = new CompletableFuture<>();

        this.loop.execute(() -> {
            if (restart.getAsBoolean()) this.settling.add(settled);
            else settled.complete(this.state);
        });

        return settled;
    }

    private boolean restartNow() {
        if (!this.started) return false;

        this.running = false;
        this.stopTasks();

        final String apiUrl = this.platform.storage().apiUrl();
        if (!apiUrl.equals(this.apiUrl)) {
            final ProtectClient previous = this.protect;
            CompletableFuture.runAsync(previous::close);

            this.apiUrl = apiUrl;
            this.protect = new ProtectClient(apiUrl, this.platform.software());
        }

        this.begin();
        return true;
    }

    private void connect(String token) {
        if (!this.running) return;

        final TunnelContext context = new TunnelContext(this.logger, this.loop, new ProtectSession(this.protect, token), this.events);
        final SessionLinker sessions = new SessionLinker(this.logger, this.group, this.backend);

        final CentralConnection central = new CentralConnection(context, sessions);
        final ProtectConnection socket = new ProtectConnection(context);

        this.central = central;
        this.socket = socket;

        socket.start();
        central.start();
    }

    private void connected(String hostname) {
        if (!this.running) return;

        if (!hostname.equals(this.hostname)) this.logger.info("Players can join at {}", hostname);
        this.hostname = hostname;

        this.ready.complete(hostname);
        this.transition(AgentState.CONNECTED);
    }

    private void disconnected() {
        if (this.running) this.transition(AgentState.RECONNECTING);
    }

    private void retrying(String reason) {
        this.logger.warn(reason);
        this.ready.completeExceptionally(new IllegalStateException(reason));
    }

    private void fail(Failure failure) {
        if (!this.running) return;

        this.running = false;
        this.failure = failure.message();
        this.logger.error(failure.message());
        this.transition(failure.state());
        this.ready.completeExceptionally(new IllegalStateException(failure.message()));

        this.stopTasks();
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

        if (state != AgentState.CONNECTED && state != AgentState.STOPPED && !state.failed()) return;

        for (final CompletableFuture<AgentState> settled : this.settling) settled.complete(state);
        this.settling.clear();
    }

    private void stopTasks() {
        if (this.provisioner != null) this.provisioner.stop();
        if (this.central != null) this.central.close();
        if (this.socket != null) this.socket.close();

        this.provisioner = null;
        this.central = null;
        this.socket = null;
    }

    /**
     * Applies what the connections report to the agent's state
     * @author polar
     */
    private final class Events implements TunnelEvents {

        @Override
        public void connected(String hostname) {
            TunnelAgent.this.connected(hostname);
        }

        @Override
        public void disconnected() {
            TunnelAgent.this.disconnected();
        }

        @Override
        public void measured(Duration latency) {
            TunnelAgent.this.latency = latency;
        }

        @Override
        public void retrying(String reason) {
            TunnelAgent.this.retrying(reason);
        }

        @Override
        public void failed(Failure failure) {
            TunnelAgent.this.loop.execute(() -> TunnelAgent.this.fail(failure));
        }
    }
}
