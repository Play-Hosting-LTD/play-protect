package hosting.play.agent.protocol.message;

import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * The first frame on a control connection, authenticating the agent with a ticket
 * @param version the protocol version
 * @param ticket the ticket issued by sun for this PoP
 * @param software free text describing the agent, used for logs
 * @param ports the local ports of the server
 * @author santio
 */
public record Hello(int version, String ticket, String software, Ports ports) {

    /**
     * The local ports of the user's server
     * @param java the port of the Java server
     * @param bedrock the port of the Bedrock server, if the server accepts Bedrock players
     * @author santio
     */
    public record Ports(int java, @Nullable Integer bedrock) {}
}
