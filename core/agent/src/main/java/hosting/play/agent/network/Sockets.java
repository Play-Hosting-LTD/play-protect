package hosting.play.agent.network;

import io.netty.bootstrap.Bootstrap;
import io.netty.channel.ChannelOption;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.socket.nio.NioChannelOption;
import io.netty.channel.socket.nio.NioSocketChannel;
import java.io.IOException;
import java.net.SocketOption;
import java.nio.channels.SocketChannel;
import java.util.Set;
import jdk.net.ExtendedSocketOptions;
import lombok.experimental.UtilityClass;

/**
 * Creates TCP bootstraps configured for long-lived connections to play.hosting
 * @author santio
 */
@UtilityClass
public class Sockets {
    private static final int CONNECT_TIMEOUT_MILLIS = 10_000;
    private static final int KEEPALIVE_SECONDS = 15;
    private static final int KEEPALIVE_PROBES = 3;

    private static final Set<SocketOption<?>> SUPPORTED = supportedOptions();

    /**
     * Creates a bootstrap with TCP keepalive of about 15 seconds, so home routers and CGNAT keep idle mappings
     * @param group the event loop group to connect on
     * @return the configured bootstrap
     */
    public static Bootstrap bootstrap(EventLoopGroup group) {
        final Bootstrap bootstrap = new Bootstrap()
            .group(group)
            .channel(NioSocketChannel.class)
            .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, CONNECT_TIMEOUT_MILLIS)
            .option(ChannelOption.TCP_NODELAY, true)
            .option(ChannelOption.SO_KEEPALIVE, true);

        if (SUPPORTED.contains(ExtendedSocketOptions.TCP_KEEPIDLE)) {
            bootstrap.option(NioChannelOption.of(ExtendedSocketOptions.TCP_KEEPIDLE), KEEPALIVE_SECONDS);
        }

        if (SUPPORTED.contains(ExtendedSocketOptions.TCP_KEEPINTERVAL)) {
            bootstrap.option(NioChannelOption.of(ExtendedSocketOptions.TCP_KEEPINTERVAL), KEEPALIVE_SECONDS);
        }

        if (SUPPORTED.contains(ExtendedSocketOptions.TCP_KEEPCOUNT)) {
            bootstrap.option(NioChannelOption.of(ExtendedSocketOptions.TCP_KEEPCOUNT), KEEPALIVE_PROBES);
        }

        return bootstrap;
    }

    private static Set<SocketOption<?>> supportedOptions() {
        try (final SocketChannel channel = SocketChannel.open()) {
            return channel.supportedOptions();
        } catch (IOException | UnsupportedOperationException error) {
            return Set.of();
        }
    }
}
