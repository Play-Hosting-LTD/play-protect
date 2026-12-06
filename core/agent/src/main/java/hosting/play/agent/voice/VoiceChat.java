package hosting.play.agent.voice;

import hosting.play.agent.tunnel.TunnelRuntime;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import lombok.Getter;
import lombok.experimental.Accessors;
import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * Tracks the voice chat server running next to the agent
 * @author santio
 */
@Accessors(fluent = true)
public final class VoiceChat {
    @Getter private static final VoiceChat instance = new VoiceChat();
    private VoiceChat() {}

    public static final int PUBLIC_PORT = 24454;

    private final Set<TunnelRuntime> runtimes = ConcurrentHashMap.newKeySet();
    private volatile @Nullable InetSocketAddress server;

    /**
     * @return the address the local voice chat server receives datagrams on, or null if none is running
     */
    public @Nullable InetSocketAddress server() {
        return this.server;
    }

    /**
     * Called once the voice chat server is listening
     * @param server the address the agent can reach the voice chat server on
     */
    public void started(InetSocketAddress server) {
        this.server = server;
    }

    /**
     * Called once the voice chat server stopped listening, ignored if another server started since
     * @param server the address the stopped server was reachable on
     */
    public void stopped(InetSocketAddress server) {
        if (server.equals(this.server)) this.server = null;
    }

    /**
     * Starts tracking the players joining through a tunnel
     * @param runtime the runtime of the tunnel
     */
    public void attach(TunnelRuntime runtime) {
        this.runtimes.add(runtime);
    }

    /**
     * Stops tracking the players joining through a tunnel
     * @param runtime the runtime of the tunnel
     */
    public void detach(TunnelRuntime runtime) {
        this.runtimes.remove(runtime);
    }

    /**
     * Finds the voice host a player should send voice traffic to, keeping the address of the server hidden
     * @param player the address the player is connected from, as reported by the server
     * @return the voice host as {@code host:port} or just a port, or null if the player did not join through a tunnel
     */
    public @Nullable String voiceHost(@Nullable SocketAddress player) {
        if (player == null) return null;

        for (final TunnelRuntime runtime : this.runtimes) {
            if (!runtime.tunnelled(player)) continue;

            final @Nullable String hostname = runtime.agent().hostname();
            if (hostname == null) return String.valueOf(PUBLIC_PORT);

            return hostname + ":" + PUBLIC_PORT;
        }

        return null;
    }
}
