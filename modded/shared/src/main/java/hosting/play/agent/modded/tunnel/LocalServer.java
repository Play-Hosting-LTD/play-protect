package hosting.play.agent.modded.tunnel;

import io.netty.channel.Channel;
import java.nio.file.Path;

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
     * @return the channel the server accepts Java players on
     * @throws IllegalStateException if the server is not listening for Java players
     */
    Channel channel();

    /**
     * @return the directory the launcher started the game in, usually {@code .minecraft}
     */
    Path gameDirectory();
}
