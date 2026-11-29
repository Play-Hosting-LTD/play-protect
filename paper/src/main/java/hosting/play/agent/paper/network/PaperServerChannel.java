package hosting.play.agent.paper.network;

import io.netty.channel.Channel;
import io.netty.channel.ChannelFuture;
import java.lang.reflect.Field;
import java.util.List;
import lombok.experimental.UtilityClass;
import org.bukkit.Bukkit;

/**
 * Looks up the channel the Paper server accepts Java players on
 * @author santio
 */
@UtilityClass
public class PaperServerChannel {

    /**
     * Finds the listening channel through the server's network internals, must be called after the server started
     * listening
     * @return the channel the server accepts Java players on
     * @throws ReflectiveOperationException if the server's network internals could not be found
     */
    public static Channel find() throws ReflectiveOperationException {
        final Object craftServer = Bukkit.getServer();
        final Object minecraftServer = craftServer.getClass().getMethod("getServer").invoke(craftServer);
        final Object listener = minecraftServer.getClass().getMethod("getConnection").invoke(minecraftServer);

        for (final Field field : listener.getClass().getDeclaredFields()) {
            if (!List.class.isAssignableFrom(field.getType())) continue;

            field.setAccessible(true);

            final List<?> values = (List<?>) field.get(listener);
            for (final Object value : List.copyOf(values)) {
                if (value instanceof ChannelFuture future) return future.channel();
            }
        }

        throw new ReflectiveOperationException("failed to find the server channel, is the server listening?");
    }
}
