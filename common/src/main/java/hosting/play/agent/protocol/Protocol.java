package hosting.play.agent.protocol;

import java.time.Duration;
import lombok.experimental.UtilityClass;

/**
 * Constants defined by version 1 of the tunnel protocol
 * @author santio
 */
@UtilityClass
public class Protocol {
    public static final int VERSION = 1;
    public static final int MAX_JSON_PAYLOAD = 64 * 1024;
    public static final int MAX_PACKET_PAYLOAD = 4 * 1024 * 1024;

    public static final Duration IDLE_TIMEOUT = Duration.ofSeconds(45);
    public static final Duration IDLE_CONNECTION_TTL = Duration.ofMinutes(5);
    public static final Duration RELAY_IDLE_TIMEOUT = Duration.ofSeconds(30);
    public static final int MAX_IDLE_CONNECTIONS = 4;

    public static final String KIND_JAVA = "java";
    public static final String KIND_BEDROCK = "bedrock";
    public static final String KIND_NETHERNET_SIGNALING = "nethernet-signaling";
    public static final String KIND_NETHERNET_RELAY = "nethernet-relay";
}
