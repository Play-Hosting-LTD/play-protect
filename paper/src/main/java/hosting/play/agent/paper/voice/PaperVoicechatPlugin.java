package hosting.play.agent.paper.voice;

import de.maxhenkel.voicechat.api.BukkitVoicechatService;
import hosting.play.agent.voicechat.TunnelVoicechatPlugin;
import java.net.SocketAddress;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * Hooks Simple Voice Chat on Paper into the tunnel
 * @author santio
 */
public final class PaperVoicechatPlugin extends TunnelVoicechatPlugin {

    public static boolean register() {
        final @Nullable BukkitVoicechatService service = Bukkit.getServicesManager().load(BukkitVoicechatService.class);
        if (service == null) return false;

        service.registerPlugin(new PaperVoicechatPlugin());
        return true;
    }

    @Override
    protected @Nullable SocketAddress address(Object player) {
        if (!(player instanceof Player online)) return null;

        return online.getAddress();
    }
}
