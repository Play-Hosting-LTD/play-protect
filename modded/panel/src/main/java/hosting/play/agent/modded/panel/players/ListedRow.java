package hosting.play.agent.modded.panel.players;

import gg.essential.elementa.UIComponent;
import hosting.play.agent.modded.host.ListedPlayer;
import hosting.play.agent.modded.panel.Icons;
import hosting.play.agent.modded.ui.Layout;
import hosting.play.agent.modded.ui.PlayerFaces;
import hosting.play.agent.modded.ui.style.ButtonStyle;
import hosting.play.agent.modded.ui.style.TextStyle;
import hosting.play.agent.modded.ui.style.Theme;
import hosting.play.agent.modded.ui.widget.IconButton;
import hosting.play.agent.modded.ui.widget.KeyedRows;
import hosting.play.agent.modded.ui.widget.Label;
import hosting.play.agent.modded.ui.widget.RowBackground;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * A row of the whitelist or ban list
 * @author polar
 */
final class ListedRow extends KeyedRows.Row<ListedPlayer> {
    private final Label name = new Label(TextStyle.BODY, Theme.TEXT_HIGHLIGHT);

    ListedRow(PlayerFaces faces, UUID id, String tooltip, Consumer<UUID> remove) {
        final RowBackground background = new RowBackground(this, 1F);

        final UIComponent face = faces.face(id);
        face.setX(Layout.px(Columns.EDGE));
        face.setY(Layout.centerY());
        face.setWidth(Layout.px(Columns.FACE_SIZE));
        face.setHeight(Layout.px(Columns.FACE_SIZE));

        final IconButton button = new IconButton(Icons.CLOSE, Columns.ACTION_SIZE, ButtonStyle.NEUTRAL, tooltip);
        button.setX(Columns.listedAction());
        button.setY(Layout.centerY());
        button.onClick(() -> remove.accept(id));

        this.name.setX(Layout.px(Columns.NAME_X));
        this.name.setY(Layout.centerText());
        this.name.setWidth(Columns.listedNameWidth());

        this.addChildren(background, face, this.name, button);
    }

    @Override
    public void update(ListedPlayer player) {
        this.name.show(player.name());
    }
}
