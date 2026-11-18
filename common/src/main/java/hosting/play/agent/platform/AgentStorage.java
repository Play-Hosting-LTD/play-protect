package hosting.play.agent.platform;

import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * Persistent settings of the agent, implemented by each platform
 * @author santio
 */
public interface AgentStorage {

    /**
     * @return the base URL of the sun API
     */
    String apiUrl();

    /**
     * @return the tunnel token, or null if the agent has not been set up yet
     */
    @Nullable String token();

    /**
     * Persists a new tunnel token
     * @param token the token to store
     */
    void saveToken(String token);

    /**
     * @return the local port of the Bedrock server, or 0 to detect it from the platform
     */
    int bedrockPort();

    /**
     * @return whether the Bedrock server expects a PROXY protocol v2 header from the agent
     */
    boolean bedrockProxyProtocol();
}
