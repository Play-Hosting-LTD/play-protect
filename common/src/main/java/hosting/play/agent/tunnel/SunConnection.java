package hosting.play.agent.tunnel;

import com.google.gson.JsonParseException;
import hosting.play.agent.api.SunException;
import hosting.play.agent.api.SunMessage;
import hosting.play.agent.api.TunnelInfo;
import hosting.play.agent.util.Json;
import io.netty.channel.EventLoop;
import java.net.http.WebSocket;
import java.time.Duration;
import java.util.Objects;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import org.checkerframework.checker.nullness.qual.Nullable;
import org.slf4j.Logger;

/**
 * Keeps the websocket to sun open while hosting, sun keeps the tunnel alive for as long as it is connected
 * @author santio
 */
final class SunConnection implements WebSocket.Listener {
    private static final int REPLACED = 4000;
    private static final int REVOKED = 4001;
    private static final Duration CLOSE_TIMEOUT = Duration.ofSeconds(1);

    private @Nullable WebSocket socket;
    private @Nullable ScheduledFuture<?> reconnect;

    private final StringBuilder buffer = new StringBuilder();
    private final Backoff backoff = new Backoff();

    private final TunnelAgent agent;
    private final Logger logger;
    private final EventLoop loop;
    private boolean closed;

    SunConnection(TunnelAgent agent) {
        this.agent = agent;
        this.logger = agent.logger();
        this.loop = agent.loop();
    }

    void start() {
        this.loop.execute(this::connect);
    }

    /**
     * Closes the websocket, letting sun know the agent stopped using the tunnel
     */
    void close() {
        this.loop.execute(() -> {
            this.closed = true;

            if (this.reconnect != null) this.reconnect.cancel(false);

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
            if (this.closed) {
                socket.abort();
                return;
            }

            this.socket = socket;
            this.backoff.reset();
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
            this.retry();
        });
    }

    private void connect() {
        this.reconnect = null;
        if (this.closed) return;

        this.agent.connectSocket(this).whenCompleteAsync((socket, error) -> {
            if (error == null || this.closed) return;
            if (this.agent.rejectedBySun(error)) return;

            final Throwable cause = SunException.unwrap(error);
            final String reason = Objects.requireNonNullElse(cause.getMessage(), cause.getClass().getSimpleName());

            this.logger.warn("Failed to open the play.hosting agent socket: {}", reason);
            this.retry();
        }, this.loop);
    }

    private void received(String raw) {
        final SunMessage message;

        try {
            message = Json.gson().fromJson(raw, SunMessage.class);
        } catch (JsonParseException error) {
            this.logger.debug("Ignoring an invalid message from play.hosting: {}", raw);
            return;
        }

        final @Nullable TunnelInfo tunnel = message.tunnel();
        if (!"updated".equals(message.type()) || tunnel == null) return;

        this.logger.info("The tunnel was renamed to {}", tunnel.hostname());
    }

    private void closed(WebSocket socket, int code, String reason) {
        if (socket != this.socket) return;

        this.socket = null;
        if (this.closed) return;

        switch (code) {
            case REPLACED -> this.agent.fail(AgentState.REPLACED, TunnelAgent.REPLACED);
            case REVOKED -> this.revoked(reason);
            default -> {
                this.logger.warn("play.hosting closed the agent socket ({}), reconnecting", code);
                this.retry();
            }
        }
    }

    /**
     * Asks sun why the socket was revoked, stopping the agent if the token is no longer valid
     * @param reason the reason sun closed the socket with
     */
    private void revoked(String reason) {
        this.logger.warn("play.hosting closed the agent socket: {}", reason);

        this.agent.tunnel().whenCompleteAsync((tunnel, error) -> {
            if (this.closed) return;
            if (error != null && this.agent.rejectedBySun(error)) return;

            this.retry();
        }, this.loop);
    }

    private void retry() {
        if (this.closed || this.reconnect != null) return;

        final Duration delay = this.backoff.next();
        this.logger.debug("Reconnecting to the play.hosting agent socket in {}ms", delay.toMillis());
        this.reconnect = this.loop.schedule(this::connect, delay.toMillis(), TimeUnit.MILLISECONDS);
    }
}
