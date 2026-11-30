package hosting.play.agent.command.tunnel;

import hosting.play.agent.command.CommandOutput;
import hosting.play.agent.command.message.Message;
import hosting.play.agent.command.message.MessageColor;
import hosting.play.agent.tunnel.AgentState;
import hosting.play.agent.tunnel.TunnelAgent;
import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * What the /tunnel command reports
 * @author polar
 */
public sealed interface TunnelOutput extends CommandOutput {

    /**
     * @param hostname the hostname players join with
     * @param connected whether the agent is connected, or reconnecting
     */
    record Online(String hostname, boolean connected) implements TunnelOutput {}

    record Connecting() implements TunnelOutput {}

    record Stopped() implements TunnelOutput {}

    /**
     * @param reason why the agent gave up
     */
    record Failed(String reason) implements TunnelOutput {}

    record Reconnecting() implements TunnelOutput {}

    record ResetWarning() implements TunnelOutput {}

    record Resetting() implements TunnelOutput {}

    record Reloading() implements TunnelOutput {}

    /**
     * @return the current status of the agent
     */
    static TunnelOutput status(TunnelAgent agent) {
        final AgentState state = agent.state();

        final @Nullable String failure = agent.failure();
        if (failure != null) return new Failed(failure);
        if (state == AgentState.STOPPED) return new Stopped();

        final @Nullable String hostname = agent.hostname();
        if (hostname == null) return new Connecting();

        return new Online(hostname, state == AgentState.CONNECTED);
    }

    @Override
    default Message render() {
        return switch (this) {
            case Online(String hostname, boolean connected) -> Message.builder()
                .text(connected ? "■ Online" : "■ Reconnecting...", connected ? MessageColor.SUCCESS : MessageColor.WARNING)
                .newline()
                .text("Join at ", MessageColor.MUTED)
                .copyable(hostname, MessageColor.GOLD)
                .build();
            case Connecting() -> Message.builder()
                .text("■ Connecting to play.hosting...", MessageColor.WARNING)
                .build();
            case Stopped() -> Message.builder()
                .text("■ Offline", MessageColor.ERROR)
                .newline()
                .text("The tunnel is not running, check the console for errors", MessageColor.MUTED)
                .build();
            case Failed(String reason) -> Message.builder()
                .text("■ Stopped", MessageColor.ERROR)
                .newline()
                .text(reason, MessageColor.MUTED)
                .build();
            case Reconnecting() -> Message.of("■ Reconnecting to play.hosting...", MessageColor.WARNING);
            case ResetWarning() -> Message.builder()
                .text("■ Reset the tunnel?", MessageColor.WARNING)
                .newline()
                .text("Players will have to join through a new address. ", MessageColor.MUTED)
                .command("Confirm", MessageColor.ERROR, "/tunnel reset confirm")
                .build();
            case Resetting() -> Message.of("■ Creating a new tunnel...", MessageColor.WARNING);
            case Reloading() -> Message.of("■ Reloaded the config, reconnecting...", MessageColor.WARNING);
        };
    }
}
