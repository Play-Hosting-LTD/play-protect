package hosting.play.agent.velocity;

import com.google.inject.Inject;
import com.velocitypowered.api.command.BrigadierCommand;
import com.velocitypowered.api.command.CommandManager;
import com.velocitypowered.api.command.CommandSource;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.proxy.ListenerBoundEvent;
import com.velocitypowered.api.event.proxy.ProxyInitializeEvent;
import com.velocitypowered.api.event.proxy.ProxyShutdownEvent;
import com.velocitypowered.api.network.ListenerType;
import com.velocitypowered.api.plugin.PluginContainer;
import com.velocitypowered.api.plugin.PluginDescription;
import com.velocitypowered.api.plugin.annotation.DataDirectory;
import com.velocitypowered.api.proxy.ProxyServer;
import com.velocitypowered.api.util.ProxyVersion;
import hosting.play.agent.command.CommandNode;
import hosting.play.agent.command.brigadier.AdventureSources;
import hosting.play.agent.command.brigadier.BrigadierCommands;
import hosting.play.agent.proxy.ProxyAgent;
import hosting.play.agent.velocity.network.VelocityServerChannel;
import java.nio.file.Path;
import org.checkerframework.checker.nullness.qual.Nullable;
import org.slf4j.Logger;

/**
 * Runs the play.hosting tunnel agent on a Velocity proxy
 * @author polar
 */
public final class PlayHostingAgent {
    private final ProxyServer proxy;
    private final Path dataDirectory;
    private final ProxyAgent agent;

    @Inject
    public PlayHostingAgent(ProxyServer proxy, Logger logger, @DataDirectory Path dataDirectory) {
        this.proxy = proxy;
        this.dataDirectory = dataDirectory;
        this.agent = new ProxyAgent(logger);
    }

    @Subscribe
    public void onInitialize(ProxyInitializeEvent event) {
        final @Nullable CommandNode command = this.agent.enable(this.dataDirectory, this.software());
        if (command == null) return;

        final BrigadierCommand brigadier = new BrigadierCommand(BrigadierCommands.create(
            command,
            AdventureSources.<CommandSource>of(source -> source, CommandSource::hasPermission)
        ));

        final CommandManager commands = this.proxy.getCommandManager();
        commands.register(commands.metaBuilder(brigadier).plugin(this).build(), brigadier);
    }

    @Subscribe
    public void onListenerBound(ListenerBoundEvent event) {
        if (event.getListenerType() != ListenerType.MINECRAFT) return;

        this.agent.listening(() -> VelocityServerChannel.find(this.proxy, event.getAddress()));
    }

    @Subscribe
    public void onShutdown(ProxyShutdownEvent event) {
        this.agent.disable();
    }

    private String software() {
        final ProxyVersion version = this.proxy.getVersion();
        final String agent = this.proxy.getPluginManager().fromInstance(this)
            .map(PluginContainer::getDescription)
            .flatMap(PluginDescription::getVersion)
            .orElse("unknown");

        return version.getName().toLowerCase() + "/" + version.getVersion() + " playhosting-agent/" + agent;
    }
}
