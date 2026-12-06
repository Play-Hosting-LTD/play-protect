package hosting.play.agent.network;

import hosting.play.agent.platform.LocalBackend;
import io.netty.bootstrap.Bootstrap;
import io.netty.bootstrap.ServerBootstrap;
import io.netty.channel.Channel;
import io.netty.channel.ChannelFuture;
import io.netty.channel.ChannelHandler;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.ChannelOption;
import io.netty.channel.ChannelPipeline;
import io.netty.channel.ChannelPromise;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.SocketChannel;
import io.netty.channel.socket.nio.NioSocketChannel;
import io.netty.util.concurrent.DefaultThreadFactory;
import java.lang.reflect.Field;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * Hooks into the server's network stack with a loopback-only listener that initializes connections with the
 * server's own channel initializer, so tunnelled players are handled exactly like players connecting to the server
 * port, with their real address
 * @author santio
 */
public final class ServerConnectionInjector implements LocalBackend, AutoCloseable {
    private static final String ACCEPTOR_CLASS = "io.netty.bootstrap.ServerBootstrap$ServerBootstrapAcceptor";
    private static final String PROXY_DECODER_CLASS = "io.netty.handler.codec.haproxy.HAProxyMessageDecoder";
    private static final InetSocketAddress LOOPBACK = new InetSocketAddress(InetAddress.getLoopbackAddress(), 0);

    private volatile @Nullable Channel server;

    private final Map<Integer, InetSocketAddress> clients = new ConcurrentHashMap<>();
    private final EventLoopGroup group = new NioEventLoopGroup(
        Runtime.getRuntime().availableProcessors(),
        new DefaultThreadFactory("playhosting-local", true)
    );

    /**
     * Binds a loopback listener that initializes connections with the server's channel initializer, must be called
     * after the server started listening
     * @param server the channel the server accepts Java players on
     * @return the loopback listener tunnelled players are accepted on
     * @throws ReflectiveOperationException if the server's channel initializer could not be found
     */
    public Channel inject(Channel server) throws ReflectiveOperationException {
        final ChannelHandler childHandler = this.childHandler(server);

        final Channel listener = new ServerBootstrap()
            .group(this.group)
            .channelFactory(() -> new TunnelServerSocketChannel(this.clients))
            .childOption(ChannelOption.TCP_NODELAY, true)
            .childHandler(new ChannelInitializer<SocketChannel>() {
                @Override
                protected void initChannel(SocketChannel channel) {
                    ServerConnectionInjector.this.initialize(channel.pipeline(), childHandler);
                }
            })
            .bind(LOOPBACK)
            .syncUninterruptibly()
            .channel();

        this.server = listener;
        return listener;
    }

    @Override
    public ChannelFuture connect(InetSocketAddress client, ChannelHandler handler) {
        final @Nullable Channel listener = this.server;
        if (listener == null) throw new IllegalStateException("the server network has not been injected yet");

        final Channel channel = new Bootstrap()
            .group(this.group)
            .channel(NioSocketChannel.class)
            .option(ChannelOption.TCP_NODELAY, true)
            .handler(handler)
            .register()
            .channel();

        final ChannelPromise promise = channel.newPromise();

        channel.bind(LOOPBACK).addListener((ChannelFuture bound) -> {
            if (!bound.isSuccess()) {
                promise.tryFailure(bound.cause());
                channel.close();
                return;
            }

            final int port = ((InetSocketAddress) channel.localAddress()).getPort();
            this.clients.put(port, client);
            channel.closeFuture().addListener(closed -> this.clients.remove(port, client));

            channel.connect(listener.localAddress()).addListener((ChannelFuture connected) -> {
                if (connected.isSuccess()) {
                    promise.trySuccess();
                    return;
                }

                promise.tryFailure(connected.cause());
                channel.close();
            });
        });

        return promise;
    }

    /**
     * @param address the remote address of a connection to the server
     * @return whether the connection is a player linked through this listener
     */
    public boolean tunnelled(SocketAddress address) {
        return this.clients.containsValue(address);
    }

    @Override
    public void close() {
        final @Nullable Channel channel = this.server;
        if (channel != null) channel.close().awaitUninterruptibly(1, TimeUnit.SECONDS);

        this.group.shutdownGracefully(0, 1, TimeUnit.SECONDS);
    }

    private void initialize(ChannelPipeline pipeline, ChannelHandler childHandler) {
        pipeline.addLast(childHandler);

        pipeline.forEach(entry -> {
            if (entry.getValue().getClass().getName().equals(PROXY_DECODER_CLASS)) pipeline.remove(entry.getValue());
        });
    }

    private ChannelHandler childHandler(Channel server) throws ReflectiveOperationException {
        for (final Map.Entry<String, ChannelHandler> entry : server.pipeline()) {
            final ChannelHandler handler = entry.getValue();
            if (!handler.getClass().getName().equals(ACCEPTOR_CLASS)) continue;

            final Field field = handler.getClass().getDeclaredField("childHandler");
            field.setAccessible(true);

            return (ChannelHandler) field.get(handler);
        }

        throw new ReflectiveOperationException("failed to find the child handler of the server channel");
    }
}
