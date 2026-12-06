package hosting.play.agent.protocol.message;

import com.google.gson.annotations.SerializedName;

/**
 * Tells central a session could not be linked, so the player is turned away right away instead of waiting
 * @param sessionId the id of the session that failed
 * @param reason shown to the player, at most 256 characters
 * @author santio
 */
public record OpenFailed(@SerializedName("session_id") String sessionId, String reason) {}
