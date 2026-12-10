package hosting.play.agent.modded.server;

import hosting.play.agent.modded.tunnel.LocalServer;
import hosting.play.agent.platform.PlayerCount;
import io.netty.channel.Channel;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import net.minecraft.server.dedicated.DedicatedServer;
import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * Exposes a dedicated server running the mod as the server players are tunneled to
 * @author santio
 */
final class DedicatedLocalServer implements LocalServer {
    private volatile @Nullable DedicatedServer server;

    void attach(DedicatedServer server) {
        this.server = server;
    }

    @Override
    public String software() {
        return LocalServers.software();
    }

    @Override
    public Channel channel() {
        return LocalServers.channel(this.server());
    }

    @Override
    public Path directory() {
        return Path.of("").toAbsolutePath();
    }

    @Override
    public boolean dedicated() {
        return true;
    }

    @Override
    public void maxPlayers(@Nullable Integer limit) {
        final @Nullable DedicatedServer current = this.server;
        if (current != null) LocalServers.maxPlayers(current, limit);
    }

    @Override
    public CompletionStage<PlayerCount> players() {
        final @Nullable DedicatedServer current = this.server;
        if (current == null) return CompletableFuture.completedFuture(PlayerCount.EMPTY);

        return LocalServers.players(current);
    }

    private DedicatedServer server() {
        final @Nullable DedicatedServer current = this.server;
        if (current == null) throw new IllegalStateException("the server is not running yet");

        return current;
    }
}
