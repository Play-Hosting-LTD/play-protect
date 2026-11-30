package hosting.play.agent.proxy;

import io.netty.channel.Channel;
import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * Finds the channel a proxy accepts Java players on
 * @author polar
 */
@FunctionalInterface
public interface ChannelLookup {

    /**
     * @return the listening channel, or null if the proxy is not listening yet
     * @throws ReflectiveOperationException if the proxy's network internals could not be found
     */
    @Nullable Channel find() throws ReflectiveOperationException;
}
