package hosting.play.agent.modded.tunnel;

import hosting.play.agent.platform.AgentPlatform;
import hosting.play.agent.platform.AgentStorage;
import hosting.play.agent.platform.PlayerCount;
import java.util.concurrent.CompletionStage;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;
import org.checkerframework.checker.nullness.qual.Nullable;
import org.slf4j.Logger;

/**
 * Exposes a server running with the mod to the tunnel agent
 * @author santio
 */
@Accessors(fluent = true)
@RequiredArgsConstructor
public final class ModdedPlatform implements AgentPlatform {
    private final LocalServer server;

    @Getter private final Logger logger;
    @Getter private final AgentStorage storage;

    @Override
    public String software() {
        return this.server.software();
    }

    @Override
    public int tunnelTtl() {
        return this.server.dedicated() ? 72 : 36;
    }

    @Override
    public boolean replacesInvalidTunnel() {
        return !this.server.dedicated();
    }

    @Override
    public void maxPlayers(@Nullable Integer limit) {
        this.server.maxPlayers(limit);
    }

    @Override
    public CompletionStage<PlayerCount> players() {
        return this.server.players();
    }
}
