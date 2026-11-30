package hosting.play.agent.command.brigadier;

import hosting.play.agent.command.message.Message;

/**
 * What a command tree needs from a platform's command source type
 * @param <S> the platform's command source type
 * @author polar
 */
public interface CommandSources<S> {

    void send(S source, Message message);

    boolean hasPermission(S source, String permission);
}
