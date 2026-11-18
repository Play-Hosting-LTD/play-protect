package hosting.play.agent.paper.command;

import hosting.play.agent.api.AgentDetails;
import hosting.play.agent.tunnel.TunnelAgent;
import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.List;
import lombok.RequiredArgsConstructor;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.CommandSender;
import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * Shows where players can join and which PoPs the agent is connected to
 * @author santio
 */
@RequiredArgsConstructor
public final class TunnelCommand implements BasicCommand {
    public static final String PERMISSION = "playhosting.tunnel";

    private final TunnelAgent agent;

    @Override
    public void execute(CommandSourceStack source, String[] args) {
        final CommandSender sender = source.getSender();

        final @Nullable String failure = this.agent.failure();
        if (failure != null) {
            sender.sendMessage(Component.text("The tunnel stopped: " + failure, NamedTextColor.RED));
            return;
        }

        final @Nullable AgentDetails details = this.agent.details();
        if (details == null) {
            sender.sendMessage(Component.text("Connecting to play.hosting...", NamedTextColor.GRAY));
            return;
        }

        sender.sendMessage(this.hostname(details.tunnel().hostname()));

        final List<TunnelAgent.PopSnapshot> pops = this.agent.pops();
        if (pops.isEmpty()) {
            sender.sendMessage(Component.text("No PoPs are assigned to this tunnel yet", NamedTextColor.GRAY));
        }

        for (final TunnelAgent.PopSnapshot pop : pops) {
            sender.sendMessage(this.pop(pop));
        }

        if (details.warningList().contains(AgentDetails.ORIGIN_EXPOSED)) {
            sender.sendMessage(Component.text(
                "Your server port is reachable from the internet, players can bypass the tunnel",
                NamedTextColor.YELLOW
            ));
        }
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

    private Component pop(TunnelAgent.PopSnapshot pop) {
        final NamedTextColor color = pop.connected() ? NamedTextColor.GREEN : NamedTextColor.RED;
        final String state = pop.connected() ? "connected" : "connecting";

        return Component.empty()
            .append(Component.text(" ● ", color))
            .append(Component.text(pop.name() + " ", NamedTextColor.WHITE))
            .append(Component.text(state, color));
    }
}
