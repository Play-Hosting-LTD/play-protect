package hosting.play.agent.modded.client.panel;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Window;
import hosting.play.agent.modded.host.WorldHost;
import hosting.play.agent.modded.panel.HostPanel;
import hosting.play.agent.modded.ui.Key;
import hosting.play.agent.modded.ui.Ui;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * Shows the play.hosting panel, forwarding Minecraft's input and rendering to it
 * @author santio
 */
public final class HostPanelScreen extends Screen {
    private final @Nullable Screen parent;

    private final HostPanel panel;
    private final Ui ui;
    private final RasterTextures textures;

    public HostPanelScreen(@Nullable Screen parent, WorldHost host) {
        super(Component.translatable("playhosting.panel.title"));

        this.parent = parent;
        this.panel = new HostPanel(host);
        this.ui = new Ui(new MinecraftUiPlatform(this.minecraft, this::onClose));
        this.textures = new RasterTextures(this.minecraft.getTextureManager());
    }

    @Override
    public void removed() {
        this.textures.close();
    }

    @Override
    protected void init() {
        this.panel.tick();
    }

    @Override
    public void tick() {
        this.panel.tick();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);

        final Window window = this.minecraft.getWindow();
        final int guiScale = window.getGuiScale();
        final float scale = Ui.scale(window.getWidth(), window.getHeight());
        final int width = (int) (window.getWidth() / scale);
        final int height = (int) (window.getHeight() / scale);
        final MinecraftCanvas canvas = new MinecraftCanvas(this.minecraft, graphics, this.textures, scale, width, height);

        graphics.pose().pushMatrix();
        graphics.pose().scale(scale / guiScale);

        this.ui.begin(canvas, mouseX * guiScale, mouseY * guiScale);
        this.panel.render(this.ui);
        this.ui.end();

        graphics.pose().popMatrix();
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() != InputConstants.MOUSE_BUTTON_LEFT) return false;

        final int guiScale = this.minecraft.getWindow().getGuiScale();
        this.ui.click(event.x() * guiScale, event.y() * guiScale);
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        this.ui.scroll(vertical);
        return true;
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        if (!event.isAllowedChatCharacter()) return false;

        return this.ui.type(event.codepointAsString());
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (this.ui.press(this.key(event))) return true;

        return super.keyPressed(event);
    }

    @Override
    public void onClose() {
        this.minecraft.gui.setScreen(this.parent);
    }

    private Key key(KeyEvent event) {
        if (event.isEscape()) return Key.ESCAPE;
        if (event.isPaste()) return Key.PASTE;
        if (event.isCopy()) return Key.COPY;
        if (event.isCut()) return Key.CUT;

        return switch (event.key()) {
            case InputConstants.KEY_BACKSPACE -> event.hasControlDownWithQuirk() ? Key.DELETE_WORD : Key.BACKSPACE;
            case InputConstants.KEY_RETURN, InputConstants.KEY_NUMPADENTER -> Key.ENTER;
            default -> Key.OTHER;
        };
    }
}
