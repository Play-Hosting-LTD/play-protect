package hosting.play.agent.tunnel.protect;

import hosting.play.agent.platform.PlayerCount;
import hosting.play.agent.protect.AgentMessage;
import hosting.play.agent.protect.ProtectException;
import hosting.play.agent.protect.ProtectMessage;
import hosting.play.agent.tunnel.Failure;
import hosting.play.agent.tunnel.TunnelContext;
import hosting.play.agent.tunnel.TunnelEvents;
import hosting.play.agent.tunnel.retry.Reconnector;
import io.netty.channel.EventLoop;
import java.net.http.WebSocket;
import java.time.Duration;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import org.checkerframework.checker.nullness.qual.Nullable;
import org.slf4j.Logger;

/**
 * Keeps the websocket to protect open while hosting, protect keeps the tunnel alive for as long as it is connected
 * @author santio
 */
public final class ProtectConnection implements WebSocket.Listener {
    private static final int REPLACED = 4000;
    private static final int REVOKED = 4001;

    private static final Duration CLOSE_TIMEOUT = Duration.ofSeconds(1);
    private static final Duration STATS_INTERVAL = Duration.ofSeconds(5);
    private static final Duration COUNT_TIMEOUT = Duration.ofSeconds(10);

    private @Nullable WebSocket socket;
    private @Nullable ScheduledFuture<?> stats;
    private CompletableFuture<?> sending = CompletableFuture.completedFuture(null);
    private boolean reporting;

    private final StringBuilder buffer = new StringBuilder();

    private final TunnelContext context;
    private final TunnelEvents events;
    private final Logger logger;
    private final EventLoop loop;
    private final Reconnector reconnector;

    /**
     * @param context the context of the agent the websocket belongs to
     */
    public ProtectConnection(TunnelContext context) {
        this.context = context;
        this.events = context.events();
        this.logger = context.logger();
        this.loop = context.loop();
        this.reconnector = new Reconnector(this.logger, this.loop, "the play.hosting agent socket", this::connect);
    }

    public void start() {
        this.loop.execute(this::connect);
    }

    /**
     * Closes the websocket, letting protect know the agent stopped using the tunnel
     */
    public void close() {
        this.loop.execute(() -> {
            this.reconnector.stop();

            final @Nullable WebSocket current = this.socket;
            this.detach();

            if (current == null) return;

            current.sendClose(WebSocket.NORMAL_CLOSURE, "agent stopped")
                .completeOnTimeout(current, CLOSE_TIMEOUT.toMillis(), TimeUnit.MILLISECONDS)
                .whenComplete((result, error) -> current.abort());
        });
    }

    public void send(AgentMessage message) {
        this.loop.execute(() -> this.enqueue(message));
    }

    @Override
    public void onOpen(WebSocket socket) {
        this.loop.execute(() -> {
            if (this.reconnector.stopped()) {
                socket.abort();
                return;
            }

            this.socket = socket;
            this.reconnector.reset();
            this.stats = this.loop.scheduleAtFixedRate(this::report, 0, STATS_INTERVAL.toMillis(), TimeUnit.MILLISECONDS);
            this.logger.debug("Connected to the play.hosting agent socket");
        });

        socket.request(1);
    }

    @Override
    public @Nullable CompletionStage<?> onText(WebSocket socket, CharSequence data, boolean last) {
        this.buffer.append(data);

        if (last) {
            final String message = this.buffer.toString();
            this.buffer.setLength(0);
            this.loop.execute(() -> this.received(message));
        }

        socket.request(1);
        return null;
    }

    @Override
    public @Nullable CompletionStage<?> onClose(WebSocket socket, int code, String reason) {
        this.loop.execute(() -> this.closed(socket, code, reason));
        return null;
    }

    @Override
    public void onError(WebSocket socket, Throwable error) {
        this.loop.execute(() -> {
            if (socket != this.socket) return;

            this.logger.warn("Lost the play.hosting agent socket: {}", error.getMessage());
            this.detach();

            this.reconnector.retry();
        });
    }

    private void connect() {
        if (this.reconnector.stopped()) return;

        this.context.protect().connect(this).whenCompleteAsync((socket, error) -> {
            if (error == null || this.reconnector.stopped()) return;
            if (this.events.failedByProtect(error)) return;

            final Throwable cause = ProtectException.unwrap(error);
            final String reason = Objects.requireNonNullElse(cause.getMessage(), cause.getClass().getSimpleName());

            this.logger.warn("Failed to open the play.hosting agent socket: {}", reason);
            this.reconnector.retry();
        }, this.loop);
    }

    private void received(String raw) {
        final Optional<ProtectMessage> message = ProtectMessage.parse(raw);
        if (message.isEmpty()) {
            this.logger.debug("Ignoring an invalid message from play.hosting: {}", raw);
            return;
        }

        message.get().currentTunnel().ifPresent(this.events::tunnel);
    }

    private void closed(WebSocket socket, int code, String reason) {
        if (socket != this.socket) return;

        this.detach();
        if (this.reconnector.stopped()) return;

        switch (code) {
            case REPLACED -> this.events.failed(Failure.REPLACED);
            case REVOKED -> this.revoked(reason);
            default -> {
                this.logger.warn("play.hosting closed the agent socket ({}), reconnecting", code);
                this.reconnector.retry();
            }
        }
    }

    private void detach() {
        this.socket = null;
        this.sending = CompletableFuture.completedFuture(null);

        final @Nullable ScheduledFuture<?> current = this.stats;
        this.stats = null;
        if (current != null) current.cancel(false);
    }

    private void enqueue(AgentMessage message) {
        final @Nullable WebSocket current = this.socket;
        if (current == null) return;

        final String json = message.json();

        this.sending = this.sending
            .exceptionally(error -> null)
            .thenCompose(previous -> current.sendText(json, true))
            .whenComplete((sent, error) -> {
                if (error != null) this.logger.debug("Failed to send a {} message to play.hosting", message.type(), error);
            });
    }

    private void report() {
        if (this.socket == null || this.reporting || !this.sending.isDone()) return;

        this.reporting = true;

        this.count().whenCompleteAsync((count, error) -> {
            this.reporting = false;

            if (error != null) {
                this.logger.debug("Failed to count the players online", error);
                return;
            }

            final AgentMessage.Stats.Players players = new AgentMessage.Stats.Players(count.java(), count.bedrock());
            this.enqueue(new AgentMessage.Stats(players));
        }, this.loop);
    }

    private CompletableFuture<PlayerCount> count() {
        try {
            return this.context.players().get()
                .toCompletableFuture()
                .orTimeout(COUNT_TIMEOUT.toMillis(), TimeUnit.MILLISECONDS);
        } catch (RuntimeException error) {
            return CompletableFuture.failedFuture(error);
        }
    }

    /**
     * Asks protect why the socket was revoked, stopping the agent if the token is no longer valid
     * @param reason the reason protect closed the socket with
     */
    private void revoked(String reason) {
        this.logger.warn("play.hosting closed the agent socket: {}", reason);

        this.context.protect().tunnel().whenCompleteAsync((tunnel, error) -> {
            if (this.reconnector.stopped()) return;
            if (error != null && this.events.failedByProtect(error)) return;

            this.reconnector.retry();
        }, this.loop);
    }
}
