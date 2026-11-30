package hosting.play.agent.command.brigadier;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import hosting.play.agent.command.CommandNode;
import hosting.play.agent.command.CommandHandler;
import lombok.experimental.UtilityClass;
import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * Converts command trees into Brigadier literals
 * @author polar
 */
@UtilityClass
public class BrigadierCommands {

    public static <S> LiteralArgumentBuilder<S> create(CommandNode node, CommandSources<S> sources) {
        final LiteralArgumentBuilder<S> literal = LiteralArgumentBuilder.literal(node.name());

        final @Nullable String permission = node.permission();
        if (permission != null) literal.requires(source -> sources.hasPermission(source, permission));

        final @Nullable CommandHandler handler = node.handler();
        if (handler != null) literal.executes(context -> {
            final S source = context.getSource();
            handler.handle(output -> sources.send(source, output.render()));
            return Command.SINGLE_SUCCESS;
        });

        for (final CommandNode child : node.children()) literal.then(create(child, sources));

        return literal;
    }
}
