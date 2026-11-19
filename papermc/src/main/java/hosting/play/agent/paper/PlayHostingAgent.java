package hosting.play.agent.paper;

import hosting.play.agent.network.ServerConnectionInjector;
import hosting.play.agent.paper.command.TunnelCommand;
import hosting.play.agent.paper.network.PaperServerChannel;
import hosting.play.agent.tunnel.TunnelAgent;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import org.bukkit.plugin.java.JavaPlugin;
import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * Runs the play.hosting tunnel agent on a Paper server
 * @author santio
 */
public final class PlayHostingAgent extends JavaPlugin {
    private static final long STATUS_INTERVAL_TICKS = 40;

    private @Nullable ServerConnectionInjector injector;
    private @Nullable TunnelAgent agent;

    @Override
    public void onEnable() {
        this.saveDefaultConfig();

        final ServerConnectionInjector injector = new ServerConnectionInjector();
        final PaperPlatform platform = new PaperPlatform(this, new PaperStorage(this), injector);
        final TunnelAgent agent = new TunnelAgent(platform);

        this.injector = injector;
        this.agent = agent;

        this.getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, commands -> {
            commands.registrar().register("tunnel", "Shows the status of the play.hosting tunnel", new TunnelCommand(agent));
        });

        this.getServer().getGlobalRegionScheduler().run(this, task -> this.start(injector, agent, platform));
    }

    @Override
    public void onDisable() {
        if (this.agent != null) this.agent.shutdown();
        if (this.injector != null) this.injector.close();

        this.agent = null;
        this.injector = null;
    }

    private void start(ServerConnectionInjector injector, TunnelAgent agent, PaperPlatform platform) {
        try {
            injector.inject(PaperServerChannel.find());
        } catch (ReflectiveOperationException | RuntimeException error) {
            this.getSLF4JLogger().error("Failed to hook into the server network, the tunnel is disabled", error);
            return;
        }

        agent.updateStatus(platform.status());
        agent.start();

        this.getServer().getGlobalRegionScheduler().runAtFixedRate(
            this,
            task -> agent.updateStatus(platform.status()),
            STATUS_INTERVAL_TICKS,
            STATUS_INTERVAL_TICKS
        );
    }
}
