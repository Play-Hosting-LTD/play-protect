package hosting.play.agent.modded.tunnel;

import hosting.play.agent.platform.AgentPlatform;
import hosting.play.agent.platform.AgentStorage;
import hosting.play.agent.platform.BedrockTarget;
import hosting.play.agent.platform.LocalBackend;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;
import org.checkerframework.checker.nullness.qual.Nullable;
import org.slf4j.Logger;

/**
 * Exposes a server running inside the game to the tunnel agent, Bedrock players are not supported
 * @author santio
 */
@Accessors(fluent = true)
@RequiredArgsConstructor
public final class ModdedPlatform implements AgentPlatform {
    private final LocalServer server;

    @Getter private final Logger logger;
    @Getter private final AgentStorage storage;
    @Getter private final LocalBackend javaBackend;

    @Override
    public String software() {
        return this.server.software();
    }

    @Override
    public int javaPort() {
        return this.server.port();
    }

    @Override
    public @Nullable BedrockTarget bedrock() {
        return null;
    }
}
