package hosting.play.agent.modded.mixin;

import hosting.play.agent.modded.server.DedicatedTunnel;
import hosting.play.agent.modded.server.MaxPlayersOverride;
import net.minecraft.server.dedicated.DedicatedServer;
import org.checkerframework.checker.nullness.qual.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Runs the play.hosting tunnel alongside a dedicated server
 * @author santio
 */
@Mixin(DedicatedServer.class)
public abstract class DedicatedServerMixin {

    @Inject(method = "initServer", at = @At("RETURN"))
    private void playhosting$startTunnel(CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ()) return;

        DedicatedTunnel.instance().start((DedicatedServer) (Object) this);
    }

    @Inject(method = "stopServer", at = @At("HEAD"))
    private void playhosting$stopTunnel(CallbackInfo ci) {
        DedicatedTunnel.instance().stop();
    }

    @Inject(method = "getMaxPlayers", at = @At("HEAD"), cancellable = true)
    private void playhosting$maxPlayers(CallbackInfoReturnable<Integer> cir) {
        final @Nullable Integer limit = ((MaxPlayersOverride) this).playhosting$maxPlayers();
        if (limit != null) cir.setReturnValue(limit);
    }
}
