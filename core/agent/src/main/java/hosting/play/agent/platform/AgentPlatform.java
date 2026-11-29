package hosting.play.agent.platform;

import org.slf4j.Logger;

/**
 * Everything the tunnel agent needs from the server platform it runs on
 * @author santio
 */
public interface AgentPlatform {

    /**
     * @return free text describing the server and agent, for example {@code paper/1.21.11 playhosting-agent/1.0.0}
     */
    String software();

    /**
     * @return the logger the agent should log to
     */
    Logger logger();

    /**
     * @return the storage holding the settings and tunnel token
     */
    AgentStorage storage();

    /**
     * @return the hours protect keeps a newly created tunnel once the agent stops using it, at most 72
     */
    int tunnelTtl();

    /**
     * @return whether a stored token protect no longer accepts is replaced with a new tunnel on start, instead of stopping
     */
    boolean replacesInvalidTunnel();
}
