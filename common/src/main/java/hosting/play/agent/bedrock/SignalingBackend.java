package hosting.play.agent.bedrock;

import hosting.play.agent.platform.BedrockTarget;
import hosting.play.agent.platform.LocalBackend;
import hosting.play.agent.util.ProxyProtocol;
import io.netty.bootstrap.Bootstrap;
import io.netty.channel.Channel;
import io.netty.channel.ChannelFuture;
import io.netty.channel.ChannelFutureListener;
import io.netty.channel.ChannelHandler;
import io.netty.channel.ChannelOption;
import io.netty.channel.ChannelPromise;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.socket.nio.NioSocketChannel;
import java.net.InetSocketAddress;
import lombok.RequiredArgsConstructor;

/**
 * Connects NetherNet signaling streams to the HTTP signaling server of the local Bedrock server, which listens on
 * the Bedrock port over TCP
 * @author santio
 */
@RequiredArgsConstructor
public final class SignalingBackend implements LocalBackend {
    private static final int CONNECT_TIMEOUT_MILLIS = 5_000;

    private final EventLoopGroup group;
    private final BedrockTarget target;

    @Override
    public ChannelFuture connect(InetSocketAddress client, ChannelHandler handler) {
        final ChannelFuture connect = new Bootstrap()
            .group(this.group)
            .channel(NioSocketChannel.class)
            .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, CONNECT_TIMEOUT_MILLIS)
            .option(ChannelOption.TCP_NODELAY, true)
            .handler(handler)
            .connect(this.target.address());

        if (!this.target.proxyProtocol()) return connect;

        final Channel channel = connect.channel();
        final ChannelPromise promise = channel.newPromise();

        connect.addListener((ChannelFuture connected) -> {
            if (!connected.isSuccess()) {
                promise.tryFailure(connected.cause());
                return;
            }

            channel.writeAndFlush(ProxyProtocol.header(channel.alloc(), client, this.target.address(), ProxyProtocol.Transport.STREAM))
                .addListener(ChannelFutureListener.CLOSE_ON_FAILURE);

            promise.trySuccess();
        });

        return promise;
    }
}
