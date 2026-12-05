package hosting.play.agent.protect;

import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * The parts of a tunnel the agent cares about
 * @param id the tunnel id
 * @param hostname the hostname players join with
 * @param maxPlayers the max player count, or null to keep the server's own limit
 * @author santio
 */
public record TunnelInfo(String id, String hostname, @Nullable Integer maxPlayers) {}
