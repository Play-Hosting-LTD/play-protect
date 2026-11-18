package hosting.play.agent.tunnel;

import hosting.play.agent.platform.AgentPlatform;
import hosting.play.agent.platform.BedrockTarget;
import hosting.play.agent.protocol.Frame;
import hosting.play.agent.protocol.FrameType;
import hosting.play.agent.protocol.Protocol;
import hosting.play.agent.protocol.message.ErrorMessage;
import hosting.play.agent.protocol.message.GoAway;
import hosting.play.agent.protocol.message.Hello;
import hosting.play.agent.protocol.message.Open;
import hosting.play.agent.protocol.message.Pool;
import hosting.play.agent.protocol.message.Welcome;
import io.netty.channel.ChannelFutureListener;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import io.netty.handler.ssl.SslHandshakeCompletionEvent;
import io.netty.handler.timeout.IdleStateEvent;
import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * Handles the frames of a control connection, sending Hello once the PoP certificate is verified
 * @author santio
 */
final class ControlHandler extends SimpleChannelInboundHandler<Frame> {
    private final PopConnection connection;
    private final String ticket;

    ControlHandler(PopConnection connection, String ticket) {
        this.connection = connection;
        this.ticket = ticket;
    }

    @Override
    public void userEventTriggered(ChannelHandlerContext ctx, Object event) {
        if (event instanceof IdleStateEvent) {
            this.connection.logger().warn("PoP {} stopped responding", this.connection.pop().displayName());
            ctx.close();
            return;
        }

        if (!(event instanceof SslHandshakeCompletionEvent handshake)) {
            ctx.fireUserEventTriggered(event);
            return;
        }

        if (!handshake.isSuccess()) {
            this.connection.logger().warn("Failed to verify PoP {}: {}", this.connection.pop().displayName(), handshake.cause().getMessage());
            ctx.close();
            return;
        }

        final AgentPlatform platform = this.connection.agent().platform();
        final @Nullable BedrockTarget bedrock = platform.bedrock();
        final Hello.Ports ports = new Hello.Ports(platform.javaPort(), bedrock == null ? null : bedrock.address().getPort());
        final Hello hello = new Hello(Protocol.VERSION, this.ticket, platform.software(), ports);

        ctx.writeAndFlush(Frame.json(FrameType.HELLO, hello)).addListener(ChannelFutureListener.CLOSE_ON_FAILURE);
    }

    @Override
    protected void channelRead0(ChannelHandlerContext ctx, Frame frame) {
        final @Nullable FrameType type = frame.type();
        if (type == null) return;

        switch (type) {
            case WELCOME -> this.connection.welcomed(ctx.channel(), frame.read(Welcome.class));
            case ERROR -> this.connection.errored(frame.read(ErrorMessage.class));
            case OPEN -> this.connection.open(frame.read(Open.class).id());
            case POOL -> this.connection.pool(frame.read(Pool.class).size());
            case GO_AWAY -> this.connection.goAway(frame.read(GoAway.class));
            case PING -> ctx.writeAndFlush(Frame.of(FrameType.PONG, frame.payload()));
            default -> {}
        }
    }

    @Override
    public void channelInactive(ChannelHandlerContext ctx) {
        this.connection.closed(ctx.channel());
    }

    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) {
        this.connection.logger().debug("Closing control connection to {}", this.connection.pop().displayName(), cause);
        ctx.close();
    }
}
