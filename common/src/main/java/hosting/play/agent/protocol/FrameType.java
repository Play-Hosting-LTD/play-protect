package hosting.play.agent.protocol;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;
import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * Every frame type defined by the tunnel protocol
 * @author santio
 */
@Getter
@Accessors(fluent = true)
@RequiredArgsConstructor
public enum FrameType {
    HELLO((byte) 0x01),
    WELCOME((byte) 0x02),
    ERROR((byte) 0x03),
    OPEN((byte) 0x04),
    STATUS((byte) 0x05),
    PING((byte) 0x06),
    PONG((byte) 0x07),
    POOL((byte) 0x08),
    GO_AWAY((byte) 0x09),
    ATTACH((byte) 0x10),
    STREAM((byte) 0x11),
    PACKET((byte) 0x20),
    RELAY_BOUND((byte) 0x22),
    RELAY_TARGET((byte) 0x23),
    ;

    private static final FrameType[] BY_CODE = new FrameType[256];

    static {
        for (final FrameType type : values()) {
            BY_CODE[type.code & 0xFF] = type;
        }
    }

    private final byte code;

    /**
     * Looks up a frame type by its wire code
     * @param code the code read from the wire
     * @return the frame type, or null if the code is unknown
     */
    public static @Nullable FrameType of(byte code) {
        return BY_CODE[code & 0xFF];
    }
}
