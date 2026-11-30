package hosting.play.agent.bungeecord.network;

import io.netty.channel.Channel;
import io.netty.channel.ServerChannel;
import java.lang.reflect.Field;
import java.util.Collection;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.md_5.bungee.api.ProxyServer;
import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * Looks up the channel the BungeeCord proxy accepts Java players on
 * @author polar
 */
@UtilityClass
public class BungeeServerChannel {

    /**
     * Finds the listening channel through the proxy's network internals
     * @return the channel the proxy accepts Java players on, or null if it is not listening yet
     * @throws ReflectiveOperationException if the proxy's network internals could not be found
     */
    public static @Nullable Channel find() throws ReflectiveOperationException {
        final Object proxy = ProxyServer.getInstance();
        final Field field = proxy.getClass().getDeclaredField("listeners");
        field.setAccessible(true);

        for (final Object listener : List.copyOf((Collection<?>) field.get(proxy))) {
            if (listener instanceof ServerChannel channel) return channel;
        }

        return null;
    }
}
