package hosting.play.agent.bungeecord.command;

import hosting.play.agent.command.CommandNode;
import hosting.play.agent.command.CommandHandler;
import hosting.play.agent.command.message.Message;
import hosting.play.agent.command.message.MessageColor;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import net.md_5.bungee.api.CommandSender;
import net.md_5.bungee.api.plugin.Command;
import net.md_5.bungee.api.plugin.TabExecutor;
import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * Runs a command tree on BungeeCord, which has no Brigadier support for plugins
 * @author polar
 */
public final class BungeeCommand extends Command implements TabExecutor {
    private final CommandNode root;

    public BungeeCommand(CommandNode root) {
        super(root.name(), root.permission());
        this.root = root;
    }

    @Override
    public void execute(CommandSender sender, String[] args) {
        final @Nullable CommandNode node = this.resolve(sender, args, args.length);
        final @Nullable CommandHandler handler = node == null ? null : node.handler();

        if (handler == null) {
            sender.sendMessage(BungeeMessages.render(this.usage(sender, node == null ? this.root : node)));
            return;
        }

        handler.handle(output -> sender.sendMessage(BungeeMessages.render(output.render())));
    }

    @Override
    public Iterable<String> onTabComplete(CommandSender sender, String[] args) {
        if (args.length == 0) return List.of();

        final @Nullable CommandNode node = this.resolve(sender, args, args.length - 1);
        if (node == null) return List.of();

        final String typed = args[args.length - 1].toLowerCase(Locale.ROOT);
        return this.children(sender, node).stream()
            .map(CommandNode::name)
            .filter(name -> name.startsWith(typed))
            .toList();
    }

    private @Nullable CommandNode resolve(CommandSender sender, String[] args, int depth) {
        CommandNode node = this.root;

        for (int index = 0; index < depth; index++) {
            final @Nullable CommandNode child = node.child(args[index]);
            if (child == null || !permitted(sender, child)) return null;

            node = child;
        }

        return node;
    }

    private Message usage(CommandSender sender, CommandNode node) {
        final String children = this.children(sender, node).stream()
            .map(CommandNode::name)
            .collect(Collectors.joining("|"));

        return Message.builder()
            .text("Usage: ", MessageColor.MUTED)
            .text("/" + this.root.name() + " [" + children + "]", MessageColor.TEXT)
            .build();
    }

    private List<CommandNode> children(CommandSender sender, CommandNode node) {
        return node.children().stream().filter(child -> permitted(sender, child)).toList();
    }

    private static boolean permitted(CommandSender sender, CommandNode node) {
        final @Nullable String permission = node.permission();
        return permission == null || sender.hasPermission(permission);
    }
}
