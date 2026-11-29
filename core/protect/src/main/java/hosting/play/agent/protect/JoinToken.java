package hosting.play.agent.protect;

/**
 * The response of {@code POST /agent/join}, a short-lived token to connect to central with
 * @param token the join token sent in the hello message
 * @param hostname the hostname players join with
 * @param central the address of central as {@code host:port}
 * @param expiresAt when the token expires, as an ISO timestamp
 * @author santio
 */
public record JoinToken(String token, String hostname, String central, String expiresAt) {}
