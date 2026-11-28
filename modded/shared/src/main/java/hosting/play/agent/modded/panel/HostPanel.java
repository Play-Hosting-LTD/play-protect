package hosting.play.agent.modded.panel;

import hosting.play.agent.modded.host.WorldHost;
import hosting.play.agent.modded.host.WorldSnapshot;
import hosting.play.agent.modded.tunnel.TunnelController;
import hosting.play.agent.modded.ui.Canvas;
import hosting.play.agent.modded.ui.Icon;
import hosting.play.agent.modded.ui.Rect;
import hosting.play.agent.modded.ui.TextStyle;
import hosting.play.agent.modded.ui.Theme;
import hosting.play.agent.modded.ui.Tone;
import hosting.play.agent.modded.ui.Ui;
import java.util.Locale;

/**
 * The play.hosting panel for managing a shared world, drawn independently of any Minecraft version
 * @author santio
 */
public final class HostPanel {
    private final WorldHost host;
    private final StatusCard status;
    private final SettingsCard settings;
    private final PlayersCard players;

    public HostPanel(WorldHost host) {
        this.host = host;
        this.status = new StatusCard(host);
        this.settings = new SettingsCard(host);
        this.players = new PlayersCard(host);
    }

    /**
     * Keeps the panel's data fresh, called every client tick while the panel is open
     */
    public void tick() {
        this.host.refresh();
    }

    /**
     * Draws the panel centered on the canvas, between {@link Ui#begin} and {@link Ui#end}
     */
    public void render(Ui ui) {
        final Canvas canvas = ui.canvas();
        final WorldSnapshot snapshot = this.host.snapshot();
        final Rect screen = new Rect(0, 0, canvas.width(), canvas.height());
        final Rect content = screen.center(Math.min(762, screen.width() - 40), Math.min(472, screen.height() - 24));

        canvas.gradient(0, 0, screen.width(), screen.height(), Theme.BACKDROP_TOP, Theme.BACKDROP_BOTTOM);
        this.header(ui, content.top(36), snapshot);
        this.status.render(ui, content.cutTop(47).top(53), TunnelController.instance().status());

        final Rect body = content.cutTop(112);
        final int settingsWidth = Math.min(265, body.width() * 35 / 100);

        this.settings.render(ui, body.left(settingsWidth), snapshot);
        this.players.render(ui, body.cutLeft(settingsWidth + 13), snapshot);
    }

    private void header(Ui ui, Rect area, WorldSnapshot snapshot) {
        final String tps = String.format(Locale.ROOT, "%.1f", snapshot.tps());
        final String subtitle = ui.translate("playhosting.panel.subtitle", snapshot.version(), tps);

        final Rect close = new Rect(area.right() - 22, area.y() + 6, 22, 22);

        ui.text(ui.translate("playhosting.panel.title"), area.x(), area.y() + 4, Theme.TEXT, TextStyle.TITLE);
        ui.truncated(subtitle, area.x(), area.y() + 25, close.x() - area.x() - 12, Theme.TEXT_MUTED, TextStyle.SMALL);

        if (ui.button(close, Icon.CLOSE, Tone.NEUTRAL, null, true)) ui.platform().close();
    }
}
