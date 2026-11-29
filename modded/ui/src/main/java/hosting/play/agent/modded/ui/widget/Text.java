package hosting.play.agent.modded.ui.widget;

import gg.essential.elementa.components.UIText;
import hosting.play.agent.modded.ui.style.TextStyle;
import hosting.play.agent.modded.ui.style.Theme;
import java.awt.Color;

/**
 * A line of shadowed text that only updates when its text or color changes
 * @author polar
 */
public final class Text extends UIText {
    private String shown;
    private Color color;

    public Text(TextStyle style, String text, Color color) {
        super(text, true);

        this.shown = text;
        this.color = color;
        this.setColor(color);
        this.setShadowColor(Theme.TEXT_SHADOW);
        style.applyTo(this);
    }

    /**
     * @param text the text to show
     */
    public void show(String text) {
        if (text.equals(this.shown)) return;

        this.shown = text;
        this.setText(text);
    }

    /**
     * @param color the color of the text
     */
    public void paint(Color color) {
        if (color.equals(this.color)) return;

        this.color = color;
        this.setColor(color);
    }

    /**
     * @return the text currently shown
     */
    public String shown() {
        return this.shown;
    }
}
