package hosting.play.agent.tunnel;

import hosting.play.agent.api.JoinToken;
import hosting.play.agent.protocol.Dsp;
import hosting.play.agent.protocol.Message;
import hosting.play.agent.protocol.MessageType;
import hosting.play.agent.protocol.message.ErrorMessage;
import hosting.play.agent.protocol.message.Heartbeat;
import hosting.play.agent.protocol.message.Hello;
import hosting.play.agent.protocol.message.HelloOk;
import hosting.play.agent.protocol.message.Open;
import io.netty.channel.ChannelFutureListener;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import io.netty.handler.timeout.IdleStateEvent;
import java.time.Duration;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * Handles the messages of the connection to central, authenticating it with a join token and answering pings
 * @author santio
 */
final class CentralHandler extends SimpleChannelInboundHandler<Message> {
    private static final long NO_PING = 0;

    private @Nullable ScheduledFuture<?> heartbeat;
    private long pingSentAt = NO_PING;

    private final CentralConnection connection;
    private final JoinToken join;

    CentralHandler(CentralConnection connection, JoinToken join) {
        this.connection = connection;
        this.join = join;
    }

    @Override
    public void channelActive(ChannelHandlerContext ctx) {
        ctx.write(Dsp.preamble()).addListener(ChannelFutureListener.CLOSE_ON_FAILURE);
        ctx.writeAndFlush(Message.of(MessageType.HELLO, new Hello(this.join.token())))
            .addListener(ChannelFutureListener.CLOSE_ON_FAILURE);

        ctx.fireChannelActive();
    }

    @Override
    public void userEventTriggered(ChannelHandlerContext ctx, Object event) {
        if (!(event instanceof IdleStateEvent)) {
            ctx.fireUserEventTriggered(event);
            return;
        }

        this.connection.logger().warn("play.hosting stopped responding");
        ctx.close();
    }

    @Override
    protected void channelRead0(ChannelHandlerContext ctx, Message message) {
        final @Nullable MessageType type = message.type();
        if (type == null) return;

        switch (type) {
            case HELLO_OK -> this.welcomed(ctx, message.read(HelloOk.class));
            case PING -> this.pong(ctx, message.read(Heartbeat.class));
            case PONG -> this.ponged(ctx);
            case OPEN -> this.connection.open(message.read(Open.class));
            case ERROR -> this.connection.errored(ctx.channel(), message.read(ErrorMessage.class));
            default -> {}
        }
    }

    private void welcomed(ChannelHandlerContext ctx, HelloOk hello) {
        if (this.heartbeat != null) return;

        final long interval = hello.heartbeatSeconds() > 0
            ? hello.heartbeatSeconds()
            : Dsp.HEARTBEAT_INTERVAL.toSeconds();

        this.heartbeat = ctx.executor().scheduleAtFixedRate(
            () -> this.ping(ctx),
            0,
            interval,
            TimeUnit.SECONDS
        );

        this.connection.welcomed(ctx.channel(), this.join, hello);
    }

    private void ping(ChannelHandlerContext ctx) {
        this.pingSentAt = System.nanoTime();
        ctx.writeAndFlush(Message.of(MessageType.PING)).addListener(ChannelFutureListener.CLOSE_ON_FAILURE);
    }

    private void ponged(ChannelHandlerContext ctx) {
        if (this.pingSentAt == NO_PING) return;

        final Duration latency = Duration.ofNanos(System.nanoTime() - this.pingSentAt);
        this.pingSentAt = NO_PING;

        this.connection.measured(ctx.channel(), latency);
    }

    private void pong(ChannelHandlerContext ctx, Heartbeat ping) {
        final Message pong = Message.of(MessageType.PONG, new Heartbeat(ping.nonce()));
        ctx.writeAndFlush(pong).addListener(ChannelFutureListener.CLOSE_ON_FAILURE);
    }

    @Override
    public void channelInactive(ChannelHandlerContext ctx) {
        if (this.heartbeat != null) this.heartbeat.cancel(false);

        this.connection.closed(ctx.channel());
    }

    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) {
        this.connection.logger().debug("Closing the connection to play.hosting", cause);
        ctx.close();
    }
}
