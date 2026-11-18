package hosting.play.agent.protocol;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;
import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * Error codes a PoP may send before closing a control connection
 * @author santio
 */
@Getter
@Accessors(fluent = true)
@RequiredArgsConstructor
public enum ErrorCode {
    INVALID_TICKET("invalid_ticket"),
    UNKNOWN_TUNNEL("unknown_tunnel"),
    UNSUPPORTED_VERSION("unsupported_version"),
    UNAVAILABLE("unavailable"),
    REPLACED("replaced"),
    PROTOCOL("protocol"),
    ;

    private final String code;

    /**
     * Looks up an error code by its wire value
     * @param code the code sent by the PoP
     * @return the error code, or null if it is unknown
     */
    public static @Nullable ErrorCode of(@Nullable String code) {
        for (final ErrorCode value : values()) {
            if (value.code.equals(code)) return value;
        }

        return null;
    }
}
