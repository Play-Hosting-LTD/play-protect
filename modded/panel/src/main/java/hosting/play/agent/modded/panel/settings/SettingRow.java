package hosting.play.agent.modded.panel.settings;

import gg.essential.elementa.components.UIBlock;
import gg.essential.elementa.components.UIContainer;
import gg.essential.elementa.constraints.SiblingConstraint;
import hosting.play.agent.modded.host.HostSetting;
import hosting.play.agent.modded.host.WorldHost;
import hosting.play.agent.modded.host.WorldSnapshot;
import hosting.play.agent.modded.ui.Layout;
import hosting.play.agent.modded.ui.Translations;
import hosting.play.agent.modded.ui.style.TextStyle;
import hosting.play.agent.modded.ui.style.Theme;
import hosting.play.agent.modded.ui.widget.Label;
import hosting.play.agent.modded.ui.widget.RowBackground;
import hosting.play.agent.modded.ui.widget.Toggle;

/**
 * A setting with its description and a switch, toggled by clicking anywhere on the row
 * @author polar
 */
final class SettingRow extends UIContainer {
    private static final float HEIGHT = 31F;
    private static final float PADDING = 7F;
    private static final float TOGGLE_ROOM = 20F + PADDING * 2;

    private final Toggle toggle = new Toggle();

    private final WorldHost host;
    private final HostSetting setting;
    private boolean enabled;

    SettingRow(WorldHost host, HostSetting setting) {
        this.host = host;
        this.setting = setting;

        this.setY(new SiblingConstraint());
        this.setWidth(Layout.fraction(1F));
        this.setHeight(Layout.px(HEIGHT));

        final RowBackground background = new RowBackground(this, 0F);

        final Label name = new Label(TextStyle.BODY, Theme.TEXT_HIGHLIGHT);
        name.setX(Layout.px(PADDING));
        name.setY(Layout.px(6F));
        name.setWidth(Layout.fillLess(PADDING + TOGGLE_ROOM));
        name.show(Translations.get(setting.translationKey()));

        final Label description = new Label(TextStyle.BODY, Theme.TEXT_MUTED);
        description.setX(Layout.px(PADDING));
        description.setY(Layout.px(17F));
        description.setWidth(Layout.fillLess(PADDING + TOGGLE_ROOM));
        description.show(Translations.get(setting.translationKey() + ".description"));

        this.toggle.setX(Layout.fromEnd(20F + PADDING));
        this.toggle.setY(Layout.centerY());

        final UIBlock divider = new UIBlock(Theme.DIVIDER);
        divider.setY(Layout.fromEnd(1F));
        divider.setWidth(Layout.fraction(1F));
        divider.setHeight(Layout.px(1F));

        this.addChildren(background, name, description, this.toggle, divider);
        this.onMouseClickConsumer(event -> this.host.setting(this.setting, !this.enabled));
    }

    void update(WorldSnapshot snapshot) {
        this.enabled = snapshot.enabled(this.setting);
        this.toggle.show(this.enabled);
    }
}
