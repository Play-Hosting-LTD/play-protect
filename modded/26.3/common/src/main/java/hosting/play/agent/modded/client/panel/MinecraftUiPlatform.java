package hosting.play.agent.modded.client.panel;

import hosting.play.agent.modded.ui.UiPlatform;
import lombok.RequiredArgsConstructor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;

/**
 * Gives the play.hosting interface access to Minecraft's translations and clipboard
 * @author santio
 */
@RequiredArgsConstructor
final class MinecraftUiPlatform implements UiPlatform {
    private final Minecraft minecraft;
    private final Runnable onClose;

    @Override
    public String translate(String key, Object... arguments) {
        return I18n.get(key, arguments);
    }

    @Override
    public String clipboard() {
        return this.minecraft.keyboardHandler.getClipboard();
    }

    @Override
    public void clipboard(String text) {
        this.minecraft.keyboardHandler.setClipboard(text);
    }

    @Override
    public void close() {
        this.onClose.run();
    }
}
