package hosting.play.agent.modded.panel.players;

import hosting.play.agent.modded.host.ListedPlayer;
import hosting.play.agent.modded.host.WorldSnapshot;
import hosting.play.agent.modded.ui.Layout;
import hosting.play.agent.modded.ui.PlayerFaces;
import hosting.play.agent.modded.ui.Translations;
import hosting.play.agent.modded.ui.widget.KeyedRows;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * A list of players who may be offline, such as the ban list
 * @author polar
 */
final class ListedPlayers extends PlayerView {
    private static final float ROW_HEIGHT = 24F;

    private final KeyedRows<UUID, ListedPlayer> rows;
    private final Function<WorldSnapshot, List<ListedPlayer>> source;
    private final String emptyKey;

    ListedPlayers(
        PlayerFaces faces,
        Function<WorldSnapshot, List<ListedPlayer>> source,
        Consumer<UUID> remove,
        String tooltipKey,
        String emptyKey
    ) {
        this.source = source;
        this.emptyKey = emptyKey;

        final String tooltip = Translations.get(tooltipKey);
        this.rows = new KeyedRows<>(
            ListedPlayer::id,
            player -> new ListedRow(faces, player.id(), tooltip, remove),
            ROW_HEIGHT
        );

        this.rows.setWidth(Layout.fraction(1F));
        this.rows.setHeight(Layout.fraction(1F));
        this.addChild(this.rows);
    }

    @Override
    void update(WorldSnapshot snapshot, PlayerSearch search) {
        this.rows.show(search.filter(this.source.apply(snapshot), ListedPlayer::name), search.empty(this.emptyKey));
    }
}
