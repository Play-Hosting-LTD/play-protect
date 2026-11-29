package hosting.play.agent.modded.panel;

import hosting.play.agent.modded.ui.style.Icon;
import lombok.experimental.UtilityClass;

/**
 * The icons the panel uses
 * @author polar
 */
@UtilityClass
public class Icons {
    private static final String DIRECTORY = "/assets/playhosting/textures/gui/icons/";
    private static final int SIZE = 7;

    public final Icon CLOSE = icon("close");
    public final Icon COPY = icon("copy");
    public final Icon SHIELD = icon("shield");
    public final Icon KICK = icon("kick");
    public final Icon BAN = icon("ban");

    private Icon icon(String name) {
        return new Icon(DIRECTORY + name + ".png", SIZE);
    }
}
