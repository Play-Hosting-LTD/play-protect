package hosting.play.agent.paper;

import hosting.play.agent.platform.AgentPlatform;
import hosting.play.agent.platform.AgentStorage;
import hosting.play.agent.platform.LocalBackend;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;
import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;
import org.slf4j.Logger;

/**
 * Exposes the Paper server to the tunnel agent
 * @author santio
 */
@Accessors(fluent = true)
@RequiredArgsConstructor
public final class PaperPlatform implements AgentPlatform {
    private final JavaPlugin plugin;
    @Getter private final AgentStorage storage;
    @Getter private final LocalBackend javaBackend;

    @Override
    public String software() {
        final String server = Bukkit.getName().toLowerCase() + "/" + Bukkit.getMinecraftVersion();
        return server + " playhosting-agent/" + this.plugin.getPluginMeta().getVersion();
    }

    @Override
    public Logger logger() {
        return this.plugin.getSLF4JLogger();
    }

    @Override
    public int tunnelTtl() {
        return 72;
    }

    @Override
    public boolean replacesInvalidTunnel() {
        return false;
    }
}
