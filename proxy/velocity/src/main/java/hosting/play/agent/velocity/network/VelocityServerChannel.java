package hosting.play.agent.velocity.network;

import com.google.common.collect.Multimap;
import com.velocitypowered.api.network.ListenerType;
import com.velocitypowered.api.proxy.ProxyServer;
import io.netty.channel.Channel;
import java.lang.reflect.Field;
import java.net.InetSocketAddress;
import java.util.List;
import lombok.experimental.UtilityClass;

/**
 * Looks up the channel the Velocity proxy accepts Java players on
 * @author polar
 */
@UtilityClass
public class VelocityServerChannel {

    /**
     * Finds the listening channel through the proxy's network internals, must be called after the proxy started
     * listening
     * @param proxy the proxy
     * @param address the address the listener was bound to
     * @return the channel the proxy accepts Java players on
     * @throws ReflectiveOperationException if the proxy's network internals could not be found
     */
    @SuppressWarnings("unchecked")
    public static Channel find(ProxyServer proxy, InetSocketAddress address) throws ReflectiveOperationException {
        final Object connections = field(proxy, "cm");
        final Multimap<InetSocketAddress, ?> endpoints = (Multimap<InetSocketAddress, ?>) field(connections, "endpoints");

        for (final Object endpoint : List.copyOf(endpoints.get(address))) {
            if (endpoint.getClass().getMethod("getType").invoke(endpoint) != ListenerType.MINECRAFT) continue;

            return (Channel) endpoint.getClass().getMethod("getChannel").invoke(endpoint);
        }

        throw new ReflectiveOperationException("failed to find the proxy channel, is the proxy listening?");
    }

    private static Object field(Object owner, String name) throws ReflectiveOperationException {
        final Field field = owner.getClass().getDeclaredField(name);
        field.setAccessible(true);

        return field.get(owner);
    }
}
