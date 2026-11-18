package hosting.play.agent.platform;

import java.net.InetSocketAddress;

/**
 * The local Bedrock server, serving RakNet over UDP and NetherNet signaling over TCP on the same port
 * @param address the resolved address of the Bedrock server
 * @param proxyProtocol whether to send the player address with a PROXY protocol v2 header on RakNet and signaling
 * @author santio
 */
public record BedrockTarget(InetSocketAddress address, boolean proxyProtocol) {}
