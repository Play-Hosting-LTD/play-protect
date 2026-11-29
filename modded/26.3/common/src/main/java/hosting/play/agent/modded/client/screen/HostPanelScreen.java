package hosting.play.agent.modded.client.screen;

import com.mojang.blaze3d.platform.Window;
import gg.essential.elementa.ElementaVersion;
import gg.essential.elementa.WindowScreen;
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
    private static final int PANEL_WIDTH = 860;
    private static final int PANEL_HEIGHT = 620;
    private static final int MAX_SCALE = 3;

    private final HostPanel panel;

    public HostPanelScreen(@Nullable Screen parent, WorldHost host) {
        super(ElementaVersion.V11, true, false, true, guiScale(Minecraft.getInstance().getWindow()));

        final Minecraft minecraft = Minecraft.getInstance();
        this.panel = new HostPanel(host, new SkinFaces(minecraft), () -> minecraft.gui.setScreen(parent));
        this.getWindow().addChild(this.panel);
        this.panel.tick();
    }

    @Override
    public void onTick() {
        super.onTick();
        this.panel.tick();
    }

    /**
     * @return the largest GUI scale the panel fits in
     */
    private static int guiScale(Window window) {
        final int fit = Math.min(window.getWidth() / PANEL_WIDTH, window.getHeight() / PANEL_HEIGHT);
        return Math.clamp(fit, 1, MAX_SCALE);
    }
}
