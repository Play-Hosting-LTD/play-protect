package hosting.play.agent.modded.panel.players;

import hosting.play.agent.modded.host.WorldSnapshot;
import hosting.play.agent.modded.ui.Translations;
import java.util.function.Function;

/**
 * What the players card is listing
 * @author polar
 */
enum PanelView {
    PLAYERS("playhosting.panel.players", WorldSnapshot::occupancy),
    WHITELIST("playhosting.panel.whitelist", snapshot -> String.valueOf(snapshot.whitelisted())),
    BANS("playhosting.panel.bans", snapshot -> String.valueOf(snapshot.banned())),
    ;

    private final String translationKey;
    private final Function<WorldSnapshot, String> count;

    PanelView(String translationKey, Function<WorldSnapshot, String> count) {
        this.translationKey = translationKey;
        this.count = count;
    }

    /**
     * @return the name of the view in the player's language
     */
    String title() {
        return Translations.get(this.translationKey);
    }

    /**
     * @param snapshot the world being listed
     * @return how many players the view lists
     */
    String count(WorldSnapshot snapshot) {
        return this.count.apply(snapshot);
    }

    /**
     * @return the view to show when a tab is clicked, going back to players if it was already shown
     */
    PanelView toggle(PanelView clicked) {
        return this == clicked ? PLAYERS : clicked;
    }
}
