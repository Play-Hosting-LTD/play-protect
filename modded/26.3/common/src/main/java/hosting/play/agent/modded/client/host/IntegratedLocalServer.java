package hosting.play.agent.modded.client.host;

import hosting.play.agent.modded.PlayHostingMod;
import hosting.play.agent.modded.mixin.ServerConnectionListenerAccessor;
import hosting.play.agent.modded.tunnel.LocalServer;
import io.netty.channel.Channel;
import io.netty.channel.ChannelFuture;
import io.netty.channel.socket.ServerSocketChannel;
import java.nio.file.Path;
import java.util.List;
import lombok.RequiredArgsConstructor;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.server.network.ServerConnectionListener;

/**
 * Exposes the singleplayer world, opened to LAN, as the server players are tunneled to
 * @author santio
 */
@RequiredArgsConstructor
public final class IntegratedLocalServer implements LocalServer {
    private final IntegratedServer server;

    @Override
    public String software() {
        return "minecraft/" + SharedConstants.getCurrentVersion().name() + " playhosting-mod/" + PlayHostingMod.VERSION;
    }

    @Override
    public Channel channel() {
        final ServerConnectionListener listener = this.server.getConnection();
        final List<ChannelFuture> channels = ((ServerConnectionListenerAccessor) listener).playhosting$channels();

        for (final ChannelFuture future : List.copyOf(channels)) {
            if (future.channel() instanceof ServerSocketChannel channel) return channel;
        }

        throw new IllegalStateException("the world is not open to LAN");
    }

    @Override
    public Path gameDirectory() {
        return Minecraft.getInstance().gameDirectory.toPath();
    }
}
