package hosting.play.agent.platform;

import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * The player limit set on the play.hosting dashboard, kept in memory and enforced by platforms through their login
 * and server list events
 * @author santio
 */
public final class PlayerLimit {
    private volatile @Nullable Integer limit;

    public @Nullable Integer get() {
        return this.limit;
    }

    public void set(@Nullable Integer limit) {
        this.limit = limit;
    }

    public boolean full(int online) {
        final @Nullable Integer current = this.limit;
        return current != null && online >= current;
    }
}
