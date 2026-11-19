package hosting.play.agent.modded.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import hosting.play.agent.modded.PlayHostingMod;
import hosting.play.agent.modded.client.LanTunnel;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.SpriteIconButton;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.checkerframework.checker.nullness.qual.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Adds the play.hosting icon button to the row of icon buttons on the pause menu
 * @author santio
 */
@Mixin(PauseScreen.class)
public abstract class PauseScreenMixin {
    @Unique
    private static final Identifier PLAYHOSTING_SPRITE = Identifier.fromNamespaceAndPath(PlayHostingMod.MOD_ID, "pause_menu/playhosting");

    @Unique
    private static final Component PLAYHOSTING_LABEL = Component.translatable("playhosting.pause_menu.invite");

    @Unique
    private @Nullable SpriteIconButton playhosting$button;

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

        button.active = LanTunnel.instance().canStart();
        iconButtonRow.addChild(button);

        this.playhosting$button = button;
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void playhosting$updateButton(CallbackInfo ci) {
        final @Nullable SpriteIconButton button = this.playhosting$button;
        if (button == null) return;

        button.active = LanTunnel.instance().canStart();
    }

    @Unique
    private void playhosting$onPress(Button button) {
        button.active = false;
        LanTunnel.instance().start();
    }
}
