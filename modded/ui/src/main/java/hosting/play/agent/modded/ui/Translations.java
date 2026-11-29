package hosting.play.agent.modded.ui;

import gg.essential.universal.UI18n;
import lombok.experimental.UtilityClass;

/**
 * Looks up the player's translations through UniversalCraft
 * @author polar
 */
@UtilityClass
public class Translations {

    public String get(String key, Object... arguments) {
        return UI18n.INSTANCE.i18n(key, arguments);
    }
}
