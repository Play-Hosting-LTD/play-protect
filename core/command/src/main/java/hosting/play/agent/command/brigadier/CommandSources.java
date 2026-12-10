package hosting.play.agent.command.brigadier;

import hosting.play.agent.command.message.Message;
import java.util.function.Predicate;

/**
 * What a command tree needs from a platform's command source type
 * @param <S> the platform's command source type
 * @author polar
 */
public interface CommandSources<S> {

    void send(S source, Message message);

    boolean hasPermission(S source, String permission);

    /**
     * @param permission the permission a command needs
     * @return the requirement a source must meet to see and run the command
     */
    default Predicate<S> requirement(String permission) {
        return source -> this.hasPermission(source, permission);
    }
}
