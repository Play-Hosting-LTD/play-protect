package hosting.play.agent.modded.ui;

import gg.essential.elementa.UIComponent;

/**
 * Shows or hides a component, only touching it when that changes
 * @author polar
 */
public final class Presence {
    private final UIComponent component;
    private boolean visible = true;

    /**
     * @param component the component to show or hide, which must currently be shown
     */
    public Presence(UIComponent component) {
        this.component = component;
    }

    /**
     * @param visible whether the component should be shown
     */
    public void show(boolean visible) {
        if (visible == this.visible) return;
        this.visible = visible;

        if (visible) this.component.unhide(true);
        else this.component.hide(true);
    }

    /**
     * @return whether the component is shown
     */
    public boolean visible() {
        return this.visible;
    }
}
