package hosting.play.agent.modded.panel;

import hosting.play.agent.modded.host.HostSetting;
import hosting.play.agent.modded.host.WorldHost;
import hosting.play.agent.modded.host.WorldSnapshot;
import hosting.play.agent.modded.ui.Rect;
import hosting.play.agent.modded.ui.Shapes;
import hosting.play.agent.modded.ui.TextStyle;
import hosting.play.agent.modded.ui.Theme;
import hosting.play.agent.modded.ui.Ui;
import lombok.RequiredArgsConstructor;

/**
 * The card listing the server settings the host can toggle
 * @author santio
 */
@RequiredArgsConstructor
final class SettingsCard {
    private final WorldHost host;

    void render(Ui ui, Rect area, WorldSnapshot snapshot) {
        Shapes.rounded(ui.canvas(), area, 6, Theme.CARD, Theme.CARD_BORDER);

        final Rect inner = area.inset(14, 0);
        ui.text(ui.translate("playhosting.panel.settings"), inner.x(), area.y() + 16, Theme.TEXT, TextStyle.BOLD);

        final Rect rows = inner.cutTop(36);
        ui.clip(rows.inset(-4, 0));

        int y = rows.y();
        for (final HostSetting setting : HostSetting.values()) {
            final Rect row = new Rect(rows.x(), y, rows.width(), 38);

            this.row(ui, row, setting, snapshot.enabled(setting));
            ui.canvas().fill(row.x(), row.bottom() - 1, row.width(), 1, Theme.DIVIDER);

            y += row.height();
        }

        ui.unclip();
    }

    private void row(Ui ui, Rect row, HostSetting setting, boolean enabled) {
        final int textWidth = row.width() - 34;
        final String name = ui.translate(setting.translationKey());
        final String description = ui.translate(setting.translationKey() + ".description");

        ui.truncated(name, row.x(), row.y() + 8, textWidth, Theme.TEXT, TextStyle.REGULAR);
        ui.truncated(description, row.x(), row.y() + 22, textWidth, Theme.TEXT_MUTED, TextStyle.SMALL);

        if (ui.toggle(setting, row, enabled)) this.host.setting(setting, !enabled);
    }
}
