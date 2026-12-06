package hosting.play.agent.modded.voice;

import de.maxhenkel.voicechat.api.ForgeVoicechatPlugin;
import hosting.play.agent.voicechat.TunnelVoicechatPlugin;
import java.net.SocketAddress;
import net.minecraft.server.level.ServerPlayer;
import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * Hooks Simple Voice Chat into the tunnel
 * @author santio
 */
@ForgeVoicechatPlugin
public final class ModdedVoicechatPlugin extends TunnelVoicechatPlugin {

    @Override
    protected @Nullable SocketAddress address(Object player) {
        if (!(player instanceof ServerPlayer online)) return null;
        return online.connection.getRemoteAddress();
    }
}
