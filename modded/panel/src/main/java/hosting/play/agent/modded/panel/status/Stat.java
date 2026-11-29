package hosting.play.agent.modded.panel.status;

import gg.essential.elementa.components.UIContainer;
import hosting.play.agent.modded.ui.Layout;
import hosting.play.agent.modded.ui.Translations;
import hosting.play.agent.modded.ui.style.TextStyle;
import hosting.play.agent.modded.ui.style.Theme;
import hosting.play.agent.modded.ui.widget.Label;

/**
 * A labelled value on the status card, such as the uptime, in a column of fixed width
 * @author polar
 */
final class Stat extends UIContainer {
    private final Label value = new Label(TextStyle.BODY, Theme.TEXT_HIGHLIGHT);

    /**
     * @param labelKey the translation key of the label
     */
    Stat(String labelKey) {
        final Label label = new Label(TextStyle.BODY, Theme.TEXT_MUTED);
        label.setY(Layout.px(9F));
        label.setWidth(Layout.fraction(1F));
        label.show(Translations.get(labelKey));

        this.value.setY(Layout.px(22F));
        this.value.setWidth(Layout.fraction(1F));

        this.addChildren(label, this.value);
    }

    void show(String value) {
        this.value.show(value);
    }
}
