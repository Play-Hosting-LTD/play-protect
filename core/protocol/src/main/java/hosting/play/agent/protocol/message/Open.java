package hosting.play.agent.protocol.message;

import com.google.gson.annotations.SerializedName;
import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * Asks the agent to open a session link for a player waiting on a worker
 * @param sessionId the id of the session, used for logging
 * @param kind the kind of session
 * @param dial the {@code host:port} of the worker to connect to, never cached
 * @param token the session token to send in the hello of the link
 * @param playerAddress the {@code host:port} of the player, which the local server should see
 * @param expiresAt when the session token expires, in milliseconds since the epoch
 * @author santio
 */
public record Open(
    @SerializedName("session_id") @Nullable String sessionId,
    @Nullable String kind,
    @Nullable String dial,
    @Nullable String token,
    @SerializedName("player_addr") @Nullable String playerAddress,
    @SerializedName("expires_at") long expiresAt
) {}
