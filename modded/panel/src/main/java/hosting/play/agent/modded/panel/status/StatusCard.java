package hosting.play.agent.modded.panel.status;

import gg.essential.universal.UDesktop;
import hosting.play.agent.modded.host.WorldHost;
import hosting.play.agent.modded.panel.TimeFormat;
import hosting.play.agent.protect.ClaimLink;
import hosting.play.agent.modded.tunnel.TunnelPhase;
import hosting.play.agent.modded.tunnel.TunnelStatus;
import hosting.play.agent.modded.ui.Browser;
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
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;
import org.checkerframework.checker.nullness.qual.Nullable;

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
    private static final float BUTTON_GAP = 6F;
    private static final Duration CONSOLE_FEEDBACK = Duration.ofSeconds(3);

    private static final String[] ACTION_KEYS = {
        "playhosting.panel.tunnel.start",
        "playhosting.panel.tunnel.stop",
        "playhosting.panel.tunnel.retry",
    };

    private final Badge phase = new Badge(true);
    private final AddressView address = new AddressView();
    private final Stat uptime = new Stat("playhosting.panel.tunnel.uptime");
    private final Button action;
    private final Button console;
    private final Presence uptimeShown;
    private final Presence consoleShown;

    private volatile ConsoleState consoleState = ConsoleState.IDLE;
    private volatile @Nullable ClaimLink consoleLink;
    private @Nullable ConsoleState consoleShownState;
    private long consoleResetAt;

    private final WorldHost host;
    private boolean active;

    public StatusCard(WorldHost host) {
        this.host = host;

        final float buttonWidth = widest(ACTION_KEYS) + BUTTON_PADDING;
        final float buttonX = PADDING + buttonWidth;
        final float consoleWidth = widest(Stream.of(ConsoleState.values()).map(ConsoleState::key).toArray(String[]::new)) + BUTTON_PADDING;
        final float consoleX = buttonX + BUTTON_GAP + consoleWidth;
        final float uptimeX = consoleX + GAP + STAT_WIDTH;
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

        this.action = new Button("", ButtonStyle.SUCCESS, buttonWidth);
        this.action.setX(Layout.fromEnd(buttonX));
        this.action.setY(Layout.centerY());
        this.action.onClick(this::toggle);

        this.console = new Button(Translations.get(ConsoleState.IDLE.key()), ConsoleState.IDLE.style(), consoleWidth);
        this.console.setX(Layout.fromEnd(consoleX));
        this.console.setY(Layout.centerY());
        this.console.onClick(this::openConsole);

        this.addChildren(heading, this.phase, this.address, this.uptime, this.action, this.console);
        this.uptimeShown = new Presence(this.uptime);
        this.consoleShown = new Presence(this.console);
    }

    public void update(TunnelStatus status) {
        this.active = status.active();
        this.phase.show(Translations.get(status.phaseKey()), this.tone(status.phase()));
        this.action.show(Translations.get(this.actionKey(status.phase())), this.active ? ButtonStyle.DANGER : ButtonStyle.SUCCESS);
        this.consoleShown.show(status.hostname() != null);
        this.address.update(status);
        this.stats(status);
    }

    /**
     * Opens a console link once it arrives and keeps the console button's label current, called every client tick
     */
    public void tick() {
        final @Nullable ClaimLink link = this.consoleLink;
        if (link != null) {
            this.consoleLink = null;
            this.open(link);
        }

        if (this.consoleResetAt != 0 && System.currentTimeMillis() >= this.consoleResetAt) {
            this.consoleResetAt = 0;
            this.consoleState = ConsoleState.IDLE;
        }

        this.showConsole();
    }

    /**
     * @return the width of the longest label a button can show, so it never has to change size
     */
    private static float widest(String[] keys) {
        return (float) Stream.of(keys)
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

        uptime.map(TimeFormat::compact).ifPresent(this.uptime::show);
    }

    private void toggle() {
        if (this.active) this.host.unshare();
        else this.host.share();
    }

    /**
     * Opens the tunnel's dashboard page in the browser
     */
    private void openConsole() {
        if (this.consoleState == ConsoleState.OPENING) return;

        this.consoleState = ConsoleState.OPENING;
        this.consoleResetAt = 0;
        this.showConsole();

        this.host.console().whenComplete((link, error) -> {
            if (error == null) this.consoleLink = link;
            else this.consoleState = ConsoleState.FAILED;
        });
    }

    /**
     * Opens the link in the browser, copying it instead when no browser could be opened just in case
     */
    private void open(ClaimLink link) {
        final boolean opened = Browser.open(link.url());
        if (!opened) UDesktop.setClipboardString(link.url().toASCIIString());

        this.consoleState = opened ? ConsoleState.OPENED : ConsoleState.COPIED;
        this.consoleResetAt = System.currentTimeMillis() + CONSOLE_FEEDBACK.toMillis();
    }

    private void showConsole() {
        final ConsoleState state = this.consoleState;
        if (state == this.consoleShownState) return;

        this.consoleShownState = state;
        this.console.show(Translations.get(state.key()), state.style());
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

    /**
     * State for the console button
     */
    @Getter
    @Accessors(fluent = true)
    @RequiredArgsConstructor
    private enum ConsoleState {
        IDLE("playhosting.panel.tunnel.console", ButtonStyle.NEUTRAL),
        OPENING("playhosting.panel.tunnel.console.opening", ButtonStyle.NEUTRAL),
        OPENED("playhosting.panel.tunnel.console.opened", ButtonStyle.SUCCESS),
        COPIED("playhosting.panel.tunnel.console.copied", ButtonStyle.NEUTRAL),
        FAILED("playhosting.panel.tunnel.console.failed", ButtonStyle.NEUTRAL);

        private final String key;
        private final ButtonStyle style;
    }
}
