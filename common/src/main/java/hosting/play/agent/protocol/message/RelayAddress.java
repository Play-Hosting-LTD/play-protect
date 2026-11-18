package hosting.play.agent.protocol.message;

/**
 * The payload of RelayBound and RelayTarget frames on a {@code nethernet-relay} stream
 * @param address the UDP address as {@code ip:port}, with IPv6 addresses in brackets
 * @author santio
 */
public record RelayAddress(String address) {}
