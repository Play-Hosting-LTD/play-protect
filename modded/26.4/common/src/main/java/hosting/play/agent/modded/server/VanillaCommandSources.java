package hosting.play.agent.modded.server;

import hosting.play.agent.command.brigadier.CommandSources;
import hosting.play.agent.command.message.Message;
import hosting.play.agent.command.message.MessageColor;
import hosting.play.agent.command.message.Segment;
import java.net.URI;
import java.util.function.Predicate;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.Permissions;
import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * Sends command output to vanilla command sources, only letting ops manage the tunnel
 * @author santio
 */
public final class VanillaCommandSources implements CommandSources<CommandSourceStack> {
    private static final PermissionCheck ADMIN = new PermissionCheck.Require(Permissions.COMMANDS_ADMIN);

    /**
     * Sends the message on the server thread
     */
    @Override
    public void send(CommandSourceStack source, Message message) {
        final Component rendered = render(message);
        source.getServer().execute(() -> source.sendSystemMessage(rendered));
    }

    @Override
    public boolean hasPermission(CommandSourceStack source, String permission) {
        return ADMIN.check(source.permissions());
    }

    /**
     * Vanilla only accepts its own permission checks as command requirements
     */
    @Override
    public Predicate<CommandSourceStack> requirement(String permission) {
        return Commands.hasPermission(ADMIN);
    }

    private static Component render(Message message) {
        final MutableComponent rendered = Component.empty();
        for (final Segment segment : message.segments()) rendered.append(segment(segment));

        return rendered;
    }

    private static Component segment(Segment segment) {
        Style style = Style.EMPTY
            .withColor(segment.color().rgb())
            .withBold(segment.bold());

        final Segment.@Nullable Click click = segment.click();
        if (click != null) style = style.withClickEvent(switch (click.action()) {
            case COPY -> new ClickEvent.CopyToClipboard(click.value());
            case RUN -> new ClickEvent.RunCommand(click.value());
            case OPEN -> new ClickEvent.OpenUrl(URI.create(click.value()));
        });

        final @Nullable String hover = segment.hover();
        if (hover != null) style = style.withHoverEvent(new HoverEvent.ShowText(Component.literal(hover).withColor(MessageColor.MUTED.rgb())));

        return Component.literal(segment.text()).withStyle(style);
    }
}
