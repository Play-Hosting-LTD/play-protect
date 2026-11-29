package hosting.play.agent.modded.panel.settings;

import gg.essential.elementa.components.UIBlock;
import gg.essential.elementa.components.UIContainer;
import gg.essential.elementa.effects.ScissorEffect;
import hosting.play.agent.modded.host.HostSetting;
import hosting.play.agent.modded.host.WorldHost;
import hosting.play.agent.modded.host.WorldSnapshot;
import hosting.play.agent.modded.ui.Layout;
import hosting.play.agent.modded.ui.Translations;
import hosting.play.agent.modded.ui.style.TextStyle;
import hosting.play.agent.modded.ui.style.Theme;
import hosting.play.agent.modded.ui.widget.Card;
import hosting.play.agent.modded.ui.widget.Text;
import java.util.ArrayList;
import java.util.List;

/**
 * The card listing the server settings the host can toggle
 * @author polar
 */
public final class SettingsCard extends Card {
    private static final float PADDING = 8F;
    private static final float HEADER_HEIGHT = 32F;

    private final List<SettingRow> rows = new ArrayList<>();

    public SettingsCard(WorldHost host) {
        final UIContainer header = new UIContainer();
        header.setWidth(Layout.fraction(1F));
        header.setHeight(Layout.px(HEADER_HEIGHT));

        final Text title = new Text(TextStyle.BODY, Translations.get("playhosting.panel.settings"), Theme.TEXT_HIGHLIGHT);
        title.setX(Layout.px(PADDING));
        title.setY(Layout.centerText());
        header.addChild(title);

        final UIBlock divider = new UIBlock(Theme.DIVIDER);
        divider.setY(Layout.px(HEADER_HEIGHT));
        divider.setWidth(Layout.fraction(1F));
        divider.setHeight(Layout.px(1F));

        final UIContainer list = new UIContainer();
        list.setX(Layout.px(1F));
        list.setY(Layout.px(HEADER_HEIGHT + 1F));
        list.setWidth(Layout.fillLess(2F));
        list.setHeight(Layout.fillLess(HEADER_HEIGHT + 2F));
        list.enableEffect(new ScissorEffect());

        for (final HostSetting setting : HostSetting.values()) {
            final SettingRow row = new SettingRow(host, setting);
            this.rows.add(row);
            list.addChild(row);
        }

        this.addChildren(header, divider, list);
    }

    public void update(WorldSnapshot snapshot) {
        this.rows.forEach(row -> row.update(snapshot));
    }
}
