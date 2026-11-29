package hosting.play.agent.modded.host;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import lombok.Getter;
import lombok.experimental.Accessors;
import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * Remembers when each player currently in the world joined it
 * @author santio
 */
@Accessors(fluent = true)
public final class JoinTracker {
    @Getter private static final JoinTracker instance = new JoinTracker();
    private JoinTracker() {}

    private final Map<UUID, Instant> joined = new ConcurrentHashMap<>();

    /**
     * @param player the player who joined
     */
    public void join(UUID player) {
        this.joined.put(player, Instant.now());
    }

    /**
     * @param player the player who left
     */
    public void leave(UUID player) {
        this.joined.remove(player);
    }

    /**
     * @param player the player to look up
     * @return when the player joined, or null if they are not in the world
     */
    public @Nullable Instant joinedAt(UUID player) {
        return this.joined.get(player);
    }
}
