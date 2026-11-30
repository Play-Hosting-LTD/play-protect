package hosting.play.agent.command;

import hosting.play.agent.command.message.Message;

/**
 * The result of running a command, rendered into the message shown to the sender
 * @author polar
 */
public interface CommandOutput {

    /**
     * @return the message to show the sender
     */
    Message render();
}
