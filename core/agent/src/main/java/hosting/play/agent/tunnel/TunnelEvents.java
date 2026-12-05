package hosting.play.agent.tunnel;

import hosting.play.agent.protect.TunnelInfo;
import java.time.Duration;
import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * What an agent's connections report back to it, called on the agent's event loop
 * @author polar
 */
public interface TunnelEvents {

    /**
     * Called once central accepted a connection
     * @param hostname the hostname players join with
     */
    void connected(String hostname);

    /**
     * Called once an accepted connection to central was lost, before reconnecting
     */
    void disconnected();

    /**
     * Called whenever protect sends the current state of the tunnel
     * @param tunnel the tunnel as protect knows it
     */
    void tunnel(TunnelInfo tunnel);

    /**
     * Called whenever central answers a ping
     */
    void measured(Duration latency);

    /**
     * Logs a failure the agent recovers from by retrying
     */
    void retrying(String reason);

    /**
     * Stops the agent after an error retrying cannot fix
     */
    void failed(Failure failure);

    /**
     * Stops the agent if protect rejected its token or tunnel
     * @return whether the agent was stopped
     */
    default boolean failedByProtect(Throwable error) {
        final @Nullable Failure failure = Failure.fromProtect(error);
        if (failure == null) return false;

        this.failed(failure);
        return true;
    }
}
