package hosting.play.agent.tunnel.session;

import hosting.play.agent.network.Addresses;
import hosting.play.agent.network.Sockets;
import hosting.play.agent.platform.LocalBackend;
import hosting.play.agent.protocol.Dsp;
import hosting.play.agent.protocol.MessageDecoder;
import hosting.play.agent.protocol.MessageEncoder;
import hosting.play.agent.protocol.message.Open;
import io.netty.channel.Channel;
import io.netty.channel.ChannelFuture;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.socket.SocketChannel;
import java.net.InetSocketAddress;
import java.net.UnknownHostException;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.checkerframework.checker.nullness.qual.Nullable;
import org.slf4j.Logger;

/**
 * Links each player central sends to the local server
 * @author polar
 */
@RequiredArgsConstructor
public final class SessionLinker {
    private static final String UNKNOWN_SESSION = "unknown";

    private final Logger logger;
    private final EventLoopGroup group;
    private final LocalBackend backend;

    /**
     * Opens a session link in the background, ignoring messages it cannot link
     */
    public void open(Open open) {
        this.group.next().execute(() -> {
            final @Nullable SessionRequest request = this.validate(open);
            if (request != null) this.link(request);
        });
    }

    private @Nullable SessionRequest validate(Open open) {
        final String session = Objects.requireNonNullElse(open.sessionId(), UNKNOWN_SESSION);

        if (!Dsp.KIND_PLAYER.equals(open.kind())) {
            this.logger.debug("Ignoring session {} of unsupported kind {}", session, open.kind());
            return null;
        }

        final @Nullable String dial = open.dial();
        final @Nullable String token = open.token();
        final @Nullable String playerAddress = open.playerAddress();
        if (dial == null || token == null || playerAddress == null) {
            this.logger.warn("Ignoring session {}, play.hosting sent an incomplete open message", session);
            return null;
        }

        try {
            final InetSocketAddress worker = Addresses.unresolved(dial);
            final InetSocketAddress player = Addresses.resolved(playerAddress);

            return new SessionRequest(session, token, worker, player);
        } catch (IllegalArgumentException | UnknownHostException error) {
            this.logger.warn("Ignoring session {}, play.hosting sent an invalid address: {}", session, error.getMessage());
            return null;
        }
    }

    private void link(SessionRequest request) {
        final ChannelFuture local = this.backend.connect(request.player(), new ChannelInitializer<Channel>() {
            @Override
            protected void initChannel(Channel channel) {
                channel.config().setAutoRead(false);
            }
        });

        final SessionHandler handler = new SessionHandler(this.logger, local, request.session(), request.token());
        final ChannelFuture link = Sockets.bootstrap(this.group)
            .handler(new ChannelInitializer<SocketChannel>() {
                @Override
                protected void initChannel(SocketChannel channel) {
                    channel.pipeline()
                        .addLast(SessionHandler.DECODER, new MessageDecoder())
                        .addLast(SessionHandler.ENCODER, MessageEncoder.INSTANCE)
                        .addLast("handler", handler);
                }
            })
            .connect(request.worker());

        link.addListener((ChannelFuture result) -> {
            if (result.isSuccess()) return;

            this.logger.warn("Failed to reach the play.hosting worker for session {}: {}", request.session(), result.cause().getMessage());
            local.addListener((ChannelFuture future) -> future.channel().close());
        });
    }
}
