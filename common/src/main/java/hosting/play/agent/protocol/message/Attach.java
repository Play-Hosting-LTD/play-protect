package hosting.play.agent.protocol.message;

/**
 * The first frame on a data connection
 * @param session the session from the Welcome frame
 * @param open the id from an Open frame, or 0 to join the idle pool
 * @author santio
 */
public record Attach(String session, long open) {}
