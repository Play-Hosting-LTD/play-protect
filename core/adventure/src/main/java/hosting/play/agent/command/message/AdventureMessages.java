package hosting.play.agent.command.message;

import lombok.experimental.UtilityClass;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * Renders messages as Adventure components
 * @author polar
 */
@UtilityClass
public class AdventureMessages {

    public static Component render(Message message) {
        Component rendered = Component.empty();
        for (final Segment segment : message.segments()) rendered = rendered.append(segment(segment));

        return rendered;
    }

    private static Component segment(Segment segment) {
        Component component = Component.text(segment.text(), TextColor.color(segment.color().rgb()));
        if (segment.bold()) component = component.decorate(TextDecoration.BOLD);

        final Segment.@Nullable Click click = segment.click();
        if (click != null) component = component.clickEvent(switch (click.action()) {
            case COPY -> ClickEvent.copyToClipboard(click.value());
            case RUN -> ClickEvent.runCommand(click.value());
            case OPEN -> ClickEvent.openUrl(click.value());
        });

        final @Nullable String hover = segment.hover();
        if (hover != null) component = component.hoverEvent(HoverEvent.showText(Component.text(hover, TextColor.color(MessageColor.MUTED.rgb()))));

        return component;
    }
}
