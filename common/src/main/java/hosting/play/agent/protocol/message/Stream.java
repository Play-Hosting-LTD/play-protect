package hosting.play.agent.protocol.message;

/**
 * Sent by the PoP when a player is assigned to a data connection
 * @param kind the kind of stream
 * @param client the real address of the player
 * @param hostname the lower-cased hostname the player used
 * @author santio
 */
public record Stream(String kind, Client client, String hostname) {

    /**
     * @param address the IPv4 or IPv6 address of the player
     * @param port the source port of the player
     * @author santio
     */
    public record Client(String address, int port) {}
}
