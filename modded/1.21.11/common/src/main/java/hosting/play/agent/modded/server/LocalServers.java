package hosting.play.agent.modded.server;

import hosting.play.agent.modded.PlayHostingMod;
import hosting.play.agent.modded.mixin.ServerConnectionListenerAccessor;
import hosting.play.agent.platform.PlayerCount;
import io.netty.channel.Channel;
import io.netty.channel.ChannelFuture;
import io.netty.channel.socket.ServerSocketChannel;
import java.util.List;
import java.util.concurrent.CompletionStage;
import lombok.experimental.UtilityClass;
import net.minecraft.SharedConstants;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerConnectionListener;
import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * What singleplayer worlds and dedicated servers share when exposed to the tunnel agent
 * @author santio
 */
@UtilityClass
public class LocalServers {

    /**
     * @return free text describing the game and mod, for example {@code minecraft/26.3 playhosting-mod/1.0.0}
     */
    public String software() {
        return "minecraft/" + SharedConstants.getCurrentVersion().name() + " playhosting-mod/" + PlayHostingMod.VERSION;
    }

    /**
     * @param server the server to look up
     * @return the channel the server accepts Java players on
     * @throws IllegalStateException if the server is not listening for Java players
     */
    public Channel channel(MinecraftServer server) {
        final @Nullable ServerConnectionListener listener = server.getConnection();
        if (listener == null) throw new IllegalStateException("the server is not listening for players");

        final List<ChannelFuture> channels = ((ServerConnectionListenerAccessor) listener).playhosting$channels();

        for (final ChannelFuture future : List.copyOf(channels)) {
            if (future.channel() instanceof ServerSocketChannel channel) return channel;
        }

        throw new IllegalStateException("the server is not listening for players");
    }

    /**
     * @param server the server to change
     * @param limit the limit set on the play.hosting dashboard, or null to restore the server's own limit
     */
    public void maxPlayers(MinecraftServer server, @Nullable Integer limit) {
        ((MaxPlayersOverride) server).playhosting$maxPlayers(limit);
    }

    /**
     * @param server the server to count the players of
     * @return the players online, counted on the server thread
     */
    public CompletionStage<PlayerCount> players(MinecraftServer server) {
        return server.submit(() -> PlayerCount.of(server.getPlayerList().getPlayers().stream().map(ServerPlayer::getUUID).toList()));
    }
}
