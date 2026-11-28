package hosting.play.agent.modded.host;

import java.time.Instant;
import java.util.UUID;
import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * A player currently in the hosted world
 * @param id the player's unique id
 * @param name the player's name
 * @param role the player's role
 * @param latency the player's latency in milliseconds, ignored for the host
 * @param joinedAt when the player joined, if known
 * @author santio
 */
public record HostedPlayer(UUID id, String name, PlayerRole role, int latency, @Nullable Instant joinedAt) {

    /**
     * @return whether this player is the one hosting the world
     */
    public boolean host() {
        return this.role == PlayerRole.HOST;
    }
}
