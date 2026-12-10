package hosting.play.agent.modded.mixin;

import hosting.play.agent.modded.host.JoinTracker;
import net.minecraft.network.Connection;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.players.PlayerList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Records when players join and leave so the play.hosting panel can show how long they have been online
 * @author santio
 */
@Mixin(PlayerList.class)
public abstract class PlayerListMixin {

    @Inject(method = "placeNewPlayer", at = @At("TAIL"))
    private void playhosting$recordJoin(Connection connection, ServerPlayer player, CommonListenerCookie cookie, CallbackInfo ci) {
        JoinTracker.instance().join(player.getUUID());
    }

    @Inject(method = "remove", at = @At("HEAD"))
    private void playhosting$recordLeave(ServerPlayer player, CallbackInfo ci) {
        JoinTracker.instance().leave(player.getUUID());
    }
}
