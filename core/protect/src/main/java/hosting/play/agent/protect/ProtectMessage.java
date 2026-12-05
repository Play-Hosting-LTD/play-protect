package hosting.play.agent.protect;

import com.google.gson.JsonParseException;
import java.util.Optional;
import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * A message protect sends over the agent websocket, unknown types should be ignored
 * @param type the type of the message, such as {@code hello} or {@code updated}
 * @param tunnel the current tunnel, sent with {@code hello} and {@code updated}
 * @author santio
 */
public record ProtectMessage(@Nullable String type, @Nullable TunnelInfo tunnel) {
    private static final String HELLO = "hello";
    private static final String UPDATED = "updated";

    /**
     * @param raw the text of a websocket message
     * @return the message, or empty if it is not valid JSON
     */
    public static Optional<ProtectMessage> parse(String raw) {
        try {
            return Optional.ofNullable(Json.gson().fromJson(raw, ProtectMessage.class));
        } catch (JsonParseException error) {
            return Optional.empty();
        }
    }

    /**
     * @return the current tunnel data
     */
    public Optional<TunnelInfo> currentTunnel() {
        return HELLO.equals(this.type) || UPDATED.equals(this.type) ? Optional.ofNullable(this.tunnel) : Optional.empty();
    }
}
