package hosting.play.agent.command;

/**
 * Runs a command node
 * @author polar
 */
@FunctionalInterface
public interface CommandHandler {

    /**
     * @param reply sends output to the sender, now or later
     */
    void handle(CommandReply reply);
}
