package hosting.play.agent.protocol.message;

import com.google.gson.annotations.SerializedName;
import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * Sent once a hello was accepted, on central and on session links
 * @param hostname the hostname players join with, only sent by central
 * @param heartbeatSeconds the interval the agent should ping central at, or 0 to use the default
 * @author santio
 */
public record HelloOk(@Nullable String hostname, @SerializedName("heartbeat_seconds") int heartbeatSeconds) {}
