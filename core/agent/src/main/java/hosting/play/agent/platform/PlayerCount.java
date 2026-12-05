package hosting.play.agent.platform;

import java.util.Collection;
import java.util.UUID;

/**
 * Reports the player count in the tunnel for the user
 * @param java the Java edition players online
 * @param bedrock the Bedrock edition players online
 * @author santio
 */
public record PlayerCount(int java, int bedrock) {
    public static final PlayerCount EMPTY = new PlayerCount(0, 0);

    public static PlayerCount of(Collection<UUID> players) {
        final int bedrock = (int) players.stream()
            .filter(player -> player.getMostSignificantBits() == 0)
            .count();

        return new PlayerCount(players.size() - bedrock, bedrock);
    }
}
