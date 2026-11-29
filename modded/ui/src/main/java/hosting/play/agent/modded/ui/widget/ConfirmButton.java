package hosting.play.agent.modded.ui.widget;

import hosting.play.agent.modded.ui.style.ButtonStyle;
import hosting.play.agent.modded.ui.style.Icon;
import java.time.Duration;

/**
 * An icon button that needs two clicks in a row to run its action
 * @author polar
 */
public final class ConfirmButton extends IconButton {
    private static final Duration WINDOW = Duration.ofSeconds(3);

    private final String tooltip;
    private final String confirmTooltip;
    private Runnable action = () -> {};
    private boolean enabled = true;
    private long armedUntil;

    public ConfirmButton(Icon icon, float size, String tooltip, String confirmTooltip) {
        super(icon, size, ButtonStyle.NEUTRAL, tooltip);

        this.tooltip = tooltip;
        this.confirmTooltip = confirmTooltip;
        this.onClick(this::press);
    }

    /**
     * @param action what to run once the button was clicked twice in a row
     */
    public void onConfirm(Runnable action) {
        this.action = action;
    }

    /**
     * @param enabled whether the button can be clicked
     */
    public void enable(boolean enabled) {
        if (enabled == this.enabled) return;

        this.enabled = enabled;
        if (!enabled) this.armedUntil = 0;

        this.refresh();
    }

    @Override
    public void animationFrame() {
        super.animationFrame();
        if (this.armedUntil != 0 && !this.armed()) this.disarm();
    }

    private void press() {
        if (!this.armed()) {
            this.armedUntil = System.currentTimeMillis() + WINDOW.toMillis();
            this.refresh();
            return;
        }

        this.disarm();
        this.action.run();
    }

    private void disarm() {
        this.armedUntil = 0;
        this.refresh();
    }

    private boolean armed() {
        return System.currentTimeMillis() < this.armedUntil;
    }

    private void refresh() {
        final boolean armed = this.armed();
        this.show(armed ? ButtonStyle.DANGER : ButtonStyle.NEUTRAL, armed ? this.confirmTooltip : this.tooltip, this.enabled);
    }
}
