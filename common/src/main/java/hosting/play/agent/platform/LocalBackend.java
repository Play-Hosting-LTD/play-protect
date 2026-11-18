package hosting.play.agent.platform;

import io.netty.channel.ChannelFuture;
import io.netty.channel.ChannelHandler;
import java.net.InetSocketAddress;

/**
 * Connects player streams to a service running next to the agent
 * @author santio
 */
public interface LocalBackend {

    /**
     * Opens a connection to the local service on behalf of a player
     * @param client the real address of the player, which the service should see
     * @param handler the handler to install on the opened channel
     * @return a future completing once the connection is established
     */
    ChannelFuture connect(InetSocketAddress client, ChannelHandler handler);
}
