package hosting.play.agent.paper;

import hosting.play.agent.paper.bedrock.GeyserBedrock;
import hosting.play.agent.platform.AgentPlatform;
import hosting.play.agent.platform.AgentStorage;
import hosting.play.agent.platform.BedrockTarget;
import hosting.play.agent.platform.LocalBackend;
import hosting.play.agent.protocol.message.Status;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.gson.GsonComponentSerializer;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Server;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.CachedServerIcon;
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
    @Getter private final AgentStorage storage;
    @Getter private final LocalBackend javaBackend;

    @Override
    public String software() {
        final String server = Bukkit.getName().toLowerCase() + "/" + Bukkit.getMinecraftVersion();
        return server + " playhosting-agent/" + this.plugin.getPluginMeta().getVersion();
    }

    @Override
    public int javaPort() {
        return Bukkit.getPort();
    }

    @Override
    public Logger logger() {
        return this.plugin.getSLF4JLogger();
    }

    @Override
    public @Nullable BedrockTarget bedrock() {
        final @Nullable InetSocketAddress address = this.bedrockAddress();
        if (address == null) return null;

        return new BedrockTarget(address, this.storage.bedrockProxyProtocol());
    }

    private @Nullable InetSocketAddress bedrockAddress() {
        final int port = this.storage.bedrockPort();
        if (port > 0) return new InetSocketAddress(InetAddress.getLoopbackAddress(), port);

        if (!Bukkit.getPluginManager().isPluginEnabled(GeyserBedrock.PLUGIN)) return null;

        return GeyserBedrock.address();
    }

    private Status.Bedrock bedrockStatus() {
        final boolean proxyProtocol = this.storage.bedrockProxyProtocol();
        final int port = this.storage.bedrockPort();
        if (port > 0) return new Status.Bedrock(Status.Bedrock.State.READY, null, port, proxyProtocol);

        final @Nullable Plugin geyser = Bukkit.getPluginManager().getPlugin(GeyserBedrock.PLUGIN);
        if (geyser == null) return new Status.Bedrock(Status.Bedrock.State.MISSING, null, null, proxyProtocol);

        final String software = geyser.getName() + "/" + geyser.getPluginMeta().getVersion();
        if (!geyser.isEnabled()) return new Status.Bedrock(Status.Bedrock.State.DISABLED, software, null, proxyProtocol);

        final @Nullable InetSocketAddress address = GeyserBedrock.address();
        if (address == null) return new Status.Bedrock(Status.Bedrock.State.STARTING, software, null, proxyProtocol);

        return new Status.Bedrock(Status.Bedrock.State.READY, software, address.getPort(), proxyProtocol);
    }

    /**
     * Captures the current server list status, must be called from the global region
     * @return the current status of the server
     */
    @SuppressWarnings("deprecation")
    public Status status() {
        final Server server = this.plugin.getServer();
        final Component motd = server.motd();
        final @Nullable CachedServerIcon icon = server.getServerIcon();

        final Status.Version version = new Status.Version(
            server.getName() + " " + server.getMinecraftVersion(),
            Bukkit.getUnsafe().getProtocolVersion()
        );

        return new Status(
            server.getOnlinePlayers().size(),
            server.getMaxPlayers(),
            PlainTextComponentSerializer.plainText().serialize(motd),
            GsonComponentSerializer.gson().serializeToTree(motd),
            version,
            icon == null ? null : icon.getData(),
            this.bedrockStatus()
        );
    }
}
