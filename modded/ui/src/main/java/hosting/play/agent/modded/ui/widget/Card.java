package hosting.play.agent.modded.ui.widget;

import hosting.play.agent.modded.ui.style.Theme;

/**
 * A panel section, a dark outlined surface content is laid out on
 * @author polar
 */
public class Card extends Surface {

    public Card() {
        this.paint(Theme.COMPONENT_BACKGROUND, Theme.OUTLINE);
    }
}
