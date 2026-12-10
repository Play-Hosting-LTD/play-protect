package hosting.play.agent.modded.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import hosting.play.agent.modded.PlayHostingMod;
import hosting.play.agent.modded.client.host.IntegratedWorldHost;
import hosting.play.agent.modded.client.screen.HostPanelScreen;
import hosting.play.agent.modded.client.tunnel.LanTunnel;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.SpriteIconButton;
import net.minecraft.client.gui.layouts.GridLayout;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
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
 * Adds the play.hosting icon button to the pause menu
 * @author santio
 */
@Mixin(PauseScreen.class)
public abstract class PauseScreenMixin extends Screen {
    @Unique
    private static final Identifier PLAYHOSTING_SPRITE = Identifier.fromNamespaceAndPath(PlayHostingMod.MOD_ID, "pause_menu/playhosting");

    @Unique
    private static final Component PLAYHOSTING_LABEL = Component.translatable("playhosting.pause_menu.invite");

    @Unique
    private static final int PLAYHOSTING_SPACING = 4;

    protected PauseScreenMixin(Component title) {
        super(title);
    }

    @Inject(method = "createPauseMenu", at = @At("TAIL"))
    private void playhosting$addIconButton(CallbackInfo ci, @Local GridLayout grid) {
        final List<AbstractWidget> widgets = new ArrayList<>();
        grid.visitWidgets(widgets::add);
        if (widgets.isEmpty()) return;

        final AbstractWidget returnToGame = widgets.getFirst();
        final SpriteIconButton button = SpriteIconButton.builder(PLAYHOSTING_LABEL, this::playhosting$onPress, true)
            .width(20)
            .sprite(PLAYHOSTING_SPRITE, 15, 15)
            .withTootip()
            .build();

        button.setPosition(returnToGame.getRight() + PLAYHOSTING_SPACING, returnToGame.getY());
        button.active = Minecraft.getInstance().hasSingleplayerServer();
        this.addRenderableWidget(button);
    }

    @Unique
    private void playhosting$onPress(Button button) {
        final Minecraft minecraft = Minecraft.getInstance();
        final @Nullable IntegratedServer server = minecraft.getSingleplayerServer();
        if (server == null) return;

        minecraft.setScreen(new HostPanelScreen((PauseScreen) (Object) this, new IntegratedWorldHost(minecraft, server)));
        LanTunnel.instance().start();
    }
}
