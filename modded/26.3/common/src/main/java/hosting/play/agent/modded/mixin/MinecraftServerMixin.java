package hosting.play.agent.modded.mixin;

import hosting.play.agent.modded.client.host.FlightControl;
import hosting.play.agent.modded.server.MaxPlayersOverride;
import net.minecraft.server.MinecraftServer;
import org.checkerframework.checker.nullness.qual.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Holds the player limit set on the play.hosting dashboard
 * @author santio
 */
@Mixin(MinecraftServer.class)
public abstract class MinecraftServerMixin implements MaxPlayersOverride {
    @Unique
    private volatile @Nullable Integer playhosting$maxPlayers;

    @Inject(method = "allowFlight", at = @At("HEAD"), cancellable = true)
    private void playhosting$allowFlight(CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof FlightControl control) cir.setReturnValue(control.playhosting$flightAllowed());
    }

    @Override
    public @Nullable Integer playhosting$maxPlayers() {
        return this.playhosting$maxPlayers;
    }

    @Override
    public void playhosting$maxPlayers(@Nullable Integer limit) {
        this.playhosting$maxPlayers = limit;
    }
}
