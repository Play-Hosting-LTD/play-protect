package hosting.play.agent.modded.panel;

import gg.essential.elementa.components.UIContainer;
import hosting.play.agent.modded.host.WorldSnapshot;
import hosting.play.agent.modded.ui.Layout;
import hosting.play.agent.modded.ui.Translations;
import hosting.play.agent.modded.ui.style.ButtonStyle;
import hosting.play.agent.modded.ui.style.TextStyle;
import hosting.play.agent.modded.ui.style.Theme;
import hosting.play.agent.modded.ui.widget.IconButton;
import hosting.play.agent.modded.ui.widget.Label;
import hosting.play.agent.modded.ui.widget.Text;
import java.util.Locale;

/**
 * The panel's title bar
 * @author polar
 */
final class PanelHeader extends UIContainer {
    private static final float PADDING = 8F;
    private static final float CLOSE_SIZE = 14F;
    private static final float GAP = 8F;

    private final Label subtitle = new Label(TextStyle.BODY, Theme.TEXT_MUTED);

    PanelHeader(Runnable close) {
        final String name = Translations.get("playhosting.panel.title");
        final Text title = new Text(TextStyle.BODY, name, Theme.TEXT_HIGHLIGHT);
        title.setX(Layout.px(PADDING));
        title.setY(Layout.centerText());

        final float subtitleX = PADDING + TextStyle.BODY.width(name) + GAP;
        this.subtitle.setX(Layout.px(subtitleX));
        this.subtitle.setY(Layout.centerText());
        this.subtitle.setWidth(Layout.fillLess(subtitleX + CLOSE_SIZE + PADDING + GAP));

        final IconButton button = new IconButton(Icons.CLOSE, CLOSE_SIZE, ButtonStyle.NEUTRAL, null);
        button.setX(Layout.fromEnd(CLOSE_SIZE + PADDING - 3F));
        button.setY(Layout.centerY());
        button.onClick(close);

        this.addChildren(title, this.subtitle, button);
    }

    void update(WorldSnapshot snapshot) {
        final String tps = String.format(Locale.ROOT, "%.1f", snapshot.tps());
        this.subtitle.show(Translations.get("playhosting.panel.subtitle", snapshot.version(), tps));
    }
}
