package hosting.play.agent.modded.panel;

import hosting.play.agent.modded.host.WorldHost;
import hosting.play.agent.modded.tunnel.TunnelController;
import hosting.play.agent.modded.tunnel.TunnelPhase;
import hosting.play.agent.modded.tunnel.TunnelStatus;
import hosting.play.agent.modded.ui.Icon;
import hosting.play.agent.modded.ui.Rect;
import hosting.play.agent.modded.ui.Shapes;
import hosting.play.agent.modded.ui.TextStyle;
import hosting.play.agent.modded.ui.Theme;
import hosting.play.agent.modded.ui.Tone;
import hosting.play.agent.modded.ui.Ui;
import java.time.Duration;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * The card showing the state of the tunnel, the address players join with, and controls to start or stop it
 * @author santio
 */
@RequiredArgsConstructor
final class StatusCard {
    private long copiedUntil;

    private final WorldHost host;

    void render(Ui ui, Rect area, TunnelStatus status) {
        Shapes.rounded(ui.canvas(), area, 6, Theme.CARD, Theme.CARD_BORDER);

        final String phase = ui.translate(status.phase().translationKey());
        final int badgeWidth = ui.badge(area.x() + 14, area.centerY(), 18, phase, TextStyle.LABEL, this.tone(status.phase()), true);
        final int buttonX = this.button(ui, area, status);
        final int addressX = area.x() + 14 + badgeWidth + 18;
        final int statsX = this.stats(ui, area, addressX + 160, buttonX - 22, status);

        this.address(ui, area, addressX, statsX - 22 - addressX, status);
    }

    private Tone tone(TunnelPhase phase) {
        return switch (phase) {
            case CONNECTED -> Tone.SUCCESS;
            case CONNECTING -> Tone.INFO;
            case RECONNECTING -> Tone.WARNING;
            case FAILED -> Tone.DANGER;
            case OFFLINE -> Tone.NEUTRAL;
        };
    }

    /**
     * Draws the button controlling the tunnel at the right edge
     * @return the left edge of the button
     */
    private int button(Ui ui, Rect area, TunnelStatus status) {
        final String key = switch (status.phase()) {
            case OFFLINE -> "playhosting.panel.tunnel.start";
            case FAILED -> "playhosting.panel.tunnel.retry";
            default -> "playhosting.panel.tunnel.stop";
        };

        final String label = ui.translate(key);
        final int width = ui.textWidth(label, TextStyle.LABEL) + 18;
        final Rect button = new Rect(area.right() - 16 - width, area.centerY() - 10, width, 21);

        if (ui.button(button, label, status.active() ? Tone.DANGER : Tone.SUCCESS)) {
            if (status.active()) TunnelController.instance().stop();
            else this.host.share();
        }

        return button.x();
    }

    /**
     * Draws the uptime and latency right to left once the tunnel has connected, skipping any that would cross the
     * minimum edge
     * @return the left edge of the leftmost stat drawn
     */
    private int stats(Ui ui, Rect area, int minX, int maxX, TunnelStatus status) {
        final @Nullable Instant connectedAt = status.connectedAt();
        if (connectedAt == null) return maxX;

        final String uptime = TimeFormat.compact(Duration.between(connectedAt, Instant.now()));
        final int uptimeX = this.stat(ui, area, maxX, minX, "playhosting.panel.tunnel.uptime", uptime);
        if (uptimeX == maxX) return maxX;

        final @Nullable Duration latency = status.latency();
        final String value = latency == null ? "-" : latency.toMillis() + " ms";

        return this.stat(ui, area, uptimeX - 22, minX, "playhosting.panel.tunnel.latency", value);
    }

    /**
     * @return the left edge of the stat, or the right edge it was given if it did not fit
     */
    private int stat(Ui ui, Rect area, int rightX, int minX, String labelKey, String value) {
        final String label = ui.translate(labelKey);
        final int width = Math.max(ui.textWidth(label, TextStyle.LABEL), ui.textWidth(value, TextStyle.BOLD));
        final int x = rightX - width;
        if (x < minX) return rightX;

        ui.text(label, x, area.y() + 15, Theme.TEXT_MUTED, TextStyle.LABEL);
        ui.text(value, x, area.y() + 29, Theme.TEXT, TextStyle.BOLD);

        return x;
    }

    private void address(Ui ui, Rect area, int x, int width, TunnelStatus status) {
        final String labelKey = status.phase() == TunnelPhase.FAILED
            ? "playhosting.panel.tunnel.error"
            : "playhosting.panel.tunnel.address";

        ui.text(ui.translate(labelKey), x, area.y() + 12, Theme.TEXT_MUTED, TextStyle.LABEL);

        final @Nullable String hostname = status.hostname();
        if (hostname != null) {
            this.hostname(ui, area, hostname, x, width);
            return;
        }

        final @Nullable String failure = status.failure();
        if (failure != null) {
            ui.truncated(failure, x, area.y() + 29, width, Tone.DANGER.text(), TextStyle.REGULAR);
            return;
        }

        final String placeholderKey = status.phase() == TunnelPhase.CONNECTING
            ? "playhosting.panel.tunnel.requesting"
            : "playhosting.panel.tunnel.not_shared";

        ui.truncated(ui.translate(placeholderKey), x, area.y() + 29, width, Theme.TEXT_FAINT, TextStyle.REGULAR);
    }

    private void hostname(Ui ui, Rect area, String hostname, int x, int width) {
        final int textWidth = Math.min(ui.textWidth(hostname, TextStyle.MONO), width - 26);
        final boolean copied = System.currentTimeMillis() < this.copiedUntil;
        final String tooltip = ui.translate(copied ? "playhosting.panel.tunnel.copied" : "playhosting.panel.tunnel.copy");
        final Rect copy = new Rect(x + textWidth + 6, area.y() + 22, 20, 20);

        ui.truncated(hostname, x, area.y() + 28, textWidth, Theme.TEXT, TextStyle.MONO);
        if (!ui.button(copy, Icon.COPY, Tone.NEUTRAL, tooltip, true)) return;

        ui.platform().clipboard(hostname);
        this.copiedUntil = System.currentTimeMillis() + 1500;
    }
}
