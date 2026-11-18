package hosting.play.agent.protocol.message;

/**
 * Asks the agent to dial a new data connection for a waiting player
 * @param id the id to attach the data connection with
 * @author santio
 */
public record Open(long id) {}
