package hosting.play.agent.tunnel;

import hosting.play.agent.network.ServerConnectionInjector;
import hosting.play.agent.platform.AgentPlatform;
import hosting.play.agent.voice.VoiceChat;
import io.netty.channel.Channel;
import java.net.SocketAddress;
import lombok.Getter;
import lombok.experimental.Accessors;

/**
 * Hooks a tunnel agent into the network of the server it runs in
 * @author polar
 */
@Accessors(fluent = true)
public final class TunnelRuntime implements AutoCloseable {
    private final ServerConnectionInjector injector = new ServerConnectionInjector();

    @Getter private final TunnelAgent agent;

    /**
     * @param platform the server platform the agent runs on
     */
    public TunnelRuntime(AgentPlatform platform) {
        this.agent = new TunnelAgent(platform, this.injector);
    }

    /**
     * Hooks into the server's network and starts the agent, must be called once the server is listening
     * @param server the channel the server accepts Java players on
     * @return the loopback listener tunnelled players are accepted on
     */
    public Channel start(Channel server) throws ReflectiveOperationException {
        final Channel listener = this.injector.inject(server);

        VoiceChat.instance().attach(this);
        this.agent.start();

        return listener;
    }

    /**
     * @param address the remote address of a connection to the server
     * @return whether the connection is a player that joined through this tunnel
     */
    public boolean tunnelled(SocketAddress address) {
        return this.injector.tunnelled(address);
    }

    /**
     * Disconnects the agent and unhooks from the server's network
     */
    @Override
    public void close() {
        VoiceChat.instance().detach(this);

        this.agent.shutdown();
        this.injector.close();
    }
}
