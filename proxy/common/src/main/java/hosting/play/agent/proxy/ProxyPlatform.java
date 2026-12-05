package hosting.play.agent.proxy;

import hosting.play.agent.platform.AgentPlatform;
import hosting.play.agent.platform.AgentStorage;
import hosting.play.agent.platform.PlayerCount;
import hosting.play.agent.platform.PlayerLimit;
import java.util.Collection;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.function.Supplier;
import org.checkerframework.checker.nullness.qual.Nullable;
import org.slf4j.Logger;

/**
 * Exposes a proxy to the tunnel agent
 * @author polar
 */
record ProxyPlatform(
    String software,
    Logger logger,
    AgentStorage storage,
    PlayerLimit limit,
    Supplier<Collection<UUID>> online
) implements AgentPlatform {

    @Override
    public int tunnelTtl() {
        return 72;
    }

    @Override
    public boolean replacesInvalidTunnel() {
        return false;
    }

    @Override
    public void maxPlayers(@Nullable Integer limit) {
        this.limit.set(limit);
    }

    @Override
    public CompletionStage<PlayerCount> players() {
        return CompletableFuture.completedFuture(PlayerCount.of(this.online.get()));
    }
}
