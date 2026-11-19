package hosting.play.agent.modded.tunnel;

import hosting.play.agent.platform.AgentStorage;
import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * Keeps the tunnel token in memory only, so every session creates a new tunnel
 * @author santio
 */
public final class MemoryStorage implements AgentStorage {
    private static final String API_URL = "https://tunnel.play.hosting";

    private volatile @Nullable String token;

    @Override
    public String apiUrl() {
        return API_URL;
    }

    @Override
    public @Nullable String token() {
        return this.token;
    }

    @Override
    public void saveToken(String token) {
        this.token = token;
    }

    @Override
    public int bedrockPort() {
        return 0;
    }

    @Override
    public boolean bedrockProxyProtocol() {
        return false;
    }
}
