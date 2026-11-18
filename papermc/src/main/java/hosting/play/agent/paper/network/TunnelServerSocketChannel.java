package hosting.play.agent.paper.network;

import io.netty.channel.socket.nio.NioServerSocketChannel;
import io.netty.util.internal.SocketUtils;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.nio.channels.SocketChannel;
import java.util.List;
import java.util.Map;
import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * A loopback server channel that hands the server channels reporting the real address of the tunnelled player
 * @author santio
 */
final class TunnelServerSocketChannel extends NioServerSocketChannel {
    private final Map<Integer, InetSocketAddress> clients;

    TunnelServerSocketChannel(Map<Integer, InetSocketAddress> clients) {
        this.clients = clients;
    }

    @Override
    protected int doReadMessages(List<Object> buf) throws Exception {
        final @Nullable SocketChannel socket = SocketUtils.accept(this.javaChannel());
        if (socket == null) return 0;

        try {
            final SocketAddress remote = socket.getRemoteAddress();
            final @Nullable InetSocketAddress client = remote instanceof InetSocketAddress address
                ? this.clients.get(address.getPort())
                : null;

            buf.add(new TunnelSocketChannel(this, socket, client));
            return 1;
        } catch (IOException | RuntimeException error) {
            socket.close();
            return 0;
        }
    }
}
