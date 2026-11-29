package hosting.play.agent.modded.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import hosting.play.agent.modded.PlayHostingMod;
import hosting.play.agent.modded.client.host.IntegratedWorldHost;
import hosting.play.agent.modded.client.screen.HostPanelScreen;
import hosting.play.agent.modded.client.tunnel.LanTunnel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.SpriteIconButton;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.checkerframework.checker.nullness.qual.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Adds the play.hosting icon button to the row of icon buttons on the pause menu, opening the play.hosting panel and
 * starting to share the world when clicked
 * @author santio
 */
@Mixin(PauseScreen.class)
public abstract class PauseScreenMixin {
    @Unique
    private static final Identifier PLAYHOSTING_SPRITE = Identifier.fromNamespaceAndPath(PlayHostingMod.MOD_ID, "pause_menu/playhosting");

    @Unique
    private static final Component PLAYHOSTING_LABEL = Component.translatable("playhosting.pause_menu.invite");

    @Inject(
        method = "createPauseMenu",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/layouts/GridLayout;arrangeElements()V")
    )
    private void playhosting$addIconButton(CallbackInfo ci, @Local LinearLayout iconButtonRow) {
        final SpriteIconButton button = SpriteIconButton.builder(PLAYHOSTING_LABEL, this::playhosting$onPress, true)
            .width(20)
            .sprite(PLAYHOSTING_SPRITE, 15, 15)
            .withTootip()
            .build();

        button.active = Minecraft.getInstance().hasSingleplayerServer();
        iconButtonRow.addChild(button);
    }

    @Unique
    private void playhosting$onPress(Button button) {
        final Minecraft minecraft = Minecraft.getInstance();
        final @Nullable IntegratedServer server = minecraft.getSingleplayerServer();
        if (server == null) return;

        minecraft.gui.setScreen(new HostPanelScreen((PauseScreen) (Object) this, new IntegratedWorldHost(minecraft, server)));
        LanTunnel.instance().start();
    }
}
