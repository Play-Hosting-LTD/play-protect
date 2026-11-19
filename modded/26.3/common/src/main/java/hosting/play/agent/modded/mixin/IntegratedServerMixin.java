package hosting.play.agent.modded.mixin;

import hosting.play.agent.modded.client.LanTunnel;
import net.minecraft.client.server.IntegratedServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Closes the play.hosting tunnel once the singleplayer world stops accepting other players
 * @author santio
 */
@Mixin(IntegratedServer.class)
public abstract class IntegratedServerMixin {

    @Inject(method = "stopServer", at = @At("HEAD"))
    private void playhosting$closeTunnelOnStop(CallbackInfo ci) {
        LanTunnel.instance().stop();
    }

    @Inject(method = "unpublishServer", at = @At("RETURN"))
    private void playhosting$closeTunnelOnUnpublish(CallbackInfoReturnable<Boolean> cir) {
        LanTunnel.instance().stop();
    }
}
