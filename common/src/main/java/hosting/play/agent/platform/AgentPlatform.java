package hosting.play.agent.platform;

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
     * @return the port the Java server listens on
     */
    int javaPort();

    /**
     * @return the logger the agent should log to
     */
    Logger logger();

    /**
     * @return the storage holding the settings and tunnel token
     */
    AgentStorage storage();

    /**
     * @return the backend Java player streams are bridged to
     */
    LocalBackend javaBackend();

    /**
     * Looks up the local Bedrock server, called for every Bedrock stream since it may start after the agent
     * @return the Bedrock server, or null if the server does not accept Bedrock players
     */
    @Nullable BedrockTarget bedrock();
}
