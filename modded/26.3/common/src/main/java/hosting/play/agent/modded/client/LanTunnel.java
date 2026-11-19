package hosting.play.agent.modded.client;

import hosting.play.agent.api.SunException;
import hosting.play.agent.api.TunnelInfo;
import hosting.play.agent.modded.tunnel.TunnelSession;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicReference;
import lombok.Getter;
import lombok.experimental.Accessors;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.HttpUtil;
import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * Shares the singleplayer world through a play.hosting tunnel, opening it to LAN first if needed
 * @author santio
 */
@Accessors(fluent = true)
public final class LanTunnel {
    @Getter private static final LanTunnel instance = new LanTunnel();
    private LanTunnel() {}

    private static final String UNKNOWN_REASON = "unknown error";

    private final AtomicReference<@Nullable CompletableFuture<TunnelSession>> session = new AtomicReference<>();

    /**
     * @return whether a singleplayer world is open and not being shared through a tunnel
     */
    public boolean canStart() {
        return Minecraft.getInstance().hasSingleplayerServer() && this.session.get() == null;
    }

    /**
     * Opens the singleplayer world to LAN and creates a tunnel to it in the background, must be called on the client
     * thread
     */
    public void start() {
        final Minecraft minecraft = Minecraft.getInstance();
        final @Nullable IntegratedServer server = minecraft.getSingleplayerServer();
        if (server == null) return;
        if (this.session.get() != null) return;

        if (!this.publish(server)) {
            this.notify(Component.translatable("playhosting.tunnel.publish_failed").withStyle(ChatFormatting.RED));
            return;
        }

        final CompletableFuture<TunnelSession> pending = CompletableFuture.supplyAsync(
            () -> new TunnelSession(new IntegratedLocalServer(server))
        );

        if (!this.session.compareAndSet(null, pending)) {
            this.closeWhenCreated(pending);
            return;
        }

        this.notify(Component.translatable("playhosting.tunnel.starting").withStyle(ChatFormatting.GRAY));

        pending.thenCompose(TunnelSession::ready)
            .whenComplete((tunnel, error) -> minecraft.execute(() -> this.onReady(pending, tunnel, error)));
    }

    /**
     * Closes the tunnel if one is open or being opened, without blocking the calling thread
     */
    public void stop() {
        final @Nullable CompletableFuture<TunnelSession> current = this.session.getAndSet(null);
        if (current == null) return;

        this.closeWhenCreated(current);
    }

    private boolean publish(IntegratedServer server) {
        if (server.isPublished()) return true;

        return server.publishServer(MinecraftServer.MultiplayerScope.LAN, HttpUtil.getAvailablePort());
    }

    private void onReady(CompletableFuture<TunnelSession> pending, @Nullable TunnelInfo tunnel, @Nullable Throwable error) {
        if (this.session.get() != pending) return;

        if (error != null || tunnel == null) {
            this.stop();
            this.notify(Component.translatable("playhosting.tunnel.failed", this.reason(error)).withStyle(ChatFormatting.RED));
            return;
        }

        this.notify(Component.translatable("playhosting.tunnel.ready", this.hostname(tunnel.hostname())));
    }

    private String reason(@Nullable Throwable error) {
        if (error == null) return UNKNOWN_REASON;

        final @Nullable String message = SunException.unwrap(error).getMessage();
        return Objects.requireNonNullElse(message, UNKNOWN_REASON);
    }

    private MutableComponent hostname(String hostname) {
        return Component.literal(hostname).withStyle(style -> style
            .withColor(ChatFormatting.GREEN)
            .withUnderlined(true)
            .withClickEvent(new ClickEvent.CopyToClipboard(hostname))
            .withHoverEvent(new HoverEvent.ShowText(Component.translatable("playhosting.tunnel.copy")))
        );
    }

    private void notify(Component message) {
        final Minecraft minecraft = Minecraft.getInstance();

        minecraft.gui.hud.getChat().addClientSystemMessage(message);
        minecraft.getNarrator().saySystemQueued(message);
    }

    private void closeWhenCreated(CompletableFuture<TunnelSession> session) {
        session.thenAcceptAsync(TunnelSession::close);
    }
}
