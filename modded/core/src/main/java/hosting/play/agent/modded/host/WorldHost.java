package hosting.play.agent.modded.host;

import hosting.play.agent.modded.tunnel.TunnelStatus;
import hosting.play.agent.protect.ClaimLink;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Reads and manages the world being hosted, implemented for each Minecraft version, every method may be called from
 * any thread and must not block
 * @author santio
 */
public interface WorldHost {

    /**
     * @return the most recently captured snapshot of the world
     */
    WorldSnapshot snapshot();

    /**
     * Requests a new snapshot to be captured in the background
     */
    void refresh();

    /**
     * Opens the world to other players if needed and starts tunneling them to it through play.hosting, doing nothing
     * if a tunnel is already open or being opened
     */
    void share();

    /**
     * Closes the tunnel if one is open or being opened
     */
    void unshare();

    /**
     * @return the current status of the tunnel sharing the world
     */
    TunnelStatus tunnel();

    /**
     * Requests a link to the tunnel's page on the play.hosting dashboard
     * @return a future completing with the link
     */
    CompletableFuture<ClaimLink> console();

    /**
     * @param setting the setting to change
     * @param enabled whether the setting should be enabled
     */
    void setting(HostSetting setting, boolean enabled);

    /**
     * @param player the player to change
     * @param operator whether the player should be an operator
     */
    void operator(UUID player, boolean operator);

    /**
     * @param player the player to remove from the world
     */
    void kick(UUID player);

    /**
     * @param player the player to ban and remove from the world
     */
    void ban(UUID player);

    /**
     * @param player the player to remove from the ban list
     */
    void pardon(UUID player);

    /**
     * Looks up a player by name and adds them to the whitelist
     * @param name the name of the player
     * @return a future completing with whether the player was found and added
     */
    CompletableFuture<Boolean> whitelist(String name);

    /**
     * @param player the player to remove from the whitelist
     */
    void unwhitelist(UUID player);
}
