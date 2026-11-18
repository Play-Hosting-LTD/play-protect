package hosting.play.agent.paper;

import hosting.play.agent.platform.AgentStorage;
import lombok.RequiredArgsConstructor;
import org.bukkit.plugin.java.JavaPlugin;
import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * Stores the agent settings and tunnel token in the plugin's config.yml
 * @author santio
 */
@RequiredArgsConstructor
public final class PaperStorage implements AgentStorage {
    private static final String API_URL = "api-url";
    private static final String TOKEN = "token";
    private static final String BEDROCK_PORT = "bedrock.port";
    private static final String BEDROCK_PROXY_PROTOCOL = "bedrock.proxy-protocol";
    private static final String DEFAULT_API_URL = "https://tunnel.play.hosting";

    private final JavaPlugin plugin;

    @Override
    public synchronized String apiUrl() {
        return this.plugin.getConfig().getString(API_URL, DEFAULT_API_URL);
    }

    @Override
    public synchronized @Nullable String token() {
        final @Nullable String token = this.plugin.getConfig().getString(TOKEN);
        if (token == null || token.isBlank()) return null;

        return token.trim();
    }

    @Override
    public synchronized void saveToken(String token) {
        this.plugin.getConfig().set(TOKEN, token);
        this.plugin.saveConfig();
    }

    @Override
    public synchronized int bedrockPort() {
        return this.plugin.getConfig().getInt(BEDROCK_PORT, 0);
    }

    @Override
    public synchronized boolean bedrockProxyProtocol() {
        return this.plugin.getConfig().getBoolean(BEDROCK_PROXY_PROTOCOL, false);
    }
}
