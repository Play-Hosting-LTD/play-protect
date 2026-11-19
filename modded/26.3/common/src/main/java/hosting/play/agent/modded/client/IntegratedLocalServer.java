package hosting.play.agent.modded.client;

import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import hosting.play.agent.modded.PlayHostingMod;
import hosting.play.agent.modded.mixin.ServerConnectionListenerAccessor;
import hosting.play.agent.modded.tunnel.LocalServer;
import hosting.play.agent.protocol.message.Status;
import io.netty.channel.Channel;
import io.netty.channel.ChannelFuture;
import io.netty.channel.socket.ServerSocketChannel;
import java.util.Base64;
import java.util.List;
import lombok.RequiredArgsConstructor;
import net.minecraft.SharedConstants;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.protocol.status.ServerStatus;
import net.minecraft.server.network.ServerConnectionListener;
import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * Exposes the singleplayer world, opened to LAN, as the server players are tunneled to
 * @author santio
 */
@RequiredArgsConstructor
public final class IntegratedLocalServer implements LocalServer {
    private static final String FAVICON_PREFIX = "data:image/png;base64,";
    private static final Status.Bedrock NO_BEDROCK = new Status.Bedrock(Status.Bedrock.State.MISSING, null, null, false);

    private final IntegratedServer server;

    @Override
    public String software() {
        return "minecraft/" + SharedConstants.getCurrentVersion().name() + " playhosting-mod/" + PlayHostingMod.VERSION;
    }

    @Override
    public int port() {
        return this.server.getPort();
    }

    @Override
    public Channel channel() {
        final ServerConnectionListener listener = this.server.getConnection();
        final List<ChannelFuture> channels = ((ServerConnectionListenerAccessor) listener).playhosting$channels();

        for (final ChannelFuture future : List.copyOf(channels)) {
            if (future.channel() instanceof ServerSocketChannel channel) return channel;
        }

        throw new IllegalStateException("the world is not open to LAN");
    }

    @Override
    public Status status() {
        final ServerStatus status = this.server.getStatus();
        final Component description = status.description();

        final int online = status.players().map(ServerStatus.Players::online).orElse(this.server.getPlayerCount());
        final int max = status.players().map(ServerStatus.Players::max).orElse(this.server.getMaxPlayers());

        final Status.@Nullable Version version = status.version()
            .map(current -> new Status.Version(current.name(), current.protocol()))
            .orElse(null);

        final @Nullable String favicon = status.favicon()
            .map(icon -> FAVICON_PREFIX + Base64.getEncoder().encodeToString(icon.iconBytes()))
            .orElse(null);

        return new Status(online, max, description.getString(), this.toJson(description), version, favicon, NO_BEDROCK);
    }

    private @Nullable JsonElement toJson(Component component) {
        return ComponentSerialization.CODEC
            .encodeStart(this.server.registryAccess().createSerializationContext(JsonOps.INSTANCE), component)
            .result()
            .orElse(null);
    }
}
