package hosting.play.agent.tunnel;

import hosting.play.agent.protect.ProtectException;
import hosting.play.agent.protocol.ErrorCode;
import java.util.Objects;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;
import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * An error the agent cannot recover from by retrying, stopping it until it is started again
 * @author polar
 */
@Getter
@Accessors(fluent = true)
@RequiredArgsConstructor
public enum Failure {
    TOKEN_INVALID(
        AgentState.UNAUTHORIZED,
        "The tunnel token is invalid, it may have been rotated. Set a new token in the config, or clear it to create a new tunnel"
    ),
    TOKEN_REJECTED(AgentState.UNAUTHORIZED, "play.hosting keeps rejecting the connection token, please try again later"),
    SUSPENDED(AgentState.SUSPENDED, "The tunnel is suspended"),
    REPLACED(
        AgentState.REPLACED,
        "Another server connected with the same tunnel token and took over the tunnel, every server needs its own tunnel"
    ),
    HOSTNAME_NOT_ALLOWED(AgentState.REJECTED, "play.hosting does not allow this tunnel to use its hostname"),
    ;

    private final AgentState state;
    private final String message;

    /**
     * @return the failure a protect request ended with, or null if it may be retried
     */
    public static @Nullable Failure fromProtect(Throwable error) {
        final int status = Objects.requireNonNullElse(ProtectException.statusOf(error), 0);

        return switch (status) {
            case ProtectException.UNAUTHORIZED -> TOKEN_INVALID;
            case ProtectException.SUSPENDED -> SUSPENDED;
            default -> null;
        };
    }

    /**
     * @return the failure central closed the connection with
     */
    public static Failure fromCentral(ErrorCode code) {
        return code == ErrorCode.REPLACED ? REPLACED : HOSTNAME_NOT_ALLOWED;
    }
}
