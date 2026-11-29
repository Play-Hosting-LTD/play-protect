package hosting.play.agent.modded.ui.widget;

import hosting.play.agent.modded.ui.Layout;
import hosting.play.agent.modded.ui.style.ButtonStyle;
import hosting.play.agent.modded.ui.style.Icon;
import java.awt.Color;
import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * A square button showing a pixel art icon, with an optional tooltip
 * @author polar
 */
public class IconButton extends Pressable {
    private final ShadowIcon icon;
    private @Nullable String tooltip;

    public IconButton(Icon icon, float size, ButtonStyle style, @Nullable String tooltip) {
        super(style);

        this.tooltip = tooltip;
        this.icon = new ShadowIcon(icon);
        this.icon.setX(Layout.centerX());
        this.icon.setY(Layout.centerY());
        this.addChild(this.icon);

        this.setWidth(Layout.px(size));
        this.setHeight(Layout.px(size));
        Tooltip.attach(this, () -> this.tooltip);
        this.repaint();
    }

    public final void show(ButtonStyle style, @Nullable String tooltip, boolean enabled) {
        this.tooltip = tooltip;
        this.restyle(style, enabled);
    }

    @Override
    protected final void paintContent(Color color) {
        this.icon.paint(color);
    }
}
