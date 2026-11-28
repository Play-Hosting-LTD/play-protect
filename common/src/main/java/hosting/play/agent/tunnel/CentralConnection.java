package hosting.play.agent.tunnel;

import hosting.play.agent.api.JoinToken;
import hosting.play.agent.api.SunException;
import hosting.play.agent.protocol.Dsp;
import hosting.play.agent.protocol.ErrorCode;
import hosting.play.agent.protocol.MessageDecoder;
import hosting.play.agent.protocol.MessageEncoder;
import hosting.play.agent.protocol.message.ErrorMessage;
import hosting.play.agent.protocol.message.HelloOk;
import hosting.play.agent.protocol.message.Open;
import hosting.play.agent.util.Addresses;
import io.netty.channel.Channel;
import io.netty.channel.ChannelFuture;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.EventLoop;
import io.netty.channel.socket.SocketChannel;
import io.netty.handler.timeout.IdleStateHandler;
import java.net.InetSocketAddress;
import java.time.Duration;
import java.util.Objects;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import lombok.Getter;
import lombok.experimental.Accessors;
import org.checkerframework.checker.nullness.qual.Nullable;
import org.slf4j.Logger;

/**
 * Keeps the single connection to central open, fetching a fresh join token from sun before every attempt
 * @author santio
 */
@Accessors(fluent = true)
final class CentralConnection {
    private static final String NO_REASON = "no reason given";

    @Getter private final Logger logger;

    private @Nullable Channel channel;
    private @Nullable ScheduledFuture<?> reconnect;

    private final Backoff backoff = new Backoff();

    private final TunnelAgent agent;
    private final EventLoop loop;
    private boolean welcomed;
    private boolean connectedBefore;
    private boolean refreshedToken;
    private boolean reconnectNow;
    private boolean closed;

    CentralConnection(TunnelAgent agent) {
        this.agent = agent;
        this.logger = agent.logger();
        this.loop = agent.loop();
    }

    void start() {
        this.loop.execute(this::connect);
    }

    void close() {
        this.loop.execute(() -> {
            this.closed = true;

            if (this.reconnect != null) this.reconnect.cancel(false);

            final @Nullable Channel current = this.channel;
            this.channel = null;
            this.welcomed = false;

            if (current != null) current.close();
        });
    }

    private void connect() {
        this.reconnect = null;
        if (this.closed) return;

        this.agent.join().whenCompleteAsync((join, error) -> {
            if (this.closed) return;

            if (error != null) {
                this.joinFailed(error);
                return;
            }

            this.dial(join);
        }, this.loop);
    }

    private void joinFailed(Throwable error) {
        if (this.agent.rejectedBySun(error)) {
            this.closed = true;
            return;
        }

        this.agent.retrying("Failed to request a join token from play.hosting: " + SunException.unwrap(error).getMessage());
        this.retry();
    }

    private void dial(JoinToken join) {
        final InetSocketAddress address;

        try {
            address = Addresses.unresolved(join.central());
        } catch (IllegalArgumentException error) {
            this.agent.retrying("play.hosting returned an invalid central address: " + join.central());
            this.retry();
            return;
        }

        final ChannelFuture future = Sockets.bootstrap(this.loop)
            .handler(new ChannelInitializer<SocketChannel>() {
                @Override
                protected void initChannel(SocketChannel channel) {
                    final long timeout = Dsp.IDLE_TIMEOUT.toSeconds();

                    channel.pipeline()
                        .addLast("idle", new IdleStateHandler(timeout, 0, 0, TimeUnit.SECONDS))
                        .addLast("decoder", new MessageDecoder())
                        .addLast("encoder", MessageEncoder.INSTANCE)
                        .addLast("handler", new CentralHandler(CentralConnection.this, join));
                }
            })
            .connect(address);

        final Channel current = future.channel();
        this.channel = current;

        future.addListener((ChannelFuture result) -> {
            if (result.isSuccess()) return;

            this.agent.retrying("Failed to connect to play.hosting: " + result.cause().getMessage());
            this.closed(current);
        });
    }

    void welcomed(Channel channel, JoinToken join, HelloOk hello) {
        if (channel != this.channel) return;

        final @Nullable String announced = hello.hostname();
        final String hostname = announced == null || announced.isBlank() ? join.hostname() : announced;

        this.welcomed = true;
        this.refreshedToken = false;
        this.backoff.reset();

        this.logger.info(this.connectedBefore ? "Reconnected to play.hosting" : "Connected to play.hosting");
        this.connectedBefore = true;

        this.agent.connected(hostname);
    }

    void measured(Channel channel, Duration latency) {
        if (channel != this.channel || !this.welcomed) return;

        this.agent.measured(latency);
    }

    void errored(Channel channel, ErrorMessage error) {
        if (channel != this.channel) return;

        final @Nullable ErrorCode code = ErrorCode.of(error.code());
        final String reason = Objects.requireNonNullElse(error.reason(), NO_REASON);

        if (code == null) {
            this.logger.warn("play.hosting closed the connection ({}): {}", error.code(), reason);
            return;
        }

        switch (code.action()) {
            case REFRESH -> this.refreshToken(code, reason);
            case STOP -> this.stop(code);
        }
    }

    private void refreshToken(ErrorCode code, String reason) {
        if (this.refreshedToken) {
            this.closed = true;
            this.agent.fail(AgentState.UNAUTHORIZED, TunnelAgent.TOKEN_REJECTED);
            return;
        }

        this.refreshedToken = true;
        this.reconnectNow = true;
        this.logger.info("play.hosting rejected the join token ({}: {}), requesting a new one", code.code(), reason);
    }

    private void stop(ErrorCode code) {
        this.closed = true;

        switch (code) {
            case REPLACED -> this.agent.fail(AgentState.REPLACED, TunnelAgent.REPLACED);
            default -> this.agent.fail(AgentState.REJECTED, TunnelAgent.HOSTNAME_NOT_ALLOWED);
        }
    }

    void open(Open open) {
        if (this.closed) return;

        this.agent.group().next().execute(() -> SessionHandler.open(this.agent, open));
    }

    void closed(Channel channel) {
        if (channel != this.channel) return;

        final boolean wasWelcomed = this.welcomed;
        this.channel = null;
        this.welcomed = false;

        if (this.closed) return;

        if (wasWelcomed) {
            this.logger.warn("Lost connection to play.hosting, reconnecting");
            this.agent.disconnected();
        }

        if (this.reconnectNow) {
            this.reconnectNow = false;
            this.connect();
            return;
        }

        this.retry();
    }

    private void retry() {
        if (this.closed || this.reconnect != null) return;

        final Duration delay = this.backoff.next();
        this.logger.debug("Reconnecting to play.hosting in {}ms", delay.toMillis());
        this.reconnect = this.loop.schedule(this::connect, delay.toMillis(), TimeUnit.MILLISECONDS);
    }
}
