package hosting.play.agent.protocol.message;

/**
 * Sent by the PoP once the agent is authenticated
 * @param session the secret used to authenticate data connections
 * @param tunnel the tunnel the agent is connected as
 * @param pop the PoP the agent is connected to
 * @param heartbeatSeconds how often the PoP pings the agent
 * @author santio
 */
public record Welcome(String session, Tunnel tunnel, Pop pop, int heartbeatSeconds) {

    /**
     * @param id the tunnel id
     * @param hostname the hostname players join with
     * @author santio
     */
    public record Tunnel(String id, String hostname) {}

    /**
     * @param id the PoP id
     * @param name the PoP name
     * @author santio
     */
    public record Pop(String id, String name) {}
}
