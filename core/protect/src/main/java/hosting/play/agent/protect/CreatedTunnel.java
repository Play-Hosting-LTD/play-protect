package hosting.play.agent.protect;

/**
 * The response of {@code POST /agent}, a freshly created anonymous tunnel
 * @param id the tunnel id
 * @param hostname the hostname players join with
 * @param token the tunnel token, only returned once
 * @author santio
 */
public record CreatedTunnel(String id, String hostname, String token) {}
