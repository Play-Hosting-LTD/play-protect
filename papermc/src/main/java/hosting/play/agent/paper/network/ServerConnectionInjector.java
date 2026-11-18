package hosting.play.agent.paper.network;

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
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import org.bukkit.Bukkit;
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
     * @throws ReflectiveOperationException if the server's network internals could not be found
     */
    public void inject() throws ReflectiveOperationException {
        final ChannelHandler childHandler = this.childHandler(this.serverChannel());

        this.server = new ServerBootstrap()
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

    private Channel serverChannel() throws ReflectiveOperationException {
        final Object craftServer = Bukkit.getServer();
        final Object minecraftServer = craftServer.getClass().getMethod("getServer").invoke(craftServer);
        final Object listener = minecraftServer.getClass().getMethod("getConnection").invoke(minecraftServer);

        for (final Field field : listener.getClass().getDeclaredFields()) {
            if (!List.class.isAssignableFrom(field.getType())) continue;

            field.setAccessible(true);

            final List<?> values = (List<?>) field.get(listener);
            for (final Object value : List.copyOf(values)) {
                if (value instanceof ChannelFuture future) return future.channel();
            }
        }

        throw new ReflectiveOperationException("failed to find the server channel, is the server listening?");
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
