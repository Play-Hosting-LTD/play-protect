package hosting.play.agent.protocol;

import com.google.gson.JsonParseException;
import hosting.play.agent.util.Json;
import io.netty.handler.codec.CorruptedFrameException;
import java.nio.charset.StandardCharsets;
import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * A single frame on a control connection, or on a data connection before it switches to raw mode
 * @param code the frame type as sent on the wire
 * @param payload the payload following the type byte
 * @author santio
 */
public record Frame(byte code, byte[] payload) {

    /**
     * Creates a frame with a raw payload
     * @param type the type of the frame
     * @param payload the raw payload
     * @return the created frame
     */
    public static Frame of(FrameType type, byte[] payload) {
        return new Frame(type.code(), payload);
    }

    /**
     * Creates a frame with a JSON payload
     * @param type the type of the frame
     * @param message the message to serialize as the payload
     * @return the created frame
     */
    public static Frame json(FrameType type, Object message) {
        final byte[] payload = Json.gson().toJson(message).getBytes(StandardCharsets.UTF_8);
        return new Frame(type.code(), payload);
    }

    public @Nullable FrameType type() {
        return FrameType.of(this.code);
    }

    /**
     * Deserializes the JSON payload of this frame
     * @param type the class of the message
     * @return the deserialized message
     * @throws CorruptedFrameException if the payload is not valid JSON for the message
     */
    public <T> T read(Class<T> type) {
        final String content = new String(this.payload, StandardCharsets.UTF_8);

        try {
            final @Nullable T message = Json.gson().fromJson(content, type);
            if (message == null) throw new CorruptedFrameException("empty tunnel frame payload");

            return message;
        } catch (JsonParseException error) {
            throw new CorruptedFrameException("malformed tunnel frame", error);
        }
    }
}
