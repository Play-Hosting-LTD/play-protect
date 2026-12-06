package hosting.play.agent.tunnel.session;

import hosting.play.agent.network.Pipe;
import hosting.play.agent.protocol.Dsp;
import hosting.play.agent.protocol.Message;
import hosting.play.agent.protocol.MessageType;
import hosting.play.agent.protocol.message.ErrorMessage;
import io.netty.channel.Channel;
import io.netty.channel.ChannelFuture;
import io.netty.channel.ChannelFutureListener;
import io.netty.channel.ChannelHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import io.netty.channel.ChannelPipeline;
import io.netty.util.ReferenceCountUtil;
import java.util.ArrayDeque;
import java.util.List;
import java.util.Objects;
import java.util.Queue;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import org.checkerframework.checker.nullness.qual.Nullable;
import org.slf4j.Logger;

/**
 * Handles the link of a session waiting on a worker, authenticating the link with its session token before
 * switching both connections to piping
 * @author santio
 */
final class SessionHandler extends ChannelInboundHandlerAdapter {
    private final Queue<Object> pending = new ArrayDeque<>();
    private @Nullable ScheduledFuture<?> helloTimeout;

    private final Logger logger;
    private final ChannelFuture local;
    private final String session;
    private final String token;
    private final List<ChannelHandler> framing;
    private boolean linked;

    SessionHandler(Logger logger, ChannelFuture local, SessionRequest request, List<ChannelHandler> framing) {
        this.logger = logger;
        this.local = local;
        this.session = request.session();
        this.token = request.token();
        this.framing = framing;
    }

    @Override
    public void channelActive(ChannelHandlerContext ctx) {
        Dsp.greet(ctx, this.token);

        this.helloTimeout = ctx.executor().schedule(
            () -> this.timedOut(ctx),
            Dsp.HELLO_TIMEOUT.toMillis(),
            TimeUnit.MILLISECONDS
        );

        this.local.addListener((ChannelFuture future) -> {
            if (future.isSuccess()) return;

            this.logger.warn(
              "Failed to connect session {} to the local server: {}",
              this.session,
              future.cause().getMessage()
            );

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
        this.unwrap(ctx.pipeline());

        this.local.addListener((ChannelFuture future) -> ctx.executor().execute(() -> this.bridge(ctx, future)));
    }

    private void unwrap(ChannelPipeline pipeline) {
        for (final ChannelHandler handler : this.framing) {
            pipeline.addBefore("handler", null, handler);
        }

        pipeline.remove("encoder");
        pipeline.remove("decoder");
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
        final String reason = Objects.requireNonNullElse(error.reason(), "no reason given");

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
