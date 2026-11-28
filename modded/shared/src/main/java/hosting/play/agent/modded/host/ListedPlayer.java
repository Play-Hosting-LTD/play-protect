package hosting.play.agent.modded.host;

import java.util.UUID;

/**
 * A player on one of the world's player lists, such as the whitelist or ban list, who may not be online
 * @param id the player's unique id
 * @param name the player's name
 * @author santio
 */
public record ListedPlayer(UUID id, String name) {}
