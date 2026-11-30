package hosting.play.agent.command;

/**
 * Sends command output to whoever ran the command, also after the command returned
 * @author polar
 */
@FunctionalInterface
public interface CommandReply {

    void send(CommandOutput output);
}
