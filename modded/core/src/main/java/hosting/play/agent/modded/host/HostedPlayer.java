package hosting.play.agent.modded.host;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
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

    /**
     * @return whether this player can use operator commands, which the host always can
     */
    public boolean operator() {
        return this.role != PlayerRole.PLAYER;
    }

    /**
     * @return the translation key describing the player's role
     */
    public String roleKey() {
        return this.role.translationKey();
    }

    /**
     * @return how long the player has been in the world, if known
     */
    public Optional<Duration> online() {
        return Optional.ofNullable(this.joinedAt).map(start -> Duration.between(start, Instant.now()));
    }
}
