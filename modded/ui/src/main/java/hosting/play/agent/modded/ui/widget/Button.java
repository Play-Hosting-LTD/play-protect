package hosting.play.agent.modded.ui.widget;

import hosting.play.agent.modded.ui.Layout;
import hosting.play.agent.modded.ui.style.ButtonStyle;
import hosting.play.agent.modded.ui.style.TextStyle;
import hosting.play.agent.modded.ui.style.Theme;
import java.awt.Color;

/**
 * A button with a text label, sized to fit it unless given a fixed width
 * @author polar
 */
public final class Button extends Pressable {
    private static final float HEIGHT = 20F;
    private static final float PADDING = 20F;
    private static final TextStyle STYLE = TextStyle.BODY;

    private final Text label;
    private final boolean fitted;

    /**
     * Creates a button that grows and shrinks with its label
     */
    public Button(String label, ButtonStyle style) {
        this(label, style, true);
        this.setWidth(Layout.px(STYLE.width(label) + PADDING));
    }

    /**
     * Creates a button of a fixed width, centering whatever label it shows
     */
    public Button(String label, ButtonStyle style, float width) {
        this(label, style, false);
        this.setWidth(Layout.px(width));
    }

    private Button(String label, ButtonStyle style, boolean fitted) {
        super(style);

        this.fitted = fitted;
        this.label = new Text(STYLE, label, Theme.TEXT_HIGHLIGHT);
        this.label.setX(Layout.centerX());
        this.label.setY(Layout.centerText());
        this.addChild(this.label);

        this.setHeight(Layout.px(HEIGHT));
        this.repaint();
    }

    /**
     * @param label the text on the button
     * @param style the colors of the button
     */
    public void show(String label, ButtonStyle style) {
        if (!label.equals(this.label.shown())) {
            this.label.show(label);
            if (this.fitted) this.setWidth(Layout.px(STYLE.width(label) + PADDING));
        }

        this.restyle(style, true);
    }

    @Override
    protected void paintContent(Color color) {
        this.label.paint(color);
    }
}
