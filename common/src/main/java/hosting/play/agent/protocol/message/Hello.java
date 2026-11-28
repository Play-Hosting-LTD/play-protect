package hosting.play.agent.protocol.message;

/**
 * The first message on every connection, authenticating it with a join token or a session token
 * @param token the token issued for this connection
 * @author santio
 */
public record Hello(String token) {}
