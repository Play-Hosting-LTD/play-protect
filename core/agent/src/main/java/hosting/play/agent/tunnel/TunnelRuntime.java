package hosting.play.agent.tunnel;

import hosting.play.agent.network.ServerConnectionInjector;
import hosting.play.agent.platform.AgentPlatform;
import io.netty.channel.Channel;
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
        this.agent.start();

        return listener;
    }

    /**
     * Disconnects the agent and unhooks from the server's network
     */
    @Override
    public void close() {
        this.agent.shutdown();
        this.injector.close();
    }
}
