package hosting.play.agent.paper.bedrock;

import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.UnknownHostException;
import lombok.experimental.UtilityClass;
import org.checkerframework.checker.nullness.qual.Nullable;
import org.geysermc.geyser.api.GeyserApi;
import org.geysermc.geyser.api.network.BedrockListener;

/**
 * Reads the Bedrock listener of Geyser, only load this class once Geyser is known to be enabled
 * @author santio
 */
@UtilityClass
public class GeyserBedrock {
    public static final String PLUGIN = "Geyser-Spigot";

    /**
     * @return the local address of the Geyser Bedrock listener, or null if Geyser has not started it yet
     */
    public static @Nullable InetSocketAddress address() {
        final @Nullable BedrockListener listener = listener();
        if (listener == null || listener.port() <= 0) return null;

        try {
            final InetAddress bound = InetAddress.getByName(listener.address());
            final InetAddress host = bound.isAnyLocalAddress() ? InetAddress.getLoopbackAddress() : bound;

            return new InetSocketAddress(host, listener.port());
        } catch (UnknownHostException error) {
            return null;
        }
    }

    private static @Nullable BedrockListener listener() {
        try {
            return GeyserApi.api().bedrockListener();
        } catch (RuntimeException error) {
            return null;
        }
    }
}
