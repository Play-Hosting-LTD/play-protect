package hosting.play.agent.protocol;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;
import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * Error codes the other side of a DSP connection may send before closing it, unknown codes are retried
 * @author santio
 */
@Getter
@Accessors(fluent = true)
@RequiredArgsConstructor
public enum ErrorCode {
    INVALID_TOKEN("invalid_token", Action.REFRESH),
    TOKEN_EXPIRED("token_expired", Action.REFRESH),
    TOKEN_REVOKED("token_revoked", Action.REFRESH),
    REPLACED("replaced", Action.STOP),
    HOSTNAME_NOT_ALLOWED("hostname_not_allowed", Action.STOP),
    ;

    private final String code;
    private final Action action;

    /**
     * Looks up an error code by its wire value
     * @param code the code sent by the other side
     * @return the error code, or null if it is unknown
     */
    public static @Nullable ErrorCode of(@Nullable String code) {
        for (final ErrorCode value : values()) {
            if (value.code.equals(code)) return value;
        }

        return null;
    }

    /**
     * What the agent does after central closes the connection with an error code
     * @author santio
     */
    public enum Action {
        REFRESH,
        STOP,
    }
}
