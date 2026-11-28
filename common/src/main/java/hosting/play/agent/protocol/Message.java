package hosting.play.agent.protocol;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import hosting.play.agent.util.Json;
import io.netty.handler.codec.CorruptedFrameException;
import io.netty.handler.codec.EncoderException;
import java.util.Map;
import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * A single JSON message on a DSP connection, before it switches to raw mode
 * @param type the type of the message, or null if the agent does not know it
 * @param body the JSON object of the message, including its type field
 * @author santio
 */
public record Message(@Nullable MessageType type, JsonObject body) {
    private static final String TYPE_FIELD = "type";

    /**
     * Creates a message without any fields besides its type
     * @param type the type of the message
     * @return the created message
     */
    public static Message of(MessageType type) {
        return new Message(type, new JsonObject());
    }

    /**
     * Creates a message with the fields of a payload
     * @param type the type of the message
     * @param payload the object to serialize as the fields of the message
     * @return the created message
     */
    public static Message of(MessageType type, Object payload) {
        final JsonElement tree = Json.gson().toJsonTree(payload);
        if (!tree.isJsonObject()) throw new IllegalArgumentException("message payloads must serialize to a JSON object");

        return new Message(type, tree.getAsJsonObject());
    }

    /**
     * Parses a message from its JSON object, keeping unknown types so the caller can ignore them
     * @param object the JSON object received
     * @return the parsed message
     */
    public static Message parse(JsonObject object) {
        final @Nullable JsonElement type = object.get(TYPE_FIELD);
        final @Nullable String id = type != null && type.isJsonPrimitive() ? type.getAsString() : null;

        return new Message(MessageType.of(id), object);
    }

    /**
     * Deserializes the fields of this message, missing fields are left empty or zero
     * @param type the class of the payload
     * @return the deserialized payload
     * @throws CorruptedFrameException if the fields do not match the payload
     */
    public <T> T read(Class<T> type) {
        try {
            final @Nullable T payload = Json.gson().fromJson(this.body, type);
            if (payload == null) throw new CorruptedFrameException("empty DSP message");

            return payload;
        } catch (JsonParseException | IllegalStateException error) {
            throw new CorruptedFrameException("malformed DSP message", error);
        }
    }

    /**
     * Builds the JSON object sent on the wire, with the type as its first field
     * @return the JSON object of this message
     * @throws EncoderException if the message has no known type
     */
    public JsonObject toJson() {
        final @Nullable MessageType current = this.type;
        if (current == null) throw new EncoderException("cannot send a DSP message without a type");

        final JsonObject object = new JsonObject();
        object.addProperty(TYPE_FIELD, current.id());

        for (final Map.Entry<String, JsonElement> entry : this.body.entrySet()) {
            if (!entry.getKey().equals(TYPE_FIELD)) object.add(entry.getKey(), entry.getValue());
        }

        return object;
    }
}
