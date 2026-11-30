package hosting.play.agent.proxy;

import hosting.play.agent.command.CommandNode;
import hosting.play.agent.command.tunnel.TunnelCommand;
import hosting.play.agent.tunnel.TunnelRuntime;
import io.netty.channel.Channel;
import java.io.IOException;
import java.nio.file.Path;
import org.checkerframework.checker.nullness.qual.Nullable;
import org.slf4j.Logger;

/**
 * Runs the play.hosting tunnel agent on a proxy, shared by every proxy platform
 * @author polar
 */
public final class ProxyAgent {
    private final Logger logger;

    private @Nullable TunnelRuntime runtime;
    private boolean started;

    public ProxyAgent(Logger logger) {
        this.logger = logger;
    }

    /**
     * Loads the config and creates the agent, without connecting yet
     * @param dataDirectory the plugin's data directory
     * @param software free text describing the proxy and agent
     * @return the /tunnel command, or null if the agent could not be created
     */
    public synchronized @Nullable CommandNode enable(Path dataDirectory, String software) {
        final YamlStorage storage;
        try {
            storage = YamlStorage.load(dataDirectory);
        } catch (IOException | RuntimeException error) {
            this.logger.error("Failed to load the config, the tunnel is disabled", error);
            return null;
        }

        final TunnelRuntime runtime = new TunnelRuntime(new ProxyPlatform(software, this.logger, storage));
        this.runtime = runtime;

        return TunnelCommand.create(runtime.agent());
    }

    /**
     * Hooks into the proxy network and starts the agent, once the proxy is listening
     * @param lookup finds the channel the proxy accepts Java players on
     * @return whether the agent no longer waits for the proxy to listen
     */
    public synchronized boolean listening(ChannelLookup lookup) {
        if (this.runtime == null || this.started) return true;

        try {
            final @Nullable Channel channel = lookup.find();
            if (channel == null) return false;

            this.started = true;
            this.runtime.start(channel);
        } catch (ReflectiveOperationException | RuntimeException error) {
            this.started = true;
            this.logger.error("Failed to hook into the proxy network, the tunnel is disabled", error);
        }

        return true;
    }

    /**
     * Disconnects the agent and unhooks from the proxy network
     */
    public synchronized void disable() {
        if (this.runtime != null) this.runtime.close();
        this.runtime = null;
    }
}
