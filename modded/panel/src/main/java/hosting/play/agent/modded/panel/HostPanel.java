package hosting.play.agent.modded.panel;

import gg.essential.elementa.components.UIBlock;
import gg.essential.elementa.components.UIContainer;
import gg.essential.elementa.constraints.FillConstraint;
import gg.essential.elementa.constraints.SiblingConstraint;
import hosting.play.agent.modded.host.WorldHost;
import hosting.play.agent.modded.host.WorldSnapshot;
import hosting.play.agent.modded.panel.players.PlayersCard;
import hosting.play.agent.modded.panel.settings.SettingsCard;
import hosting.play.agent.modded.panel.status.StatusCard;
import hosting.play.agent.modded.tunnel.TunnelStatus;
import hosting.play.agent.modded.ui.Layout;
import hosting.play.agent.modded.ui.PlayerFaces;
import hosting.play.agent.modded.ui.style.Theme;
import hosting.play.agent.modded.ui.widget.Surface;
import java.util.concurrent.TimeUnit;
import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * The panel for managing a shared world
 * @author polar
 */
public final class HostPanel extends UIContainer {
    public static final float WIDTH = 660F;
    public static final float HEIGHT = 390F;

    private static final float HEADER_HEIGHT = 24F;
    private static final float PADDING = 8F;
    private static final float STATUS_Y = HEADER_HEIGHT + PADDING;
    private static final float STATUS_HEIGHT = 40F;
    private static final float BODY_Y = STATUS_Y + STATUS_HEIGHT + PADDING;

    private final WorldHost host;
    private final PanelHeader header;
    private final StatusCard status;
    private final SettingsCard settings;
    private final PlayersCard players;

    private @Nullable WorldSnapshot lastSnapshot;
    private @Nullable TunnelStatus lastStatus;
    private long lastSecond = -1;

    public HostPanel(WorldHost host, PlayerFaces faces, Runnable close) {
        this.host = host;
        this.header = new PanelHeader(close);
        this.status = new StatusCard(host);
        this.settings = new SettingsCard(host);
        this.players = new PlayersCard(host, faces);

        this.setWidth(Layout.fraction(1F));
        this.setHeight(Layout.fraction(1F));

        final UIBlock backdrop = new UIBlock(Theme.BACKDROP);
        backdrop.setWidth(Layout.fraction(1F));
        backdrop.setHeight(Layout.fraction(1F));

        final Surface window = new Surface();
        window.paint(Theme.GUI_BACKGROUND, Theme.OUTLINE);
        window.setX(Layout.centerX());
        window.setY(Layout.centerY());

        window.setWidth(Layout.atMost(WIDTH, 24F));
        window.setHeight(Layout.atMostTall(HEIGHT, 16F));

        this.header.setWidth(Layout.fraction(1F));
        this.header.setHeight(Layout.px(HEADER_HEIGHT));

        final UIBlock divider = new UIBlock(Theme.DIVIDER);
        divider.setY(Layout.px(HEADER_HEIGHT));
        divider.setWidth(Layout.fraction(1F));
        divider.setHeight(Layout.px(1F));

        this.status.setX(Layout.px(PADDING));
        this.status.setY(Layout.px(STATUS_Y));
        this.status.setWidth(Layout.fillLess(PADDING * 2));
        this.status.setHeight(Layout.px(STATUS_HEIGHT));

        final UIContainer body = new UIContainer();
        body.setX(Layout.px(PADDING));
        body.setY(Layout.px(BODY_Y));
        body.setWidth(Layout.fillLess(PADDING * 2));
        body.setHeight(Layout.fillLess(BODY_Y + PADDING));

        this.settings.setWidth(Layout.fractionAtMost(205F, 0.32F));
        this.settings.setHeight(Layout.fraction(1F));

        this.players.setX(new SiblingConstraint(PADDING));
        this.players.setWidth(new FillConstraint());
        this.players.setHeight(Layout.fraction(1F));

        body.addChildren(this.settings, this.players);
        window.addChildren(this.header, divider, this.status, body);
        this.addChildren(backdrop, window);
    }

    /**
     * Updates the panel, called every client tick, only touching components when something changed
     */
    public void tick() {
        this.host.refresh();

        final WorldSnapshot snapshot = this.host.snapshot();
        final TunnelStatus tunnel = this.host.tunnel();
        final long second = TimeUnit.MILLISECONDS.toSeconds(System.currentTimeMillis());
        final boolean clockTicked = second != this.lastSecond;

        if (clockTicked || !snapshot.equals(this.lastSnapshot)) {
            this.header.update(snapshot);
            this.settings.update(snapshot);
            this.players.update(snapshot);
        }

        if (clockTicked || !tunnel.equals(this.lastStatus)) this.status.update(tunnel);
        this.status.tick();

        this.lastSnapshot = snapshot;
        this.lastStatus = tunnel;
        this.lastSecond = second;
    }
}
