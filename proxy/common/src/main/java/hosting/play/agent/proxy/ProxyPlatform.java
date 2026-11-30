package hosting.play.agent.proxy;

import hosting.play.agent.platform.AgentPlatform;
import hosting.play.agent.platform.AgentStorage;
import org.slf4j.Logger;

/**
 * Exposes a proxy to the tunnel agent
 * @author polar
 */
record ProxyPlatform(String software, Logger logger, AgentStorage storage) implements AgentPlatform {

    @Override
    public int tunnelTtl() {
        return 72;
    }

    @Override
    public boolean replacesInvalidTunnel() {
        return false;
    }
}
