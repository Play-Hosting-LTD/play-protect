package hosting.play.agent.bedrock;

import hosting.play.agent.platform.BedrockTarget;
import hosting.play.agent.protocol.Frame;
import hosting.play.agent.protocol.FrameType;
import hosting.play.agent.protocol.Protocol;
import hosting.play.agent.protocol.message.RelayAddress;
import io.netty.bootstrap.Bootstrap;
import io.netty.buffer.Unpooled;
import io.netty.channel.Channel;
import io.netty.channel.ChannelFuture;
import io.netty.channel.ChannelFutureListener;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import io.netty.channel.ChannelOption;
import io.netty.channel.FixedRecvByteBufAllocator;
import io.netty.channel.SimpleChannelInboundHandler;
import io.netty.channel.socket.DatagramPacket;
import io.netty.channel.socket.nio.NioDatagramChannel;
import io.netty.util.ReferenceCountUtil;
import java.io.IOException;
import java.net.DatagramSocket;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.UnknownHostException;
import java.time.Duration;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;
import org.checkerframework.checker.nullness.qual.Nullable;
import org.slf4j.Logger;

/**
 * Relays the NetherNet (WebRTC) datagrams of a {@code nethernet-relay} stream between the PoP and the local Bedrock
 * server, from a UDP socket the PoP announces to the server as the player's only candidate
 * @author santio
 */
public final class NetherNetRelay extends ChannelInboundHandlerAdapter {
    private static final Duration NEGOTIATION_TIMEOUT = Duration.ofSeconds(20);
    private static final Duration CHECK_INTERVAL = Duration.ofSeconds(5);
    private static final Pattern IP_LITERAL = Pattern.compile("[0-9A-Fa-f:.]+");
    private static final int MAX_DATAGRAM_SIZE = 4 * 1024;

    private @Nullable Channel socket;
    private @Nullable InetSocketAddress target;
    private @Nullable ScheduledFuture<?> check;

    private final Logger logger;
    private final BedrockTarget bedrock;
    private long started;
    private long lastFromPop;
    private long lastFromServer;

    public NetherNetRelay(Logger logger, BedrockTarget bedrock) {
        this.logger = logger;
        this.bedrock = bedrock;
    }

    @Override
    public void handlerAdded(ChannelHandlerContext ctx) {
        final Channel tunnel = ctx.channel();
        tunnel.config().setAutoRead(false);
        this.started = System.nanoTime();

        final InetAddress local;
        try {
            local = localAddressToward(this.bedrock.address());
        } catch (IOException error) {
            this.logger.warn("Failed to find a route to the Bedrock server at {}: {}", this.bedrock.address(), error.getMessage());
            ctx.close();
            return;
        }

        new Bootstrap()
            .group(tunnel.eventLoop())
            .channel(NioDatagramChannel.class)
            .option(ChannelOption.RCVBUF_ALLOCATOR, new FixedRecvByteBufAllocator(MAX_DATAGRAM_SIZE))
            .handler(new ServerDatagrams(tunnel))
            .bind(new InetSocketAddress(local, 0))
            .addListener((ChannelFuture future) -> this.bound(ctx, future));
    }

    private void bound(ChannelHandlerContext ctx, ChannelFuture future) {
        if (!future.isSuccess()) {
            this.logger.warn("Failed to open a NetherNet relay socket: {}", future.cause().getMessage());
            ctx.close();
            return;
        }

        final Channel socket = future.channel();
        final Channel tunnel = ctx.channel();
        if (!tunnel.isActive()) {
            socket.close();
            return;
        }

        this.socket = socket;

        final RelayAddress bound = new RelayAddress(format((InetSocketAddress) socket.localAddress()));
        tunnel.writeAndFlush(Frame.json(FrameType.RELAY_BOUND, bound)).addListener(ChannelFutureListener.CLOSE_ON_FAILURE);

        final long interval = CHECK_INTERVAL.toMillis();
        this.check = tunnel.eventLoop().scheduleAtFixedRate(() -> this.check(ctx), interval, interval, TimeUnit.MILLISECONDS);

        tunnel.config().setAutoRead(true);
    }

    @Override
    public void channelRead(ChannelHandlerContext ctx, Object msg) {
        if (!(msg instanceof Frame frame)) {
            ReferenceCountUtil.release(msg);
            return;
        }

        switch (frame.type()) {
            case RELAY_TARGET -> this.connect(ctx, frame.read(RelayAddress.class));
            case PACKET -> this.forward(frame.payload());
            case null, default -> ctx.close();
        }
    }

    private void connect(ChannelHandlerContext ctx, RelayAddress message) {
        if (this.socket == null || this.target != null) {
            ctx.close();
            return;
        }

        final @Nullable InetSocketAddress target = parse(message.address());
        if (target == null || !this.local(target.getAddress())) {
            this.logger.warn("Refused to relay NetherNet traffic to {}, it is not the local Bedrock server", message.address());
            ctx.close();
            return;
        }

        final long now = System.nanoTime();
        this.target = target;
        this.lastFromPop = now;
        this.lastFromServer = now;
    }

    private boolean local(InetAddress address) {
        final @Nullable Channel socket = this.socket;
        if (socket != null && address.equals(((InetSocketAddress) socket.localAddress()).getAddress())) return true;

        return address.equals(this.bedrock.address().getAddress());
    }

    private void forward(byte[] payload) {
        final @Nullable Channel socket = this.socket;
        final @Nullable InetSocketAddress target = this.target;
        if (socket == null || target == null) return;

        this.lastFromPop = System.nanoTime();
        socket.write(new DatagramPacket(Unpooled.wrappedBuffer(payload), target));
    }

    @Override
    public void channelReadComplete(ChannelHandlerContext ctx) {
        if (this.socket != null) this.socket.flush();
    }

    private void check(ChannelHandlerContext ctx) {
        final long now = System.nanoTime();
        final long idle = Protocol.RELAY_IDLE_TIMEOUT.toNanos();

        final boolean expired = this.target == null
            ? now - this.started > NEGOTIATION_TIMEOUT.toNanos()
            : now - this.lastFromPop > idle || now - this.lastFromServer > idle;

        if (expired) ctx.close();
    }

    @Override
    public void channelInactive(ChannelHandlerContext ctx) {
        if (this.check != null) this.check.cancel(false);
        if (this.socket != null) this.socket.close();
    }

    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) {
        this.logger.debug("Closing NetherNet relay", cause);
        ctx.close();
    }

    private static InetAddress localAddressToward(InetSocketAddress address) throws IOException {
        try (final DatagramSocket probe = new DatagramSocket()) {
            probe.connect(address);

            final InetAddress local = probe.getLocalAddress();
            return local.isAnyLocalAddress() ? InetAddress.getLoopbackAddress() : local;
        }
    }

    private static String format(InetSocketAddress address) {
        final InetAddress host = address.getAddress();
        final String literal = host.getHostAddress();

        return host instanceof Inet6Address
            ? "[" + literal + "]:" + address.getPort()
            : literal + ":" + address.getPort();
    }

    private static @Nullable InetSocketAddress parse(String value) {
        final int separator = value.lastIndexOf(':');
        if (separator <= 0) return null;

        final String bracketed = value.substring(0, separator);
        final String host = bracketed.startsWith("[") && bracketed.endsWith("]")
            ? bracketed.substring(1, bracketed.length() - 1)
            : bracketed;

        if (!IP_LITERAL.matcher(host).matches()) return null;

        try {
            final int port = Integer.parseInt(value.substring(separator + 1));
            if (port < 1 || port > 65535) return null;

            return new InetSocketAddress(InetAddress.getByName(host), port);
        } catch (NumberFormatException | UnknownHostException error) {
            return null;
        }
    }

    /**
     * Wraps datagrams the Bedrock server sends to the relay socket into Packet frames, dropping them while the
     * tunnel is congested like any other lost datagram
     * @author santio
     */
    private final class ServerDatagrams extends SimpleChannelInboundHandler<DatagramPacket> {
        private final Channel tunnel;

        private ServerDatagrams(Channel tunnel) {
            this.tunnel = tunnel;
        }

        @Override
        protected void channelRead0(ChannelHandlerContext ctx, DatagramPacket packet) {
            final @Nullable InetSocketAddress target = NetherNetRelay.this.target;
            if (target == null || !target.equals(packet.sender())) return;

            NetherNetRelay.this.lastFromServer = System.nanoTime();
            if (this.tunnel.isWritable()) this.tunnel.write(packet.content().retain());
        }

        @Override
        public void channelReadComplete(ChannelHandlerContext ctx) {
            this.tunnel.flush();
        }

        @Override
        public void channelInactive(ChannelHandlerContext ctx) {
            this.tunnel.close();
        }

        @Override
        public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) {
            NetherNetRelay.this.logger.debug("NetherNet relay socket error", cause);
        }
    }
}
