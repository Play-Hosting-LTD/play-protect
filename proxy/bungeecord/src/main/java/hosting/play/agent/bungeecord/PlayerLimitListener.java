package hosting.play.agent.bungeecord;

import hosting.play.agent.platform.PlayerLimit;
import lombok.RequiredArgsConstructor;
import net.md_5.bungee.api.ProxyServer;
import net.md_5.bungee.api.chat.TranslatableComponent;
import net.md_5.bungee.api.event.LoginEvent;
import net.md_5.bungee.api.event.ProxyPingEvent;
import net.md_5.bungee.api.plugin.Listener;
import net.md_5.bungee.event.EventHandler;
import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * Enforces our player limit on the proxy
 * @author santio
 */
@RequiredArgsConstructor
final class PlayerLimitListener implements Listener {
    private final ProxyServer proxy;
    private final PlayerLimit limit;

    @EventHandler
    public void onPing(ProxyPingEvent event) {
        final @Nullable Integer max = this.limit.get();
        if (max == null || event.getResponse() == null) return;

        event.getResponse().getPlayers().setMax(max);
    }

    @EventHandler
    public void onLogin(LoginEvent event) {
        if (event.isCancelled()) return;
        if (!this.limit.full(this.proxy.getOnlineCount())) return;

        event.setCancelled(true);
        event.setReason(new TranslatableComponent("multiplayer.disconnect.server_full"));
    }
}
