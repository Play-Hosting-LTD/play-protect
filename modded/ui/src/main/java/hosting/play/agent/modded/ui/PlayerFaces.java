package hosting.play.agent.modded.ui;

import gg.essential.elementa.UIComponent;
import java.util.UUID;

/**
 * Draws player faces, implemented per Minecraft version
 * @author polar
 */
public interface PlayerFaces {

    /**
     * @return a component drawing the player's face
     */
    UIComponent face(UUID player);
}
