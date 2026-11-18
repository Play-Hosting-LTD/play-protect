package hosting.play.agent.bedrock;

import hosting.play.agent.platform.BedrockTarget;
import hosting.play.agent.platform.LocalBackend;
import io.netty.bootstrap.Bootstrap;
import io.netty.channel.ChannelFuture;
import io.netty.channel.ChannelHandler;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.socket.nio.NioDatagramChannel;
import java.net.InetSocketAddress;
import lombok.RequiredArgsConstructor;
import org.cloudburstmc.netty.channel.raknet.RakChannelFactory;
import org.cloudburstmc.netty.channel.raknet.RakClientChannel;
import org.cloudburstmc.netty.channel.raknet.config.RakChannelOption;

/**
 * Opens a RakNet connection to the local Bedrock server for every Bedrock stream, the opened channel reads and
 * writes game packets as plain buffers starting with {@code 0xFE}
 * @author santio
 */
@RequiredArgsConstructor
public final class RakNetBackend implements LocalBackend {
    private static final int RAKNET_PROTOCOL = 11;
    private static final long CONNECT_TIMEOUT_MILLIS = 10_000;

    private final EventLoopGroup group;
    private final BedrockTarget target;

    @Override
    public ChannelFuture connect(InetSocketAddress client, ChannelHandler handler) {
        return new Bootstrap()
            .group(this.group)
            .channelFactory(RakChannelFactory.client(NioDatagramChannel.class))
            .option(RakChannelOption.RAK_PROTOCOL_VERSION, RAKNET_PROTOCOL)
            .option(RakChannelOption.RAK_CONNECT_TIMEOUT, CONNECT_TIMEOUT_MILLIS)
            .handler(new ChannelInitializer<RakClientChannel>() {
                @Override
                protected void initChannel(RakClientChannel channel) {
                    if (RakNetBackend.this.target.proxyProtocol()) {
                        channel.rakPipeline().addFirst("proxy-protocol", new DatagramProxyHeader(client));
                    }

                    channel.pipeline()
                        .addLast("adapter", RakNetAdapter.INSTANCE)
                        .addLast("handler", handler);
                }
            })
            .connect(this.target.address());
    }
}
