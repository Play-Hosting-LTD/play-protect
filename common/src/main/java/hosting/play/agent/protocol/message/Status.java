package hosting.play.agent.protocol.message;

import com.google.gson.JsonElement;
import com.google.gson.annotations.SerializedName;
import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * The server list status the PoP answers Java status pings with
 * @param online the amount of online players
 * @param max the maximum amount of players
 * @param motd the plain or legacy formatted message of the day
 * @param description the message of the day as a Java text component
 * @param version the version the server runs
 * @param favicon the server icon as a PNG data URI
 * @param bedrock the state of Bedrock support on the server
 * @author santio
 */
public record Status(
    int online,
    int max,
    String motd,
    @Nullable JsonElement description,
    @Nullable Version version,
    @Nullable String favicon,
    Bedrock bedrock
) {

    /**
     * @param name the name of the version
     * @param protocol the protocol number, 0 echoes the protocol of the player
     * @author santio
     */
    public record Version(String name, int protocol) {}

    /**
     * Describes whether the server accepts Bedrock players
     * @param state the state of the Bedrock server
     * @param software the name and version of the Bedrock server, or null if it is configured by port
     * @param port the local port of the Bedrock server, or null if it is not ready
     * @param proxyProtocol whether the agent sends a PROXY protocol v2 header to the Bedrock server
     * @author santio
     */
    public record Bedrock(State state, @Nullable String software, @Nullable Integer port, boolean proxyProtocol) {

        /**
         * @author santio
         */
        public enum State {
            @SerializedName("ready") READY,
            @SerializedName("starting") STARTING,
            @SerializedName("disabled") DISABLED,
            @SerializedName("missing") MISSING,
        }
    }
}
