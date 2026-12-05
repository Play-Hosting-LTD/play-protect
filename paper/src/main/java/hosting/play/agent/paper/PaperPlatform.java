package hosting.play.agent.paper;

import hosting.play.agent.platform.AgentPlatform;
import hosting.play.agent.platform.AgentStorage;
import hosting.play.agent.platform.PlayerCount;
import hosting.play.agent.platform.PlayerLimit;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.checkerframework.checker.nullness.qual.Nullable;
import org.slf4j.Logger;

/**
 * Exposes the Paper server to the tunnel agent
 * @author santio
 */
@Accessors(fluent = true)
@RequiredArgsConstructor
public final class PaperPlatform implements AgentPlatform {
    private final JavaPlugin plugin;
    private final PlayerLimit limit;
    @Getter private final AgentStorage storage;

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

    @Override
    public void maxPlayers(@Nullable Integer limit) {
        this.limit.set(limit);
    }

    @Override
    public CompletionStage<PlayerCount> players() {
        final CompletableFuture<PlayerCount> count = new CompletableFuture<>();

        Bukkit.getGlobalRegionScheduler().run(this.plugin, task -> {
            final PlayerCount online = PlayerCount.of(Bukkit.getOnlinePlayers().stream().map(Player::getUniqueId).toList());
            count.complete(online);
        });

        return count;
    }
}
