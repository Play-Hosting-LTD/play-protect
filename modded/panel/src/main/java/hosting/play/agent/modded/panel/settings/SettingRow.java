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
    private final Label name = new Label(TextStyle.BODY, Theme.TEXT_HIGHLIGHT);
    private final Label description = new Label(TextStyle.BODY, Theme.TEXT_MUTED);

    private final WorldHost host;
    private final HostSetting setting;
    private boolean enabled;
    private boolean locked;

    SettingRow(WorldHost host, HostSetting setting) {
        this.host = host;
        this.setting = setting;

        this.setY(new SiblingConstraint());
        this.setWidth(Layout.fraction(1F));
        this.setHeight(Layout.px(HEIGHT));

        final RowBackground background = new RowBackground(this, 0F);

        this.name.setX(Layout.px(PADDING));
        this.name.setY(Layout.px(6F));
        this.name.setWidth(Layout.fillLess(PADDING + TOGGLE_ROOM));
        this.name.show(Translations.get(setting.translationKey()));

        this.description.setX(Layout.px(PADDING));
        this.description.setY(Layout.px(17F));
        this.description.setWidth(Layout.fillLess(PADDING + TOGGLE_ROOM));
        this.description.show(Translations.get(setting.translationKey() + ".description"));

        this.toggle.setX(Layout.fromEnd(20F + PADDING));
        this.toggle.setY(Layout.centerY());

        final UIBlock divider = new UIBlock(Theme.DIVIDER);
        divider.setY(Layout.fromEnd(1F));
        divider.setWidth(Layout.fraction(1F));
        divider.setHeight(Layout.px(1F));

        this.addChildren(background, this.name, this.description, this.toggle, divider);
        this.onMouseClickConsumer(event -> this.toggle());
    }

    void update(WorldSnapshot snapshot) {
        this.enabled = snapshot.enabled(this.setting);
        this.toggle.show(this.enabled);

        final boolean locked = snapshot.locked(this.setting);
        if (locked == this.locked) return;

        this.locked = locked;
        this.restyle();
    }

    private void toggle() {
        if (this.locked) return;
        this.host.setting(this.setting, !this.enabled);
    }

    private void restyle() {
        final String suffix = this.locked ? ".locked" : ".description";

        this.name.show(Translations.get(this.setting.translationKey()), this.locked ? Theme.TEXT_DISABLED : Theme.TEXT_HIGHLIGHT);
        this.description.show(Translations.get(this.setting.translationKey() + suffix), this.locked ? Theme.TEXT_DISABLED : Theme.TEXT_MUTED);
    }
}
