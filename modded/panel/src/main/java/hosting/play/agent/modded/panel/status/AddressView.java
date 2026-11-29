package hosting.play.agent.modded.panel.status;

import gg.essential.elementa.UIComponent;
import gg.essential.elementa.components.UIContainer;
import gg.essential.elementa.dsl.BasicConstraintsKt;
import gg.essential.universal.UDesktop;
import hosting.play.agent.modded.tunnel.TunnelPhase;
import hosting.play.agent.modded.tunnel.TunnelStatus;
import hosting.play.agent.modded.panel.Icons;
import hosting.play.agent.modded.ui.Layout;
import hosting.play.agent.modded.ui.Presence;
import hosting.play.agent.modded.ui.Translations;
import hosting.play.agent.modded.ui.style.ButtonStyle;
import hosting.play.agent.modded.ui.style.TextStyle;
import hosting.play.agent.modded.ui.style.Theme;
import hosting.play.agent.modded.ui.style.Tone;
import hosting.play.agent.modded.ui.widget.IconButton;
import hosting.play.agent.modded.ui.widget.Label;
import hosting.play.agent.modded.ui.widget.Text;
import java.time.Duration;
import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * Shows the address players join with, or why there is none
 * @author polar
 */
final class AddressView extends UIContainer {
    private static final Duration COPIED = Duration.ofMillis(1500);
    private static final float COPY_SIZE = 14F;
    private static final float COPY_GAP = 4F;
    private static final float VALUE_Y = 22F;
    private static final TextStyle STYLE = TextStyle.BODY;

    private final Text heading = new Text(STYLE, "", Theme.TEXT_MUTED);
    private final Label hostname = new Label(STYLE, Theme.TEXT_HIGHLIGHT);
    private final IconButton copy = new IconButton(Icons.COPY, COPY_SIZE, ButtonStyle.NEUTRAL, null);
    private final Label message = new Label(STYLE, Theme.TEXT_MUTED);
    private final Presence hostnameShown;
    private final Presence copyShown;
    private final Presence messageShown;

    private String address = "";
    private long copiedUntil;

    AddressView() {
        this.heading.setY(Layout.px(9F));

        this.hostname.setY(Layout.px(VALUE_Y));
        this.hostname.setWidth(BasicConstraintsKt.basicWidthConstraint(this::hostnameWidth));

        this.copy.setX(BasicConstraintsKt.basicXConstraint(this::copyX));
        this.copy.setY(Layout.px(VALUE_Y - 3F));
        this.copy.onClick(this::copyAddress);

        this.message.setY(Layout.px(VALUE_Y));
        this.message.setWidth(Layout.fraction(1F));

        this.addChildren(this.heading, this.hostname, this.copy, this.message);
        this.hostnameShown = new Presence(this.hostname);
        this.copyShown = new Presence(this.copy);
        this.messageShown = new Presence(this.message);
    }

    void update(TunnelStatus status) {
        final boolean failed = status.phase() == TunnelPhase.FAILED;
        this.heading.show(Translations.get(failed ? "playhosting.panel.tunnel.error" : "playhosting.panel.tunnel.address"));

        final @Nullable String hostname = status.hostname();
        this.hostnameShown.show(hostname != null);
        this.copyShown.show(hostname != null);
        this.messageShown.show(hostname == null);

        if (hostname != null) {
            this.showHostname(hostname);
            return;
        }

        final @Nullable String failure = status.failure();
        if (failure != null) {
            this.message.show(failure, Tone.DANGER.text());
            return;
        }

        final String placeholder = status.phase() == TunnelPhase.CONNECTING
            ? "playhosting.panel.tunnel.requesting"
            : "playhosting.panel.tunnel.not_shared";

        this.message.show(Translations.get(placeholder), Theme.TEXT_MUTED);
    }

    private void showHostname(String hostname) {
        final boolean copied = System.currentTimeMillis() < this.copiedUntil;

        this.address = hostname;
        this.hostname.show(hostname);
        this.copy.show(ButtonStyle.NEUTRAL, Translations.get(copied ? "playhosting.panel.tunnel.copied" : "playhosting.panel.tunnel.copy"), true);
    }

    private void copyAddress() {
        UDesktop.setClipboardString(this.address);
        this.copiedUntil = System.currentTimeMillis() + COPIED.toMillis();
    }

    /**
     * @return the hostname's own width, shrunk so the copy button still fits beside it
     */
    private Float hostnameWidth(UIComponent hostname) {
        final float available = this.getWidth() - COPY_SIZE - COPY_GAP;
        return Math.max(0F, Math.min(STYLE.width(this.address), available));
    }

    /**
     * @return the left edge of the copy button, right after the hostname
     */
    private Float copyX(UIComponent copy) {
        return this.getLeft() + this.hostnameWidth(this.hostname) + COPY_GAP;
    }
}
