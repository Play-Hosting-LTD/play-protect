package hosting.play.agent.modded.panel.players;

import gg.essential.elementa.constraints.FillConstraint;
import gg.essential.elementa.constraints.SiblingConstraint;
import hosting.play.agent.modded.host.WorldHost;
import hosting.play.agent.modded.host.WorldSnapshot;
import hosting.play.agent.modded.ui.Layout;
import hosting.play.agent.modded.ui.PlayerFaces;

/**
 * The whitelist, with a form adding players to it above the list
 * @author polar
 */
final class WhitelistView extends PlayerView {
    private final ListedPlayers list;

    WhitelistView(WorldHost host, PlayerFaces faces) {
        final WhitelistForm form = new WhitelistForm(host);
        form.setY(Layout.px(2F));
        form.setWidth(Layout.fraction(1F));

        this.list = new ListedPlayers(
            faces,
            WorldSnapshot::whitelist,
            host::unwhitelist,
            "playhosting.panel.whitelist.remove",
            "playhosting.panel.whitelist.empty"
        );
        this.list.setY(new SiblingConstraint(6F));
        this.list.setWidth(Layout.fraction(1F));
        this.list.setHeight(new FillConstraint());

        this.addChildren(form, this.list);
    }

    @Override
    void update(WorldSnapshot snapshot, PlayerSearch search) {
        this.list.update(snapshot, search);
    }
}
