package hosting.play.agent.modded.mixin;

import hosting.play.agent.modded.client.host.FlightControl;
import hosting.play.agent.modded.client.tunnel.LanTunnel;
import hosting.play.agent.modded.server.MaxPlayersOverride;
import net.minecraft.client.server.IntegratedServer;
import org.checkerframework.checker.nullness.qual.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Closes the play.hosting tunnel once the singleplayer world stops accepting other players, and lets the host decide
 * whether players are kicked for flying
 * @author santio
 */
@Mixin(IntegratedServer.class)
public abstract class IntegratedServerMixin implements FlightControl {
    @Unique
    private volatile boolean playhosting$flightAllowed = true;

    @Inject(method = "stopServer", at = @At("HEAD"))
    private void playhosting$closeTunnelOnStop(CallbackInfo ci) {
        LanTunnel.instance().stop();
    }

    @Inject(method = "unpublishServer", at = @At("RETURN"))
    private void playhosting$closeTunnelOnUnpublish(CallbackInfoReturnable<Boolean> cir) {
        LanTunnel.instance().stop();
    }

    /**
     * Vanilla caps worlds opened to LAN at 8 players, so we override it
     */
    @Inject(method = "getMaxPlayers", at = @At("HEAD"), cancellable = true)
    private void playhosting$maxPlayers(CallbackInfoReturnable<Integer> cir) {
        final @Nullable Integer limit = ((MaxPlayersOverride) this).playhosting$maxPlayers();
        if (limit != null) cir.setReturnValue(limit);
    }

    @Override
    public boolean playhosting$flightAllowed() {
        return this.playhosting$flightAllowed;
    }

    @Override
    public void playhosting$flightAllowed(boolean allowed) {
        this.playhosting$flightAllowed = allowed;
    }
}
