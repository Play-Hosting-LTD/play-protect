package hosting.play.agent.modded.tunnel;

import hosting.play.agent.platform.PlayerCount;
import io.netty.channel.Channel;
import java.nio.file.Path;
import java.util.concurrent.CompletionStage;
import org.checkerframework.checker.nullness.qual.Nullable;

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
     * @return the directory holding the {@code .play} folder
     */
    Path directory();

    /**
     * @return whether this is a dedicated server
     */
    boolean dedicated();

    /**
     * Sets the maximum player count on the server
     * @param limit the limit set on the play.hosting dashboard, or null to restore default behaviour
     */
    void maxPlayers(@Nullable Integer limit);

    /**
     * @return the players online
     */
    CompletionStage<PlayerCount> players();
}
