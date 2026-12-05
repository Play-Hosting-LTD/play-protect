package hosting.play.agent.platform;

import java.util.concurrent.CompletionStage;
import org.checkerframework.checker.nullness.qual.Nullable;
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

    /**
     * Sets the maximum player count based on what the control server told us
     * @param limit The player count limit, or null to go back to default behaviour
     */
    void maxPlayers(@Nullable Integer limit);

    /**
     * @return the players online
     */
    CompletionStage<PlayerCount> players();
}
