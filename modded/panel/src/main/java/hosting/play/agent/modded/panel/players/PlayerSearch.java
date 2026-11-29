package hosting.play.agent.modded.panel.players;

import hosting.play.agent.modded.ui.Translations;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;

/**
 * The text typed into the players search field
 * @author polar
 */
record PlayerSearch(String query) {

    /**
     * @return the players whose name contains the query
     */
    <T> List<T> filter(List<T> players, Function<T, String> name) {
        final String needle = this.needle();
        if (needle.isEmpty()) return players;

        return players.stream()
            .filter(player -> name.apply(player).toLowerCase(Locale.ROOT).contains(needle))
            .toList();
    }

    /**
     * @return the text to show when no players are listed
     */
    String empty(String emptyKey) {
        final String typed = this.query.strip();
        return typed.isEmpty() ? Translations.get(emptyKey) : Translations.get("playhosting.panel.players.no_match", typed);
    }

    private String needle() {
        return this.query.strip().toLowerCase(Locale.ROOT);
    }
}
