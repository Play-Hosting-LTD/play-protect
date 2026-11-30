package hosting.play.agent.command;

/**
 * Sends command output to whoever ran the command after the command is returned.
 * @author polar
 */
@FunctionalInterface
public interface CommandReply {

    void send(CommandOutput output);
}
