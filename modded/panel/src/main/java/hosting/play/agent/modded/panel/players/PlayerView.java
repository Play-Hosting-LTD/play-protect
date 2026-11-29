package hosting.play.agent.modded.panel.players;

import gg.essential.elementa.components.UIContainer;
import hosting.play.agent.modded.host.WorldSnapshot;

/**
 * One of the lists the players card can show
 * @author polar
 */
abstract class PlayerView extends UIContainer {

    /**
     * @param snapshot the world being listed
     * @param search what the player is searching for
     */
    abstract void update(WorldSnapshot snapshot, PlayerSearch search);
}
