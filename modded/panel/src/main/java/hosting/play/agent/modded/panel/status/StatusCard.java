package hosting.play.agent.modded.panel.status;

import hosting.play.agent.modded.host.WorldHost;
import hosting.play.agent.modded.panel.TimeFormat;
import hosting.play.agent.modded.tunnel.TunnelPhase;
import hosting.play.agent.modded.tunnel.TunnelStatus;
import hosting.play.agent.modded.ui.Layout;
import hosting.play.agent.modded.ui.Presence;
import hosting.play.agent.modded.ui.Translations;
import hosting.play.agent.modded.ui.style.ButtonStyle;
import hosting.play.agent.modded.ui.style.TextStyle;
import hosting.play.agent.modded.ui.style.Theme;
import hosting.play.agent.modded.ui.style.Tone;
import hosting.play.agent.modded.ui.widget.Badge;
import hosting.play.agent.modded.ui.widget.Button;
import hosting.play.agent.modded.ui.widget.Card;
import hosting.play.agent.modded.ui.widget.Text;
import java.time.Duration;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * The card showing the tunnel's state, address and start/stop button
 * @author polar
 */
public final class StatusCard extends Card {
    private static final float PADDING = 10F;
    private static final float GAP = 14F;
    private static final float HEADING_Y = 9F;
    private static final float BADGE_Y = 20F;
    private static final float STATUS_WIDTH = 92F;
    private static final float STAT_WIDTH = 56F;
    private static final float BUTTON_PADDING = 20F;
    private static final String[] ACTION_KEYS = {
        "playhosting.panel.tunnel.start",
        "playhosting.panel.tunnel.stop",
        "playhosting.panel.tunnel.retry",
    };

    private final Badge phase = new Badge(true);
    private final AddressView address = new AddressView();
    private final Stat uptime = new Stat("playhosting.panel.tunnel.uptime");
    private final Stat latency = new Stat("playhosting.panel.tunnel.latency");
    private final Button action;
    private final Presence uptimeShown;
    private final Presence latencyShown;

    private final WorldHost host;
    private boolean active;

    public StatusCard(WorldHost host) {
        this.host = host;

        final float buttonWidth = widestAction() + BUTTON_PADDING;
        final float buttonX = PADDING + buttonWidth;
        final float latencyX = buttonX + GAP + STAT_WIDTH;
        final float uptimeX = latencyX + GAP + STAT_WIDTH;
        final float addressX = PADDING + STATUS_WIDTH + GAP;

        final Text heading = new Text(TextStyle.BODY, Translations.get("playhosting.panel.tunnel.status"), Theme.TEXT_MUTED);
        heading.setX(Layout.px(PADDING));
        heading.setY(Layout.px(HEADING_Y));

        this.phase.setX(Layout.px(PADDING));
        this.phase.setY(Layout.px(BADGE_Y));

        this.address.setX(Layout.px(addressX));
        this.address.setWidth(Layout.fillLess(addressX + uptimeX + GAP));
        this.address.setHeight(Layout.fraction(1F));

        this.place(this.uptime, uptimeX);
        this.place(this.latency, latencyX);

        this.action = new Button("", ButtonStyle.SUCCESS, buttonWidth);
        this.action.setX(Layout.fromEnd(buttonX));
        this.action.setY(Layout.centerY());
        this.action.onClick(this::toggle);

        this.addChildren(heading, this.phase, this.address, this.uptime, this.latency, this.action);
        this.uptimeShown = new Presence(this.uptime);
        this.latencyShown = new Presence(this.latency);
    }

    public void update(TunnelStatus status) {
        this.active = status.active();
        this.phase.show(Translations.get(status.phaseKey()), this.tone(status.phase()));
        this.action.show(Translations.get(this.actionKey(status.phase())), this.active ? ButtonStyle.DANGER : ButtonStyle.SUCCESS);
        this.address.update(status);
        this.stats(status);
    }

    /**
     * @return the width of the longest label the button can show, so it never has to change size
     */
    private static float widestAction() {
        return (float) Stream.of(ACTION_KEYS)
            .map(Translations::get)
            .mapToDouble(TextStyle.BODY::width)
            .max()
            .orElse(0);
    }

    private void place(Stat stat, float fromEnd) {
        stat.setX(Layout.fromEnd(fromEnd));
        stat.setWidth(Layout.px(STAT_WIDTH));
        stat.setHeight(Layout.fraction(1F));
    }

    private void stats(TunnelStatus status) {
        final Optional<Duration> uptime = status.uptime();
        this.uptimeShown.show(uptime.isPresent());
        this.latencyShown.show(uptime.isPresent());

        uptime.map(TimeFormat::compact).ifPresent(this.uptime::show);
        this.latency.show(status.roundTrip().map(latency -> latency.toMillis() + " ms").orElse("-"));
    }

    private void toggle() {
        if (this.active) this.host.unshare();
        else this.host.share();
    }

    private String actionKey(TunnelPhase phase) {
        return switch (phase) {
            case OFFLINE -> ACTION_KEYS[0];
            case FAILED -> ACTION_KEYS[2];
            default -> ACTION_KEYS[1];
        };
    }

    private Tone tone(TunnelPhase phase) {
        return switch (phase) {
            case CONNECTED -> Tone.SUCCESS;
            case CONNECTING -> Tone.ACCENT;
            case RECONNECTING -> Tone.WARNING;
            case FAILED -> Tone.DANGER;
            case OFFLINE -> Tone.MUTED;
        };
    }
}
