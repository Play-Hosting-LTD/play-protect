package hosting.play.agent.paper.network;

import io.netty.channel.Channel;
import io.netty.channel.socket.nio.NioSocketChannel;
import java.net.InetSocketAddress;
import java.nio.channels.SocketChannel;
import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * A server side connection of a tunnelled player, reporting the player's real address as its remote address
 * @author santio
 */
final class TunnelSocketChannel extends NioSocketChannel {
    private final @Nullable InetSocketAddress client;

    TunnelSocketChannel(Channel parent, SocketChannel socket, @Nullable InetSocketAddress client) {
        super(parent, socket);
        this.client = client;
    }

    @Override
    public InetSocketAddress remoteAddress() {
        return this.client == null ? super.remoteAddress() : this.client;
    }
}
