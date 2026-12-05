package hosting.play.agent.bungeecord.command;

import hosting.play.agent.command.message.Message;
import hosting.play.agent.command.message.MessageColor;
import hosting.play.agent.command.message.Segment;
import lombok.experimental.UtilityClass;
import net.md_5.bungee.api.ChatColor;
import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.HoverEvent;
import net.md_5.bungee.api.chat.TextComponent;
import net.md_5.bungee.api.chat.hover.content.Text;
import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * Renders messages as BungeeCord chat components
 * @author polar
 */
@UtilityClass
public class BungeeMessages {

    public static BaseComponent render(Message message) {
        final TextComponent rendered = new TextComponent();
        for (final Segment segment : message.segments()) rendered.addExtra(segment(segment));

        return rendered;
    }

    private static BaseComponent segment(Segment segment) {
        final TextComponent component = new TextComponent(segment.text());
        component.setColor(color(segment.color()));
        component.setBold(segment.bold());

        final Segment.@Nullable Click click = segment.click();
        if (click != null) component.setClickEvent(new ClickEvent(switch (click.action()) {
            case COPY -> ClickEvent.Action.COPY_TO_CLIPBOARD;
            case RUN -> ClickEvent.Action.RUN_COMMAND;
            case OPEN -> ClickEvent.Action.OPEN_URL;
        }, click.value()));

        final @Nullable String hover = segment.hover();
        if (hover != null) component.setHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, new Text(BungeeMessages.render(Message.of(hover, MessageColor.MUTED)))));

        return component;
    }

    private static ChatColor color(MessageColor color) {
        return ChatColor.of(String.format("#%06X", color.rgb()));
    }
}
