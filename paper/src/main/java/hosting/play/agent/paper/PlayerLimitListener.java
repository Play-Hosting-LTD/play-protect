package hosting.play.agent.paper;

import com.destroystokyo.paper.event.server.PaperServerListPingEvent;
import hosting.play.agent.platform.PlayerLimit;
import io.papermc.paper.event.connection.PlayerConnectionValidateLoginEvent;
import lombok.RequiredArgsConstructor;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TranslatableComponent;
import org.bukkit.Bukkit;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * Handles enforcing the player limit by just modifying the event
 * @author santio
 */
@RequiredArgsConstructor
final class PlayerLimitListener implements Listener {
    private static final String SERVER_FULL = "multiplayer.disconnect.server_full";

    private final PlayerLimit limit;

    @EventHandler
    public void onPing(PaperServerListPingEvent event) {
        final @Nullable Integer max = this.limit.get();
        if (max != null) event.setMaxPlayers(max);
    }

    /**
     * Enforces our limit based on what it's set to, just so it's customizable by the user
     */
    @EventHandler(priority = EventPriority.HIGH)
    public void onLogin(PlayerConnectionValidateLoginEvent event) {
        if (this.limit.get() == null) return;

        final boolean full = this.limit.full(Bukkit.getOnlinePlayers().size());

        if (event.isAllowed() && full) {
            event.kickMessage(Component.translatable(SERVER_FULL));
            return;
        }

        if (!full && this.refusedAsFull(event.getKickMessage())) event.allow();
    }

    private boolean refusedAsFull(@Nullable Component reason) {
        return reason instanceof TranslatableComponent translatable && translatable.key().equals(SERVER_FULL);
    }
}
