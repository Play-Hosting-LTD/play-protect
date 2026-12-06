package hosting.play.agent.tunnel.central;

import hosting.play.agent.network.Addresses;
import hosting.play.agent.network.Sockets;
import hosting.play.agent.protect.JoinToken;
import hosting.play.agent.protect.ProtectException;
import hosting.play.agent.protocol.Dsp;
import hosting.play.agent.protocol.ErrorCode;
import hosting.play.agent.protocol.Message;
import hosting.play.agent.protocol.MessageDecoder;
import hosting.play.agent.protocol.MessageEncoder;
import hosting.play.agent.protocol.MessageType;
import hosting.play.agent.protocol.message.ErrorMessage;
import hosting.play.agent.protocol.message.HelloOk;
import hosting.play.agent.protocol.message.Open;
import hosting.play.agent.protocol.message.OpenFailed;
import hosting.play.agent.tunnel.Failure;
import hosting.play.agent.tunnel.TunnelContext;
import hosting.play.agent.tunnel.TunnelEvents;
import hosting.play.agent.tunnel.retry.Reconnector;
import hosting.play.agent.tunnel.session.SessionLinker;
import io.netty.channel.Channel;
import io.netty.channel.ChannelFuture;
import io.netty.channel.ChannelFutureListener;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.socket.SocketChannel;
import io.netty.handler.timeout.IdleStateHandler;
import java.net.InetSocketAddress;
import java.time.Duration;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import org.checkerframework.checker.nullness.qual.Nullable;
import org.slf4j.Logger;

/**
 * Keeps the single connection to central open, fetching a fresh join token from protect before every attempt
 * @author santio
 */
public final class CentralConnection {
    private static final String NO_REASON = "no reason given";

    private @Nullable Channel channel;

    private final TunnelContext context;
    private final TunnelEvents events;
    private final Logger logger;
    private final SessionLinker sessions;
    private final Reconnector reconnector;
    private boolean welcomed;
    private boolean connectedBefore;
    private boolean refreshedToken;
    private boolean reconnectNow;

    /**
     * @param context the context of the agent the connection belongs to
     * @param sessions links the players central sends to the local server
     */
    public CentralConnection(TunnelContext context, SessionLinker sessions) {
        this.context = context;
        this.events = context.events();
        this.logger = context.logger();
        this.sessions = sessions;
        this.reconnector = new Reconnector(this.logger, context.loop(), "play.hosting", this::connect);
    }

    public void start() {
        this.context.loop().execute(this::connect);
    }

    public void close() {
        this.context.loop().execute(() -> {
            this.reconnector.stop();

            final @Nullable Channel current = this.channel;
            this.channel = null;
            this.welcomed = false;

            if (current != null) current.close();
        });
    }

    Logger logger() {
        return this.logger;
    }

    private void connect() {
        if (this.reconnector.stopped()) return;

        this.context.protect().join().whenCompleteAsync((join, error) -> {
            if (this.reconnector.stopped()) return;

            if (error != null) {
                this.joinFailed(error);
                return;
            }

            this.dial(join);
        }, this.context.loop());
    }

    private void joinFailed(Throwable error) {
        if (this.events.failedByProtect(error)) {
            this.reconnector.stop();
            return;
        }

        this.events.retrying("Failed to request a join token from play.hosting: " + ProtectException.unwrap(error).getMessage());
        this.reconnector.retry();
    }

    private void dial(JoinToken join) {
        final InetSocketAddress address;

        try {
            address = Addresses.unresolved(join.central());
        } catch (IllegalArgumentException error) {
            this.events.retrying("play.hosting returned an invalid central address: " + join.central());
            this.reconnector.retry();
            return;
        }

        final ChannelFuture future = Sockets.bootstrap(this.context.loop())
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

            this.events.retrying("Failed to connect to play.hosting: " + result.cause().getMessage());
            this.closed(current);
        });
    }

    void welcomed(Channel channel, JoinToken join, HelloOk hello) {
        if (channel != this.channel) return;

        final @Nullable String announced = hello.hostname();
        final String hostname = announced == null || announced.isBlank() ? join.hostname() : announced;

        this.welcomed = true;
        this.refreshedToken = false;
        this.reconnector.reset();

        this.logger.info(this.connectedBefore ? "Reconnected to play.hosting" : "Connected to play.hosting");
        this.connectedBefore = true;

        this.events.connected(hostname);
    }

    void measured(Channel channel, Duration latency) {
        if (channel != this.channel || !this.welcomed) return;

        this.events.measured(latency);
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
            case STOP -> this.stop(Failure.fromCentral(code));
        }
    }

    private void refreshToken(ErrorCode code, String reason) {
        if (this.refreshedToken) {
            this.stop(Failure.TOKEN_REJECTED);
            return;
        }

        this.refreshedToken = true;
        this.reconnectNow = true;
        this.logger.info("play.hosting rejected the join token ({}: {}), requesting a new one", code.code(), reason);
    }

    private void stop(Failure failure) {
        this.reconnector.stop();
        this.events.failed(failure);
    }

    void open(Channel channel, Open open) {
        if (channel != this.channel || this.reconnector.stopped()) return;

        this.sessions.open(open, reason -> this.openFailed(channel, open, reason));
    }

    private void openFailed(Channel channel, Open open, String reason) {
        final @Nullable String session = open.sessionId();
        if (session == null) return;

        final Message message = Message.of(MessageType.OPEN_FAILED, new OpenFailed(session, reason));
        channel.writeAndFlush(message).addListener(ChannelFutureListener.CLOSE_ON_FAILURE);
    }

    void closed(Channel channel) {
        if (channel != this.channel) return;

        final boolean wasWelcomed = this.welcomed;
        this.channel = null;
        this.welcomed = false;

        if (this.reconnector.stopped()) return;

        if (wasWelcomed) {
            this.logger.warn("Lost connection to play.hosting, reconnecting");
            this.events.disconnected();
        }

        if (this.reconnectNow) {
            this.reconnectNow = false;
            this.connect();
            return;
        }

        this.reconnector.retry();
    }
}
