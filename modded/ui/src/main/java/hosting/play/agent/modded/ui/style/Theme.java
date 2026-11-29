package hosting.play.agent.modded.ui.style;

import java.awt.Color;
import lombok.experimental.UtilityClass;

/**
 * The colors of the interface
 * @author polar
 */
@UtilityClass
public class Theme {
    public final Color BACKDROP = argb(0xD80E0D0B);
    public final Color GUI_BACKGROUND = rgb(0x171614);
    public final Color COMPONENT_BACKGROUND = rgb(0x201F1C);
    public final Color COMPONENT_HIGHLIGHT = rgb(0x2C2A26);
    public final Color COMPONENT_SELECTED = rgb(0x2B2619);
    public final Color OUTLINE = rgb(0x2E2C28);
    public final Color MODAL_OUTLINE = rgb(0x3D3A34);
    public final Color DIVIDER = rgb(0x2E2C28);
    public final Color TRANSPARENT = argb(0x00000000);

    public final Color SWITCH_OFF = rgb(0x3B3833);
    public final Color INPUT = rgb(0x1A1917);
    public final Color INPUT_OUTLINE = rgb(0x44413A);
    public final Color ACCENT = rgb(0xEAC971);
    public final Color SCROLLBAR = rgb(0x5A564E);

    public final Color TEXT = rgb(0xC4C0B8);
    public final Color TEXT_HIGHLIGHT = rgb(0xECE8E0);
    public final Color TEXT_MUTED = rgb(0x9A958C);
    public final Color TEXT_DISABLED = rgb(0x706C64);
    public final Color TEXT_SHADOW = rgb(0x141311);

    public final Color GREEN = rgb(0x3FBF68);
    public final Color ONLINE = rgb(0x4FD98A);
    public final Color ORANGE = rgb(0xF09A48);
    public final Color GOLD = rgb(0xE8B04A);
    public final Color RED = rgb(0xEE5A55);

    /**
     * @param color the color as {@code 0xAARRGGBB}
     * @return the color
     */
    public Color argb(int color) {
        return new Color(color, true);
    }

    /**
     * @param color the color as {@code 0xRRGGBB}, fully opaque
     * @return the color
     */
    public Color rgb(int color) {
        return new Color(color);
    }
}
