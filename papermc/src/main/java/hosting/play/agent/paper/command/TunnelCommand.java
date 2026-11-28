package hosting.play.agent.paper.command;

import hosting.play.agent.tunnel.AgentState;
import hosting.play.agent.tunnel.TunnelAgent;
import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import lombok.RequiredArgsConstructor;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.CommandSender;
import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * Shows where players can join and whether the agent is connected to play.hosting
 * @author santio
 */
@RequiredArgsConstructor
public final class TunnelCommand implements BasicCommand {
    public static final String PERMISSION = "playhosting.tunnel";

    private final TunnelAgent agent;

    @Override
    public void execute(CommandSourceStack source, String[] args) {
        final CommandSender sender = source.getSender();
        final AgentState state = this.agent.state();

        final @Nullable String failure = this.agent.failure();
        if (failure != null) {
            sender.sendMessage(Component.text("The tunnel stopped: " + failure, NamedTextColor.RED));
            return;
        }

        if (state == AgentState.STOPPED) {
            sender.sendMessage(Component.text("The tunnel is not running, check the console for errors", NamedTextColor.RED));
            return;
        }

        final @Nullable String hostname = this.agent.hostname();
        if (hostname == null) {
            sender.sendMessage(Component.text("Connecting to play.hosting...", NamedTextColor.GRAY));
            return;
        }

        sender.sendMessage(this.hostname(hostname));
        sender.sendMessage(this.state(state));
    }

    @Override
    public String permission() {
        return PERMISSION;
    }

    private Component hostname(String hostname) {
        final Component address = Component.text(hostname, NamedTextColor.AQUA)
            .clickEvent(ClickEvent.copyToClipboard(hostname))
            .hoverEvent(HoverEvent.showText(Component.text("Click to copy", NamedTextColor.GRAY)));

        return Component.empty()
            .append(Component.text("Players can join at ", NamedTextColor.GRAY))
            .append(address);
    }

    private Component state(AgentState state) {
        final boolean connected = state == AgentState.CONNECTED;
        final NamedTextColor color = connected ? NamedTextColor.GREEN : NamedTextColor.YELLOW;
        final String description = connected ? "Connected to play.hosting" : "Reconnecting to play.hosting...";

        return Component.empty()
            .append(Component.text(" ● ", color))
            .append(Component.text(description, color));
    }
}
