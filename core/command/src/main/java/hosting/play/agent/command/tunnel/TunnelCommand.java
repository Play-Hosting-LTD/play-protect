package hosting.play.agent.command.tunnel;

import hosting.play.agent.command.CommandNode;
import hosting.play.agent.command.CommandReply;
import hosting.play.agent.tunnel.AgentState;
import hosting.play.agent.tunnel.TunnelAgent;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import lombok.experimental.UtilityClass;

/**
 * The /tunnel command, showing where players can join and managing the agent
 * @author polar
 */
@UtilityClass
public class TunnelCommand {
    public static final String PERMISSION = "playhosting.tunnel";
    public static final String RECONNECT_PERMISSION = "playhosting.tunnel.reconnect";
    public static final String RESET_PERMISSION = "playhosting.tunnel.reset";
    public static final String RELOAD_PERMISSION = "playhosting.tunnel.reload";

    private static final long SETTLE_TIMEOUT_SECONDS = 30;

    public static CommandNode create(TunnelAgent agent) {
        return CommandNode.literal("tunnel")
            .permission(PERMISSION)
            .replies(() -> TunnelOutput.status(agent))
            .then(CommandNode.literal("reconnect")
                .permission(RECONNECT_PERMISSION)
                .executes(reply -> {
                    reply.send(new TunnelOutput.Reconnecting());
                    followUp(agent, agent.restart(), reply);
                }))
            .then(CommandNode.literal("reset")
                .permission(RESET_PERMISSION)
                .replies(TunnelOutput.ResetWarning::new)
                .then(CommandNode.literal("confirm").executes(reply -> {
                    reply.send(new TunnelOutput.Resetting());
                    followUp(agent, agent.reset(), reply);
                })))
            .then(CommandNode.literal("reload")
                .permission(RELOAD_PERMISSION)
                .executes(reply -> {
                    reply.send(new TunnelOutput.Reloading());
                    followUp(agent, agent.reload(), reply);
                }))
            .build();
    }

    private static void followUp(TunnelAgent agent, CompletableFuture<AgentState> settled, CommandReply reply) {
        settled.completeOnTimeout(null, SETTLE_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .thenRun(() -> reply.send(TunnelOutput.status(agent)));
    }
}
