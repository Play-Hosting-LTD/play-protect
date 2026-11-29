package hosting.play.agent.protect;

/**
 * The parts of a tunnel the agent cares about
 * @param id the tunnel id
 * @param hostname the hostname players join with
 * @author santio
 */
public record TunnelInfo(String id, String hostname) {}
