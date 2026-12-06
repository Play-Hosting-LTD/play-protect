package hosting.play.agent.protocol;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;
import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * The message types of the DSP protocol the agent understands
 * @author santio
 */
@Getter
@Accessors(fluent = true)
@RequiredArgsConstructor
public enum MessageType {
    HELLO("hello"),
    HELLO_OK("hello_ok"),
    PING("ping"),
    PONG("pong"),
    OPEN("open"),
    OPEN_FAILED("open_failed"),
    ERROR("error"),
    ;

    private final String id;

    /**
     * Looks up a message type by its wire value
     * @param id the type sent by the other side
     * @return the message type, or null if it is unknown
     */
    public static @Nullable MessageType of(@Nullable String id) {
        for (final MessageType value : values()) {
            if (value.id.equals(id)) return value;
        }

        return null;
    }
}
