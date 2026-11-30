package hosting.play.agent.paper.network;

import io.netty.channel.Channel;
import io.netty.channel.ChannelFuture;
import java.lang.reflect.Field;
import java.util.List;
import lombok.experimental.UtilityClass;
import org.bukkit.Bukkit;

/**
 * Looks up the channels the Paper server accepts Java players on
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
        return List.copyOf(channels()).getFirst().channel();
    }

    /**
     * Lists a listener alongside the server's own, so plugins hook into it too
     * @param listener the listener to list
     * @return the entry to unregister it with
     */
    public static ChannelFuture register(Channel listener) throws ReflectiveOperationException {
        final ChannelFuture entry = listener.newSucceededFuture();
        channels().add(entry);

        return entry;
    }

    /**
     * @param entry the entry returned by {@link #register(Channel)}
     */
    public static void unregister(ChannelFuture entry) throws ReflectiveOperationException {
        channels().remove(entry);
    }

    @SuppressWarnings("unchecked")
    private static List<ChannelFuture> channels() throws ReflectiveOperationException {
        final Object craftServer = Bukkit.getServer();
        final Object minecraftServer = craftServer.getClass().getMethod("getServer").invoke(craftServer);
        final Object listener = minecraftServer.getClass().getMethod("getConnection").invoke(minecraftServer);

        for (final Field field : listener.getClass().getDeclaredFields()) {
            if (!List.class.isAssignableFrom(field.getType())) continue;

            field.setAccessible(true);

            final List<?> values = (List<?>) field.get(listener);
            for (final Object value : List.copyOf(values)) {
                if (value instanceof ChannelFuture) return (List<ChannelFuture>) values;
            }
        }

        throw new ReflectiveOperationException("failed to find the server channel, is the server listening?");
    }
}
