package hosting.play.agent.modded.ui.style;

import gg.essential.elementa.UIComponent;
import gg.essential.elementa.constraints.PixelConstraint;
import gg.essential.elementa.font.DefaultFonts;
import gg.essential.elementa.font.FontProvider;

/**
 * How text is drawn, in Minecraft's font at whole pixel scales
 * @author polar
 */
public enum TextStyle {
    TITLE(2F),
    BODY(1F),
    ;

    private static final float POINT_SIZE = 10F;

    private final float scale;

    TextStyle(float scale) {
        this.scale = scale;
    }

    /**
     * @param component the text component to draw in this style
     */
    public void applyTo(UIComponent component) {
        component.setFontProvider(font());
        component.setTextScale(new PixelConstraint(this.scale));
    }

    /**
     * @param text the text to measure
     * @return the width the text takes up in this style
     */
    public float width(String text) {
        return font().getStringWidth(text, POINT_SIZE) * this.scale;
    }

    /**
     * @return the height of a line of text in this style
     */
    public float height() {
        return font().getStringHeight("H", POINT_SIZE) * this.scale;
    }

    /**
     * Shortens text with an ellipsis to fit the given width
     */
    public String fit(String text, float maxWidth) {
        if (this.width(text) <= maxWidth) return text;

        final String ellipsis = "...";
        final float available = maxWidth - this.width(ellipsis);
        int length = text.length();

        while (length > 0 && this.width(text.substring(0, length)) > available) {
            length--;
        }

        return text.substring(0, length).stripTrailing() + ellipsis;
    }

    private static FontProvider font() {
        return DefaultFonts.INSTANCE.getVANILLA_FONT_RENDERER();
    }
}
