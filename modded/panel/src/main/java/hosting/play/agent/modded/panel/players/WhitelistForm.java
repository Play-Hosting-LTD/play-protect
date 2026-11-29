package hosting.play.agent.modded.panel.players;

import gg.essential.elementa.components.UIContainer;
import gg.essential.elementa.constraints.PixelConstraint;
import hosting.play.agent.modded.host.WorldHost;
import hosting.play.agent.modded.ui.Layout;
import hosting.play.agent.modded.ui.Presence;
import hosting.play.agent.modded.ui.Translations;
import hosting.play.agent.modded.ui.style.ButtonStyle;
import hosting.play.agent.modded.ui.style.TextStyle;
import hosting.play.agent.modded.ui.style.Theme;
import hosting.play.agent.modded.ui.style.Tone;
import hosting.play.agent.modded.ui.widget.Button;
import hosting.play.agent.modded.ui.widget.Label;
import hosting.play.agent.modded.ui.widget.TextField;
import java.awt.Color;
import java.time.Duration;
import java.util.regex.Pattern;
import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * A field adding players to the whitelist by name
 * @author polar
 */
final class WhitelistForm extends UIContainer {
    private static final Pattern PLAYER_NAME = Pattern.compile("[A-Za-z0-9_]{1,16}");
    private static final int NAME_LENGTH = 16;
    private static final float CONTROLS_HEIGHT = 20F;
    private static final float NOTICE_Y = CONTROLS_HEIGHT + 5F;
    private static final float NOTICE_HEIGHT = 10F;
    private static final Duration NOTICE_DURATION = Duration.ofSeconds(4);

    private final TextField name = new TextField(Translations.get("playhosting.panel.whitelist.placeholder"), NAME_LENGTH);
    private final Label notice = new Label(TextStyle.BODY, Theme.TEXT_MUTED);
    private final Presence noticeShown;

    private final WorldHost host;
    private volatile @Nullable Notice pending;
    private @Nullable Notice shown;

    WhitelistForm(WorldHost host) {
        this.host = host;

        final String label = Translations.get("playhosting.panel.whitelist.add");
        final Button add = new Button(label, ButtonStyle.SUCCESS);
        add.setX(new PixelConstraint(0F, true));
        add.onClick(this::submit);

        this.name.setWidth(Layout.fillLess(TextStyle.BODY.width(label) + 20F + 4F));
        this.name.onSubmit(text -> this.submit());

        this.notice.setY(Layout.px(NOTICE_Y));
        this.notice.setWidth(Layout.fraction(1F));

        this.addChildren(this.name, add, this.notice);
        this.noticeShown = new Presence(this.notice);
        this.showNotice(null);
    }

    /**
     * Shows or hides the notice when it arrives or expires
     */
    @Override
    public void animationFrame() {
        super.animationFrame();

        final @Nullable Notice latest = this.pending;
        final boolean expired = latest != null && this.noticeShown.visible() && latest.expired();
        if (latest != this.shown || expired) this.showNotice(latest);
    }

    private void submit() {
        final String name = this.name.value().strip();
        if (name.isEmpty()) return;

        if (!PLAYER_NAME.matcher(name).matches()) {
            this.notify("playhosting.panel.whitelist.invalid", name, Tone.DANGER.text());
            return;
        }

        this.name.clear();
        this.notify("playhosting.panel.whitelist.looking_up", name, Theme.TEXT_MUTED);

        this.host.whitelist(name).whenComplete((found, error) -> {
            final boolean added = error == null && Boolean.TRUE.equals(found);

            if (added) this.notify("playhosting.panel.whitelist.added", name, Tone.SUCCESS.text());
            else this.notify("playhosting.panel.whitelist.missing", name, Tone.DANGER.text());
        });
    }

    /**
     * Queues a notice to be shown on the next frame, may be called from any thread
     */
    private void notify(String key, String name, Color color) {
        this.pending = new Notice(Translations.get(key, name), color, System.currentTimeMillis() + NOTICE_DURATION.toMillis());
    }

    private void showNotice(@Nullable Notice notice) {
        final boolean visible = notice != null && !notice.expired();
        final boolean resized = visible != this.noticeShown.visible() || this.shown == null;
        this.shown = notice;

        if (visible) this.notice.show(notice.text(), notice.color());
        this.noticeShown.show(visible);

        if (resized) this.setHeight(Layout.px(visible ? NOTICE_Y + NOTICE_HEIGHT : CONTROLS_HEIGHT));
    }

    /**
     * A short lived message about the last whitelist change
     * @author polar
     */
    private record Notice(String text, Color color, long until) {
        boolean expired() {
            return System.currentTimeMillis() >= this.until;
        }
    }
}
