package hosting.play.agent.modded.ui.widget;

import gg.essential.elementa.components.UIBlock;
import gg.essential.elementa.constraints.ConstantColorConstraint;
import gg.essential.elementa.constraints.animation.AnimatingConstraints;
import gg.essential.elementa.constraints.animation.Animations;
import hosting.play.agent.modded.ui.Layout;
import hosting.play.agent.modded.ui.style.Theme;

/**
 * A flat switch showing whether something is on, sliding its knob between states
 * @author polar
 */
public final class Toggle extends Surface {
    private static final float WIDTH = 20F;
    private static final float HEIGHT = 11F;
    private static final float KNOB = 7F;
    private static final float INSET = 2F;
    private static final float SECONDS = 0.12F;

    private final UIBlock knob = new UIBlock(Theme.TEXT_MUTED);
    private boolean on;

    public Toggle() {
        this.setWidth(Layout.px(WIDTH));
        this.setHeight(Layout.px(HEIGHT));
        this.paint(Theme.SWITCH_OFF, Theme.TEXT_SHADOW);

        this.knob.setX(Layout.px(INSET));
        this.knob.setY(Layout.centerY());
        this.knob.setWidth(Layout.px(KNOB));
        this.knob.setHeight(Layout.px(KNOB));
        this.addChild(this.knob);
    }

    /**
     * @param on whether the switch is on, animating towards it if it changed
     */
    public void show(boolean on) {
        if (this.on == on) return;
        this.on = on;

        this.paint(on ? Theme.GREEN : Theme.SWITCH_OFF, Theme.TEXT_SHADOW);

        final AnimatingConstraints knob = this.knob.makeAnimation();
        knob.setXAnimation(Animations.OUT_QUAD, SECONDS, Layout.px(on ? WIDTH - KNOB - INSET : INSET));
        knob.setColorAnimation(Animations.OUT_QUAD, SECONDS, new ConstantColorConstraint(on ? Theme.TEXT_HIGHLIGHT : Theme.TEXT_MUTED));
        this.knob.animateTo(knob);
    }
}
