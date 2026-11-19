package hosting.play.agent.modded.tunnel;

import hosting.play.agent.protocol.message.Status;
import io.netty.channel.Channel;

/**
 * The Minecraft server running inside the game that players are tunneled to, implemented for each Minecraft version
 * @author santio
 */
public interface LocalServer {

    /**
     * @return free text describing the game and mod, for example {@code minecraft/26.3 playhosting-mod/1.0.0}
     */
    String software();

    /**
     * @return the port the server accepts Java players on
     */
    int port();

    /**
     * @return the channel the server accepts Java players on
     * @throws IllegalStateException if the server is not listening for Java players
     */
    Channel channel();

    /**
     * Captures the current server list status, called off the game threads
     * @return the current status of the server
     */
    Status status();
}
