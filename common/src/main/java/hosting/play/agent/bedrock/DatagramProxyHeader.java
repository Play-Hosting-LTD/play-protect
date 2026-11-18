package hosting.play.agent.bedrock;

import hosting.play.agent.util.ProxyProtocol;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelOutboundHandlerAdapter;
import io.netty.channel.ChannelPromise;
import io.netty.channel.socket.DatagramPacket;
import java.net.InetSocketAddress;
import lombok.RequiredArgsConstructor;

/**
 * Prepends a PROXY protocol v2 header to the first datagram of a RakNet connection, the server remembers the player
 * address for the socket from then on
 * @author santio
 */
@RequiredArgsConstructor
final class DatagramProxyHeader extends ChannelOutboundHandlerAdapter {
    private final InetSocketAddress client;

    @Override
    public void write(ChannelHandlerContext ctx, Object msg, ChannelPromise promise) {
        if (!(msg instanceof DatagramPacket packet)) {
            ctx.write(msg, promise);
            return;
        }

        final ByteBuf header = ProxyProtocol.header(ctx.alloc(), this.client, packet.recipient(), ProxyProtocol.Transport.DATAGRAM);
        final ByteBuf content = Unpooled.wrappedBuffer(header, packet.content());

        ctx.write(new DatagramPacket(content, packet.recipient(), packet.sender()), promise);
        ctx.pipeline().remove(this);
    }
}
