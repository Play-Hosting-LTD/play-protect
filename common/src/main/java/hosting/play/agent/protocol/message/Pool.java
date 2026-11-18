package hosting.play.agent.protocol.message;

/**
 * Tells the agent how many idle data connections to keep attached
 * @param size the amount of idle connections
 * @author santio
 */
public record Pool(int size) {}
