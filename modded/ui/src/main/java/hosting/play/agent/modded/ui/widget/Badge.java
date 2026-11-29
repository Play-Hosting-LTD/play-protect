package hosting.play.agent.modded.ui.widget;

import gg.essential.elementa.components.UIBlock;
import hosting.play.agent.modded.ui.Layout;
import hosting.play.agent.modded.ui.style.TextStyle;
import hosting.play.agent.modded.ui.style.Theme;
import hosting.play.agent.modded.ui.style.Tone;
import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * A small tinted tag, optionally led by a square status dot, sized to fit its text
 * @author polar
 */
public final class Badge extends Surface {
    private static final float HEIGHT = 12F;
    private static final float PADDING = 4F;
    private static final float DOT = 4F;
    private static final float DOT_GAP = 4F;
    private static final TextStyle STYLE = TextStyle.BODY;

    private final @Nullable UIBlock dot;
    private final Text label = new Text(STYLE, "", Theme.TEXT_HIGHLIGHT);
    private @Nullable Tone tone;

    /**
     * @param dot whether to lead the label with a status dot
     */
    public Badge(boolean dot) {
        this.setHeight(Layout.px(HEIGHT));

        this.dot = dot ? new UIBlock() : null;
        if (this.dot != null) {
            this.dot.setX(Layout.px(PADDING));
            this.dot.setY(Layout.centerY());
            this.dot.setWidth(Layout.px(DOT));
            this.dot.setHeight(Layout.px(DOT));
            this.addChild(this.dot);
        }

        this.label.setX(Layout.px(this.textX()));
        this.label.setY(Layout.centerText());
        this.addChild(this.label);
    }

    public void show(String label, Tone tone) {
        if (!label.equals(this.label.shown())) {
            this.label.show(label);
            this.setWidth(Layout.px(this.textX() + STYLE.width(label) + PADDING));
        }

        if (tone == this.tone) return;

        this.tone = tone;
        this.label.paint(tone.text());
        if (this.dot != null) this.dot.setColor(tone.text());
        this.paint(tone.background(), Theme.TEXT_SHADOW);
    }

    private float textX() {
        return PADDING + (this.dot == null ? 0 : DOT + DOT_GAP);
    }
}
