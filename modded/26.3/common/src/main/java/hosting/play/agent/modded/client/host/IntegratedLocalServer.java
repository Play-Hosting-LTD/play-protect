package hosting.play.agent.modded.client.host;

import hosting.play.agent.modded.server.LocalServers;
import hosting.play.agent.modded.tunnel.LocalServer;
import hosting.play.agent.platform.PlayerCount;
import io.netty.channel.Channel;
import java.nio.file.Path;
import java.util.concurrent.CompletionStage;
import lombok.RequiredArgsConstructor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.server.IntegratedServer;
import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * Exposes the singleplayer world, opened to LAN, as the server players are tunneled to
 * @author santio
 */
@RequiredArgsConstructor
public final class IntegratedLocalServer implements LocalServer {
    private final IntegratedServer server;

    @Override
    public String software() {
        return LocalServers.software();
    }

    @Override
    public Channel channel() {
        return LocalServers.channel(this.server);
    }

    @Override
    public Path directory() {
        return Minecraft.getInstance().gameDirectory.toPath();
    }

    @Override
    public boolean dedicated() {
        return false;
    }

    @Override
    public void maxPlayers(@Nullable Integer limit) {
        LocalServers.maxPlayers(this.server, limit);
    }

    @Override
    public CompletionStage<PlayerCount> players() {
        return LocalServers.players(this.server);
    }
}
