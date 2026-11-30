package hosting.play.agent.command.brigadier;

import hosting.play.agent.command.message.AdventureMessages;
import hosting.play.agent.command.message.Message;
import java.util.function.BiPredicate;
import java.util.function.Function;
import lombok.experimental.UtilityClass;
import net.kyori.adventure.audience.Audience;

/**
 * Creates command sources for platforms that ship Adventure
 * @author polar
 */
@UtilityClass
public class AdventureSources {

    /**
     * @param audience the audience messages to a source are sent to
     * @param permissions checks whether a source has a permission
     */
    public static <S> CommandSources<S> of(Function<S, ? extends Audience> audience, BiPredicate<S, String> permissions) {
        return new CommandSources<>() {
            @Override
            public void send(S source, Message message) {
                audience.apply(source).sendMessage(AdventureMessages.render(message));
            }

            @Override
            public boolean hasPermission(S source, String permission) {
                return permissions.test(source, permission);
            }
        };
    }
}
