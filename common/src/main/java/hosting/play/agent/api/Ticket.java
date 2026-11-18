package hosting.play.agent.api;

import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * A short-lived ticket used to authenticate one control connection to a PoP
 * @param ticket the signed ticket
 * @param expiresAt when the ticket expires, as an ISO timestamp
 * @param pop the instance of the PoP sun picked for this connection, missing on older versions of sun
 * @author santio
 */
public record Ticket(String ticket, String expiresAt, @Nullable Target pop) {

    /**
     * The address of the PoP instance a ticket was issued for
     * @param id the PoP id
     * @param host the host to dial, used exactly as given for certificate checks
     * @param port the port of the tunnel listener
     */
    public record Target(String id, String host, int port) {}
}
