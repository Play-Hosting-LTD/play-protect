package hosting.play.agent.modded.mixin;

import io.netty.channel.ChannelFuture;
import java.util.List;
import net.minecraft.server.network.ServerConnectionListener;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Exposes the channels a server listens for players on
 * @author santio
 */
@Mixin(ServerConnectionListener.class)
public interface ServerConnectionListenerAccessor {

    @Accessor("channels")
    List<ChannelFuture> playhosting$channels();
}
