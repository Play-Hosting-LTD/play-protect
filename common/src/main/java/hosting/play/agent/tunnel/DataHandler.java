package hosting.play.agent.tunnel;

import hosting.play.agent.bedrock.NetherNetRelay;
import hosting.play.agent.bedrock.RakNetBackend;
import hosting.play.agent.bedrock.SignalingBackend;
import hosting.play.agent.platform.BedrockTarget;
import hosting.play.agent.platform.LocalBackend;
import hosting.play.agent.protocol.Frame;
import hosting.play.agent.protocol.FrameDecoder;
import hosting.play.agent.protocol.FrameEncoder;
import hosting.play.agent.protocol.FrameType;
import hosting.play.agent.protocol.PacketDecoder;
import hosting.play.agent.protocol.PacketEncoder;
import hosting.play.agent.protocol.Protocol;
import hosting.play.agent.protocol.message.Attach;
import hosting.play.agent.protocol.message.Stream;
import io.netty.channel.Channel;
import io.netty.channel.ChannelFuture;
import io.netty.channel.ChannelFutureListener;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import io.netty.channel.EventLoopGroup;
import io.netty.handler.ssl.SslHandshakeCompletionEvent;
import io.netty.util.ReferenceCountUtil;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.UnknownHostException;
import java.util.ArrayDeque;
import java.util.Queue;
import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * Attaches a data connection to a PoP and bridges it to the local server once a player is streamed to it
 * @author santio
 */
final class DataHandler extends ChannelInboundHandlerAdapter {
    private static final String PACKET_DECODER = "packet-decoder";
    private static final String PACKET_ENCODER = "packet-encoder";

    private @Nullable ChannelFuture backend;
    private @Nullable String kind;

    private final Queue<Object> pending = new ArrayDeque<>();

    private final PopConnection connection;
    private final String session;
    private final long open;
    private boolean streaming;

    DataHandler(PopConnection connection, String session, long open) {
        this.connection = connection;
        this.session = session;
        this.open = open;
    }

    private boolean pooled() {
        return this.open == 0;
    }

    @Override
    public void userEventTriggered(ChannelHandlerContext ctx, Object event) {
        if (!(event instanceof SslHandshakeCompletionEvent handshake)) {
            ctx.fireUserEventTriggered(event);
            return;
        }

        if (!handshake.isSuccess()) {
            this.connection.logger().warn("Failed to verify PoP {}: {}", this.connection.pop().displayName(), handshake.cause().getMessage());
            ctx.close();
            return;
        }

        ctx.writeAndFlush(Frame.json(FrameType.ATTACH, new Attach(this.session, this.open)))
            .addListener(ChannelFutureListener.CLOSE_ON_FAILURE);

        if (this.pooled()) this.connection.attached(ctx.channel(), this.session);
    }

    @Override
    public void channelRead(ChannelHandlerContext ctx, Object msg) {
        if (this.streaming) {
            this.pending.add(msg);
            return;
        }

        if (!(msg instanceof Frame frame)) {
            ReferenceCountUtil.release(msg);
            return;
        }

        if (frame.type() == FrameType.STREAM) this.stream(ctx, frame.read(Stream.class));
    }

    private void stream(ChannelHandlerContext ctx, Stream stream) {
        this.streaming = true;
        this.kind = stream.kind();

        if (this.pooled()) this.connection.streamed(ctx.channel());

        final @Nullable InetSocketAddress client = this.address(stream.client());
        if (client == null) {
            ctx.close();
            return;
        }

        switch (stream.kind()) {
            case Protocol.KIND_JAVA -> this.raw(ctx, this.connection.agent().platform().javaBackend(), client);
            case Protocol.KIND_BEDROCK, Protocol.KIND_NETHERNET_SIGNALING, Protocol.KIND_NETHERNET_RELAY -> this.bedrock(ctx, stream.kind(), client);
            default -> {
                this.connection.logger().debug("Rejected unsupported {} stream from {}", stream.kind(), client);
                ctx.close();
            }
        }
    }

    private void bedrock(ChannelHandlerContext ctx, String kind, InetSocketAddress client) {
        final @Nullable BedrockTarget target = this.connection.agent().platform().bedrock();
        if (target == null) {
            this.connection.logger().debug("Rejected {} stream from {}, the server does not accept Bedrock players", kind, client);
            ctx.close();
            return;
        }

        final EventLoopGroup group = this.connection.agent().group();
        switch (kind) {
            case Protocol.KIND_BEDROCK -> this.packets(ctx, new RakNetBackend(group, target), client);
            case Protocol.KIND_NETHERNET_SIGNALING -> this.raw(ctx, new SignalingBackend(group, target), client);
            default -> this.relay(ctx, target);
        }
    }

    private void raw(ChannelHandlerContext ctx, LocalBackend backend, InetSocketAddress client) {
        ctx.channel().config().setAutoRead(false);
        ctx.pipeline().remove(FrameDecoder.class);
        ctx.pipeline().remove(FrameEncoder.class);

        this.connect(ctx, backend, client);
    }

    private void packets(ChannelHandlerContext ctx, LocalBackend backend, InetSocketAddress client) {
        ctx.channel().config().setAutoRead(false);
        ctx.pipeline().addAfter(PopConnection.DECODER, PACKET_DECODER, PacketDecoder.INSTANCE);
        ctx.pipeline().addAfter(PopConnection.ENCODER, PACKET_ENCODER, PacketEncoder.INSTANCE);

        this.connect(ctx, backend, client);
    }

    private void relay(ChannelHandlerContext ctx, BedrockTarget target) {
        ctx.pipeline().addAfter(PopConnection.ENCODER, PACKET_ENCODER, PacketEncoder.INSTANCE);
        ctx.pipeline().replace(this, "relay", new NetherNetRelay(this.connection.logger(), target));
    }

    private void connect(ChannelHandlerContext ctx, LocalBackend backend, InetSocketAddress client) {
        final Channel tunnel = ctx.channel();

        this.backend = backend.connect(client, new Pipe(tunnel));
        this.backend.addListener((ChannelFuture future) -> tunnel.eventLoop().execute(() -> this.bridge(ctx, future)));
    }

    private void bridge(ChannelHandlerContext ctx, ChannelFuture future) {
        if (!future.isSuccess()) {
            this.connectFailed(future.cause());
            ctx.close();
            return;
        }

        final Channel backend = future.channel();
        if (!ctx.channel().isActive()) {
            backend.close();
            return;
        }

        while (!this.pending.isEmpty()) {
            backend.write(this.pending.poll()).addListener(ChannelFutureListener.CLOSE_ON_FAILURE);
        }

        backend.flush();

        ctx.pipeline().replace(this, "pipe", new Pipe(backend));
        ctx.channel().config().setAutoRead(true);
    }

    private void connectFailed(Throwable cause) {
        if (Protocol.KIND_NETHERNET_SIGNALING.equals(this.kind)) {
            this.connection.logger().debug("Failed to reach the NetherNet signaling of the local Bedrock server", cause);
            return;
        }

        this.connection.logger().warn("Failed to connect a {} player to the local server: {}", this.kind, cause.getMessage());
        this.connection.logger().debug("Failed to connect a {} player to the local server", this.kind, cause);
    }

    private @Nullable InetSocketAddress address(Stream.Client client) {
        try {
            return new InetSocketAddress(InetAddress.getByName(client.address()), client.port());
        } catch (UnknownHostException | IllegalArgumentException error) {
            this.connection.logger().warn("Received an invalid player address {} from a PoP", client.address());
            return null;
        }
    }

    @Override
    public void channelInactive(ChannelHandlerContext ctx) {
        if (this.pooled() && !this.streaming) this.connection.idleClosed(ctx.channel());

        while (!this.pending.isEmpty()) {
            ReferenceCountUtil.release(this.pending.poll());
        }

        if (this.backend != null) {
            this.backend.addListener((ChannelFuture future) -> future.channel().close());
        }
    }

    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) {
        this.connection.logger().debug("Closing data connection to {}", this.connection.pop().displayName(), cause);
        ctx.close();
    }
}
