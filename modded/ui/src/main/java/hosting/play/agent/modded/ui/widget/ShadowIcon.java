package hosting.play.agent.modded.ui.widget;

import gg.essential.elementa.components.UIContainer;
import gg.essential.elementa.components.UIImage;
import hosting.play.agent.modded.ui.Layout;
import hosting.play.agent.modded.ui.style.Icon;
import hosting.play.agent.modded.ui.style.Theme;
import java.awt.Color;
import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * An icon with a one pixel shadow, matching text
 * @author polar
 */
public final class ShadowIcon extends UIContainer {
    private static final float SHADOW_OFFSET = 1F;

    private final UIImage icon;
    private @Nullable Color color;

    public ShadowIcon(Icon icon) {
        final UIImage shadow = icon.image();
        shadow.setX(Layout.px(SHADOW_OFFSET));
        shadow.setY(Layout.px(SHADOW_OFFSET));
        shadow.setColor(Theme.TEXT_SHADOW);

        this.icon = icon.image();

        this.setWidth(Layout.px(icon.size() + SHADOW_OFFSET));
        this.setHeight(Layout.px(icon.size() + SHADOW_OFFSET));
        this.addChildren(shadow, this.icon);
    }

    /**
     * @param color the color of the icon
     */
    public void paint(Color color) {
        if (color.equals(this.color)) return;

        this.color = color;
        this.icon.setColor(color);
    }
}
