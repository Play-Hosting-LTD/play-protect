package hosting.play.agent.protect;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.Map;

/**
 * A message the agent sends protect over the agent websocket, sent as a JSON object
 * @author santio
 */
public sealed interface AgentMessage {

    /**
     * @return the message type
     */
    String type();

    /**
     * @return the message serialized as json for transmission
     */
    default String json() {
        final JsonObject body = new JsonObject();
        body.addProperty("type", this.type());

        final JsonObject fields = Json.gson().toJsonTree(this).getAsJsonObject();
        for (final Map.Entry<String, JsonElement> field : fields.entrySet()) {
            body.add(field.getKey(), field.getValue());
        }

        return Json.gson().toJson(body);
    }

    // Message implementations (maybe move to a package eventually)

    /**
     * The tunnel stats
     * @param players the players online by edition
     */
    record Stats(Players players) implements AgentMessage {

        /**
         * @param java the Java edition players online
         * @param bedrock the Bedrock edition players online
         */
        public record Players(int java, int bedrock) {}

        @Override
        public String type() {
            return "stats";
        }
    }
}
