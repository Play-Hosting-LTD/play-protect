package hosting.play.agent.tunnel.session;

import hosting.play.agent.network.Addresses;
import hosting.play.agent.network.DatagramContents;
import hosting.play.agent.network.Sockets;
import hosting.play.agent.platform.LocalBackend;
import hosting.play.agent.protocol.Dsp;
import hosting.play.agent.protocol.MessageDecoder;
import hosting.play.agent.protocol.MessageEncoder;
import hosting.play.agent.protocol.message.Open;
import io.netty.bootstrap.Bootstrap;
import io.netty.channel.Channel;
import io.netty.channel.ChannelFuture;
import io.netty.channel.ChannelHandler;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.socket.DatagramChannel;
import io.netty.channel.socket.SocketChannel;
import io.netty.channel.socket.nio.NioDatagramChannel;
import java.net.InetSocketAddress;
import java.net.UnknownHostException;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Supplier;
import lombok.RequiredArgsConstructor;
import org.checkerframework.checker.nullness.qual.Nullable;
import org.slf4j.Logger;

/**
 * Links each session central sends to the local server
 * @author polar
 */
@RequiredArgsConstructor
public final class SessionLinker {
    private final Logger logger;
    private final EventLoopGroup group;
    private final LocalBackend backend;
    private final Supplier<@Nullable InetSocketAddress> voiceChat;

    /**
     * Opens a session link in the background, ignoring messages it cannot link
     * @param open the message central sent
     * @param reject called with the reason shown to the player if the session could not be linked
     */
    public void open(Open open, Consumer<String> reject) {
        this.group.next().execute(() -> {
            final @Nullable SessionRequest request = this.validate(open);
            if (request == null) return;

            if (request.kind().equals(Dsp.KIND_VOICE_CHAT)) {
                this.linkVoice(request, reject);
                return;
            }

            this.linkPlayer(request, open.playerAddress(), reject);
        });
    }

    private @Nullable SessionRequest validate(Open open) {
        final String session = Objects.requireNonNullElse(open.sessionId(), "unknown");

        final @Nullable String kind = open.kind();
        if (!Dsp.KIND_PLAYER.equals(kind) && !Dsp.KIND_VOICE_CHAT.equals(kind)) {
            this.logger.debug("Ignoring session {} of unsupported kind {}", session, kind);
            return null;
        }

        final @Nullable String dial = open.dial();
        final @Nullable String token = open.token();
        if (dial == null || token == null) {
            this.logger.warn("Ignoring session {}, play.hosting sent an incomplete open message", session);
            return null;
        }

        try {
            final InetSocketAddress worker = Addresses.unresolved(dial);
            return new SessionRequest(session, kind, token, worker);
        } catch (IllegalArgumentException error) {
            this.logger.warn("Ignoring session {}, play.hosting sent an invalid address: {}", session, error.getMessage());
            return null;
        }
    }

    private void linkPlayer(SessionRequest request, @Nullable String playerAddress, Consumer<String> reject) {
        final @Nullable InetSocketAddress player = this.resolvePlayer(request, playerAddress);
        if (player == null) return;

        final ChannelFuture local = this.backend.connect(player, new ChannelInitializer<Channel>() {
            @Override
            protected void initChannel(Channel channel) {
                channel.config().setAutoRead(false);
            }
        });

        this.dial(request, local, List.of(), reject);
    }

    private @Nullable InetSocketAddress resolvePlayer(SessionRequest request, @Nullable String playerAddress) {
        if (playerAddress == null) {
            this.logger.warn("Ignoring session {}, play.hosting sent an incomplete open message", request.session());
            return null;
        }

        try {
            return Addresses.resolved(playerAddress);
        } catch (IllegalArgumentException | UnknownHostException error) {
            this.logger.warn("Ignoring session {}, play.hosting sent an invalid address: {}", request.session(), error.getMessage());
            return null;
        }
    }

    private void linkVoice(SessionRequest request, Consumer<String> reject) {
        final @Nullable InetSocketAddress server = this.voiceChat.get();
        if (server == null) {
            this.logger.debug("Rejecting voice chat session {}, no voice chat server is running", request.session());
            reject.accept("Voice chat is not available on this server");
            return;
        }

        final ChannelFuture local = new Bootstrap()
            .group(this.group)
            .channel(NioDatagramChannel.class)
            .handler(new ChannelInitializer<DatagramChannel>() {
                @Override
                protected void initChannel(DatagramChannel channel) {
                    channel.config().setAutoRead(false);
                    channel.pipeline().addLast("datagrams", DatagramContents.INSTANCE);
                }
            })
            .connect(server);

        this.dial(request, local, List.of(Dsp.datagramDecoder(), Dsp.datagramEncoder()), reject);
    }

    private void dial(SessionRequest request, ChannelFuture local, List<ChannelHandler> framing, Consumer<String> reject) {
        final SessionHandler handler = new SessionHandler(this.logger, local, request, framing);
        final ChannelFuture link = Sockets.bootstrap(this.group)
            .handler(new ChannelInitializer<SocketChannel>() {
                @Override
                protected void initChannel(SocketChannel channel) {
                    channel.pipeline()
                        .addLast("decoder", new MessageDecoder())
                        .addLast("encoder", MessageEncoder.INSTANCE)
                        .addLast("handler", handler);
                }
            })
            .connect(request.worker());

        link.addListener((ChannelFuture result) -> {
            if (result.isSuccess()) return;

            this.logger.warn("Failed to reach the play.hosting worker for session {}: {}", request.session(), result.cause().getMessage());
            reject.accept("Failed to reach play.hosting");
            local.addListener((ChannelFuture future) -> future.channel().close());
        });
    }
}
