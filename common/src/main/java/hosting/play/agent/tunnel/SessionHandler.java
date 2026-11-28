package hosting.play.agent.tunnel;

import hosting.play.agent.platform.LocalBackend;
import hosting.play.agent.protocol.Dsp;
import hosting.play.agent.protocol.Message;
import hosting.play.agent.protocol.MessageDecoder;
import hosting.play.agent.protocol.MessageEncoder;
import hosting.play.agent.protocol.MessageType;
import hosting.play.agent.protocol.message.ErrorMessage;
import hosting.play.agent.protocol.message.Hello;
import hosting.play.agent.protocol.message.Open;
import hosting.play.agent.util.Addresses;
import io.netty.channel.Channel;
import io.netty.channel.ChannelFuture;
import io.netty.channel.ChannelFutureListener;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.socket.SocketChannel;
import io.netty.util.ReferenceCountUtil;
import java.net.InetSocketAddress;
import java.net.UnknownHostException;
import java.util.ArrayDeque;
import java.util.Objects;
import java.util.Queue;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import org.checkerframework.checker.nullness.qual.Nullable;
import org.slf4j.Logger;

/**
 * Links a player waiting on a worker to the local server, authenticating the link with its session token before
 * switching both connections to raw piping
 * @author santio
 */
final class SessionHandler extends ChannelInboundHandlerAdapter {
    private static final String DECODER = "decoder";
    private static final String ENCODER = "encoder";
    private static final String UNKNOWN_SESSION = "unknown";
    private static final String NO_REASON = "no reason given";

    private @Nullable ScheduledFuture<?> helloTimeout;

    private final Queue<Object> pending = new ArrayDeque<>();

    private final Logger logger;
    private final ChannelFuture local;
    private final String session;
    private final String token;
    private boolean linked;

    private SessionHandler(Logger logger, ChannelFuture local, String session, String token) {
        this.logger = logger;
        this.local = local;
        this.session = session;
        this.token = token;
    }

    /**
     * Opens a session link for a player central assigned to a worker, connecting to the local server and the worker
     * at the same time
     * @param agent the agent the session belongs to
     * @param open the open message sent by central
     */
    static void open(TunnelAgent agent, Open open) {
        final Logger logger = agent.logger();
        final String session = Objects.requireNonNullElse(open.sessionId(), UNKNOWN_SESSION);

        if (!Dsp.KIND_PLAYER.equals(open.kind())) {
            logger.debug("Ignoring session {} of unsupported kind {}", session, open.kind());
            return;
        }

        final @Nullable String dial = open.dial();
        final @Nullable String token = open.token();
        final @Nullable String playerAddress = open.playerAddress();
        if (dial == null || token == null || playerAddress == null) {
            logger.warn("Ignoring session {}, play.hosting sent an incomplete open message", session);
            return;
        }

        final InetSocketAddress worker;
        final InetSocketAddress player;

        try {
            worker = Addresses.unresolved(dial);
            player = Addresses.resolved(playerAddress);
        } catch (IllegalArgumentException | UnknownHostException error) {
            logger.warn("Ignoring session {}, play.hosting sent an invalid address: {}", session, error.getMessage());
            return;
        }

        final LocalBackend backend = agent.platform().javaBackend();
        final ChannelFuture local = backend.connect(player, new ChannelInitializer<Channel>() {
            @Override
            protected void initChannel(Channel channel) {
                channel.config().setAutoRead(false);
            }
        });

        final SessionHandler handler = new SessionHandler(logger, local, session, token);
        final ChannelFuture link = Sockets.bootstrap(agent.group())
            .handler(new ChannelInitializer<SocketChannel>() {
                @Override
                protected void initChannel(SocketChannel channel) {
                    channel.pipeline()
                        .addLast(DECODER, new MessageDecoder())
                        .addLast(ENCODER, MessageEncoder.INSTANCE)
                        .addLast("handler", handler);
                }
            })
            .connect(worker);

        link.addListener((ChannelFuture result) -> {
            if (result.isSuccess()) return;

            logger.warn("Failed to reach the play.hosting worker for session {}: {}", session, result.cause().getMessage());
            local.addListener((ChannelFuture future) -> future.channel().close());
        });
    }

    @Override
    public void channelActive(ChannelHandlerContext ctx) {
        ctx.write(Dsp.preamble()).addListener(ChannelFutureListener.CLOSE_ON_FAILURE);
        ctx.writeAndFlush(Message.of(MessageType.HELLO, new Hello(this.token)))
            .addListener(ChannelFutureListener.CLOSE_ON_FAILURE);

        this.helloTimeout = ctx.executor().schedule(
            () -> this.timedOut(ctx),
            Dsp.HELLO_TIMEOUT.toMillis(),
            TimeUnit.MILLISECONDS
        );

        this.local.addListener((ChannelFuture future) -> {
            if (future.isSuccess()) return;

            this.logger.warn("Failed to connect a player to the local server: {}", future.cause().getMessage());
            ctx.close();
        });
    }

    @Override
    public void channelRead(ChannelHandlerContext ctx, Object msg) {
        if (this.linked) {
            this.pending.add(msg);
            return;
        }

        if (!(msg instanceof Message message)) {
            ReferenceCountUtil.release(msg);
            return;
        }

        final @Nullable MessageType type = message.type();
        if (type == MessageType.HELLO_OK) {
            this.link(ctx);
            return;
        }

        if (type == MessageType.ERROR) {
            this.rejected(ctx, message.read(ErrorMessage.class));
        }
    }

    private void link(ChannelHandlerContext ctx) {
        if (this.helloTimeout != null) this.helloTimeout.cancel(false);

        this.linked = true;

        ctx.channel().config().setAutoRead(false);
        ctx.pipeline().remove(ENCODER);
        ctx.pipeline().remove(DECODER);

        this.local.addListener((ChannelFuture future) -> ctx.executor().execute(() -> this.bridge(ctx, future)));
    }

    private void bridge(ChannelHandlerContext ctx, ChannelFuture future) {
        if (!future.isSuccess()) {
            ctx.close();
            return;
        }

        final Channel worker = ctx.channel();
        final Channel backend = future.channel();
        if (!worker.isActive()) {
            backend.close();
            return;
        }

        while (!this.pending.isEmpty()) {
            backend.write(this.pending.poll()).addListener(ChannelFutureListener.CLOSE_ON_FAILURE);
        }

        backend.flush();
        backend.pipeline().addLast("pipe", new Pipe(worker));
        ctx.pipeline().replace(this, "pipe", new Pipe(backend));

        if (!backend.isActive()) {
            Pipe.closeOnFlush(worker);
            return;
        }

        backend.config().setAutoRead(true);
        worker.config().setAutoRead(true);
    }

    private void rejected(ChannelHandlerContext ctx, ErrorMessage error) {
        final String reason = Objects.requireNonNullElse(error.reason(), NO_REASON);

        this.logger.warn("play.hosting failed to link session {} ({}): {}", this.session, error.code(), reason);
        ctx.close();
    }

    private void timedOut(ChannelHandlerContext ctx) {
        if (this.linked) return;

        this.logger.warn("play.hosting did not accept session {} in time", this.session);
        ctx.close();
    }

    @Override
    public void channelInactive(ChannelHandlerContext ctx) {
        if (this.helloTimeout != null) this.helloTimeout.cancel(false);

        while (!this.pending.isEmpty()) {
            ReferenceCountUtil.release(this.pending.poll());
        }

        this.local.addListener((ChannelFuture future) -> future.channel().close());
    }

    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) {
        this.logger.debug("Closing the link of session {}", this.session, cause);
        ctx.close();
    }
}
