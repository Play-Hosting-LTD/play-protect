package hosting.play.agent.modded.panel.players;

import gg.essential.elementa.components.UIBlock;
import gg.essential.elementa.components.UIContainer;
import gg.essential.elementa.constraints.PixelConstraint;
import gg.essential.elementa.constraints.XConstraint;
import hosting.play.agent.modded.host.HostedPlayer;
import hosting.play.agent.modded.host.WorldHost;
import hosting.play.agent.modded.host.WorldSnapshot;
import hosting.play.agent.modded.ui.Layout;
import hosting.play.agent.modded.ui.PlayerFaces;
import hosting.play.agent.modded.ui.Translations;
import hosting.play.agent.modded.ui.style.TextStyle;
import hosting.play.agent.modded.ui.style.Theme;
import hosting.play.agent.modded.ui.widget.KeyedRows;
import hosting.play.agent.modded.ui.widget.Text;
import java.util.UUID;

/**
 * The table of players currently in the world, with actions to manage them
 * @author polar
 */
final class PlayerTable extends PlayerView {
    private static final float ROW_HEIGHT = 28F;
    private static final float HEADINGS_HEIGHT = 14F;
    private static final float SCROLLBAR_ROOM = 7F;

    private final KeyedRows<UUID, HostedPlayer> rows;

    PlayerTable(WorldHost host, PlayerFaces faces) {
        this.rows = new KeyedRows<>(HostedPlayer::id, player -> new PlayerRow(host, faces, player.id()), ROW_HEIGHT);
        this.rows.setY(Layout.px(HEADINGS_HEIGHT + 3F));
        this.rows.setWidth(Layout.fraction(1F));
        this.rows.setHeight(Layout.fillLess(HEADINGS_HEIGHT + 3F));

        final UIBlock divider = new UIBlock(Theme.DIVIDER);
        divider.setY(Layout.px(HEADINGS_HEIGHT));
        divider.setWidth(Layout.fraction(1F));
        divider.setHeight(Layout.px(1F));

        this.addChildren(this.headings(), divider, this.rows);
    }

    @Override
    void update(WorldSnapshot snapshot, PlayerSearch search) {
        this.rows.show(search.filter(snapshot.players(), HostedPlayer::name), search.empty("playhosting.panel.players.empty"));
    }

    private UIContainer headings() {
        final UIContainer headings = new UIContainer();
        headings.setY(Layout.px(3F));
        headings.setWidth(Layout.fillLess(SCROLLBAR_ROOM));
        headings.setHeight(Layout.px(TextStyle.BODY.height()));

        this.heading(headings, "playhosting.panel.players.column.player", Layout.px(Columns.EDGE));
        this.heading(headings, "playhosting.panel.players.column.ping", Columns.ping());
        this.heading(headings, "playhosting.panel.players.column.role", Columns.role());
        this.heading(headings, "playhosting.panel.players.column.actions", new PixelConstraint(Columns.EDGE, true));

        return headings;
    }

    private void heading(UIContainer headings, String key, XConstraint x) {
        final Text heading = new Text(TextStyle.BODY, Translations.get(key), Theme.TEXT_MUTED);
        heading.setX(x);
        headings.addChild(heading);
    }
}
