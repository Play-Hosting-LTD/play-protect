package hosting.play.agent.modded.host;

import java.util.List;
import java.util.Set;

/**
 * A point in time view of the hosted world, captured on the server thread so it can be read from any thread
 * @param version the Minecraft version the world runs on
 * @param tps the ticks per second the world is currently running at
 * @param maxPlayers the most players that can be in the world at once
 * @param enabled the settings that are currently enabled
 * @param players the players currently in the world, the host first
 * @param whitelist the players on the whitelist
 * @param bans the players who are banned
 * @author santio
 */
public record WorldSnapshot(
    String version,
    double tps,
    int maxPlayers,
    Set<HostSetting> enabled,
    Set<HostSetting> locked,
    List<HostedPlayer> players,
    List<ListedPlayer> whitelist,
    List<ListedPlayer> bans
) {
    public static final WorldSnapshot EMPTY = new WorldSnapshot("", 0, 0, Set.of(), Set.of(), List.of(), List.of(), List.of());

    /**
     * @param setting the setting to check
     * @return whether the setting is enabled
     */
    public boolean enabled(HostSetting setting) {
        return this.enabled.contains(setting);
    }

    public boolean locked(HostSetting setting) {
        return this.locked.contains(setting);
    }

    /**
     * @return how many players are in the world out of how many fit, such as {@code 3 / 8}
     */
    public String occupancy() {
        return this.players.size() + " / " + this.maxPlayers;
    }

    /**
     * @return how many players are on the whitelist
     */
    public int whitelisted() {
        return this.whitelist.size();
    }

    /**
     * @return how many players are banned
     */
    public int banned() {
        return this.bans.size();
    }
}
