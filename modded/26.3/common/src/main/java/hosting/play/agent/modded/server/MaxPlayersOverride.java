package hosting.play.agent.modded.server;

import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * Lets the play.hosting dashboard override the most players a server allows online
 * @author santio
 */
public interface MaxPlayersOverride {

    /**
     * @return the limit set on the dashboard, or null if using default behaviour
     */
    @Nullable Integer playhosting$maxPlayers();

    /**
     * @param limit the limit set on the dashboard, or null to restore default behaviour
     */
    void playhosting$maxPlayers(@Nullable Integer limit);
}
