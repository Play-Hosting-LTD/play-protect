package hosting.play.agent.modded.client.screen;

import com.mojang.blaze3d.platform.Window;
import gg.essential.elementa.ElementaVersion;
import gg.essential.elementa.WindowScreen;
import gg.essential.universal.UResolution;
import hosting.play.agent.modded.host.WorldHost;
import hosting.play.agent.modded.panel.HostPanel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * Shows the host panel
 * @author polar
 */
public final class HostPanelScreen extends WindowScreen {
    private static final float MARGIN = 48F;
    private static final float FIT_WIDTH = HostPanel.WIDTH + MARGIN;
    private static final float FIT_HEIGHT = HostPanel.HEIGHT + MARGIN;
    private static final float MIN_WIDTH = 560F;
    private static final float MIN_HEIGHT = 330F;

    private final HostPanel panel;
    private final int preferredScale = Minecraft.getInstance().options.guiScale().get();

    public HostPanelScreen(@Nullable Screen parent, WorldHost host) {
        super(ElementaVersion.V11, true, false, true);

        final Minecraft minecraft = Minecraft.getInstance();
        this.panel = new HostPanel(host, new SkinFaces(minecraft), () -> minecraft.gui.setScreen(parent));
        this.getWindow().addChild(this.panel);
        this.panel.tick();
    }

    @Override
    public void initScreen(int width, int height) {
        final int scale = this.guiScale(Minecraft.getInstance().getWindow());
        if (scale != this.getNewGuiScale()) {
            this.setNewGuiScale(scale);
            this.updateGuiScale();
        }

        super.initScreen(UResolution.getScaledWidth(), UResolution.getScaledHeight());
    }

    @Override
    public void onTick() {
        super.onTick();
        this.panel.tick();
    }

    /**
     * @return the player's GUI scale, lowered until the panel fits
     */
    private int guiScale(Window window) {
        final int preferred = window.calculateScale(this.preferredScale, Minecraft.getInstance().options.forceUnicodeFont().get());

        final int comfortable = fitting(window, preferred, FIT_WIDTH, FIT_HEIGHT);
        if (comfortable > 1) return comfortable;

        return fitting(window, preferred, MIN_WIDTH, MIN_HEIGHT);
    }

    /**
     * @return the largest scale up to the given one where the window has the given room, at least 1
     */
    private static int fitting(Window window, int scale, float width, float height) {
        int current = scale;
        while (current > 1 && (window.getWidth() / current < width || window.getHeight() / current < height)) current--;

        return current;
    }
}
