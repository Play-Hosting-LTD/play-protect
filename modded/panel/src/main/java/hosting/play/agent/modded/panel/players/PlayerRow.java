package hosting.play.agent.modded.panel.players;

import gg.essential.elementa.UIComponent;
import hosting.play.agent.modded.host.HostedPlayer;
import hosting.play.agent.modded.host.PlayerRole;
import hosting.play.agent.modded.host.WorldHost;
import hosting.play.agent.modded.panel.TimeFormat;
import hosting.play.agent.modded.panel.Icons;
import hosting.play.agent.modded.ui.Layout;
import hosting.play.agent.modded.ui.PlayerFaces;
import hosting.play.agent.modded.ui.Translations;
import hosting.play.agent.modded.ui.style.ButtonStyle;
import hosting.play.agent.modded.ui.style.Icon;
import hosting.play.agent.modded.ui.style.TextStyle;
import hosting.play.agent.modded.ui.style.Theme;
import hosting.play.agent.modded.ui.style.Tone;
import hosting.play.agent.modded.ui.widget.Badge;
import hosting.play.agent.modded.ui.widget.ConfirmButton;
import hosting.play.agent.modded.ui.widget.IconButton;
import hosting.play.agent.modded.ui.widget.KeyedRows;
import hosting.play.agent.modded.ui.widget.Label;
import hosting.play.agent.modded.ui.widget.RowBackground;
import hosting.play.agent.modded.ui.widget.Text;
import java.awt.Color;
import java.util.UUID;

/**
 * A player in the world with their ping, role, and buttons to op, kick or ban them
 * @author polar
 */
final class PlayerRow extends KeyedRows.Row<HostedPlayer> {
    private final RowBackground background = new RowBackground(this, 1F);
    private final Label name = new Label(TextStyle.BODY, Theme.TEXT_HIGHLIGHT);
    private final Label detail = new Label(TextStyle.BODY, Theme.TEXT_MUTED);
    private final Text ping = new Text(TextStyle.BODY, "", Theme.TEXT_MUTED);
    private final Badge role = new Badge(false);
    private final IconButton operator = new IconButton(Icons.SHIELD, Columns.ACTION_SIZE, ButtonStyle.NEUTRAL, null);
    private final ConfirmButton kick = this.confirm(Icons.KICK, "kick");
    private final ConfirmButton ban = this.confirm(Icons.BAN, "ban");

    private final WorldHost host;
    private final UUID id;
    private boolean operatorRole;

    PlayerRow(WorldHost host, PlayerFaces faces, UUID id) {
        this.host = host;
        this.id = id;

        final UIComponent face = faces.face(id);
        face.setX(Layout.px(Columns.EDGE));
        face.setY(Layout.centerY());
        face.setWidth(Layout.px(Columns.FACE_SIZE));
        face.setHeight(Layout.px(Columns.FACE_SIZE));

        this.name.setX(Layout.px(Columns.NAME_X));
        this.name.setY(Layout.px(4F));
        this.name.setWidth(Columns.nameWidth());

        this.detail.setX(Layout.px(Columns.NAME_X));
        this.detail.setY(Layout.px(15F));
        this.detail.setWidth(Columns.nameWidth());

        this.ping.setX(Columns.ping());
        this.ping.setY(Layout.centerText());
        this.role.setX(Columns.role());
        this.role.setY(Layout.centerY());

        this.operator.onClick(() -> this.host.operator(this.id, !this.operatorRole));
        this.kick.onConfirm(() -> this.host.kick(this.id));
        this.ban.onConfirm(() -> this.host.ban(this.id));

        int index = 0;
        for (final IconButton action : new IconButton[] {this.operator, this.kick, this.ban}) {
            action.setX(Columns.action(index++));
            action.setY(Layout.centerY());
        }

        this.addChildren(this.background, face, this.name, this.detail, this.ping, this.role, this.operator, this.kick, this.ban);
    }

    @Override
    public void update(HostedPlayer player) {
        this.operatorRole = player.operator();
        final boolean guest = !player.host();

        this.background.highlight(player.host());
        this.name.show(player.name());
        this.detail.show(this.detail(player));
        this.showPing(player);
        this.role.show(Translations.get(player.roleKey()), this.tone(player.role()));
        this.operator.show(player.operator() ? ButtonStyle.WARNING : ButtonStyle.NEUTRAL, Translations.get(this.operatorKey(player)), guest);
        this.kick.enable(guest);
        this.ban.enable(guest);
    }

    private String detail(HostedPlayer player) {
        if (player.host()) return Translations.get("playhosting.panel.players.you");

        return player.online()
            .map(online -> online.toMinutes() < 1
                ? Translations.get("playhosting.panel.players.joined_now")
                : Translations.get("playhosting.panel.players.joined", TimeFormat.compact(online)))
            .orElse("");
    }

    private void showPing(HostedPlayer player) {
        if (player.host()) {
            this.ping.show(Translations.get("playhosting.panel.players.local"));
            this.ping.paint(Theme.TEXT_MUTED);
            return;
        }

        this.ping.show(player.latency() + " ms");
        this.ping.paint(this.pingColor(player.latency()));
    }

    private Color pingColor(int latency) {
        if (latency < 100) return Theme.ONLINE;
        if (latency < 200) return Theme.GOLD;

        return Theme.RED;
    }

    private String operatorKey(HostedPlayer player) {
        if (player.host()) return "playhosting.panel.players.action.host";

        return player.operator() ? "playhosting.panel.players.action.deop" : "playhosting.panel.players.action.op";
    }

    private Tone tone(PlayerRole role) {
        return switch (role) {
            case HOST -> Tone.ACCENT;
            case OPERATOR -> Tone.WARNING;
            case PLAYER -> Tone.MUTED;
        };
    }

    private ConfirmButton confirm(Icon icon, String action) {
        final String key = "playhosting.panel.players.action." + action;
        return new ConfirmButton(icon, Columns.ACTION_SIZE, Translations.get(key), Translations.get(key + ".confirm"));
    }
}
