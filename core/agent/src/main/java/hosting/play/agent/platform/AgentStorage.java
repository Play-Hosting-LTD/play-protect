package hosting.play.agent.platform;

import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * Persistent settings of the agent, implemented by each platform
 * @author santio
 */
public interface AgentStorage {

    /**
     * @return the base URL of the protect API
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
     * Forgets the tunnel token, so a new tunnel is created on the next start
     */
    void clearToken();

    /**
     * Reloads the settings from where they are stored
     */
    default void reload() {}
}
