package hosting.play.agent.tunnel.protect;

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
import java.util.concurrent.CompletionStage;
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

    private @Nullable WebSocket socket;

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
            this.socket = null;
            if (current == null) return;

            current.sendClose(WebSocket.NORMAL_CLOSURE, "agent stopped")
                .completeOnTimeout(current, CLOSE_TIMEOUT.toMillis(), TimeUnit.MILLISECONDS)
                .whenComplete((result, error) -> current.abort());
        });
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
            this.socket = null;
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

        message.get().updatedTunnel().ifPresent(tunnel -> this.logger.info("The tunnel was renamed to {}", tunnel.hostname()));
    }

    private void closed(WebSocket socket, int code, String reason) {
        if (socket != this.socket) return;

        this.socket = null;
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
