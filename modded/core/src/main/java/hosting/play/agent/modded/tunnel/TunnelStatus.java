package hosting.play.agent.modded.tunnel;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * A point in time view of the tunnel sharing a world
 * @param phase the lifecycle phase of the tunnel
 * @param hostname the hostname players join with, once known
 * @param connectedAt when players could first join through the tunnel
 * @param latency the round trip time to play.hosting, when connected
 * @param failure why the last attempt failed, when the phase is {@link TunnelPhase#FAILED}
 * @author santio
 */
public record TunnelStatus(
    TunnelPhase phase,
    @Nullable String hostname,
    @Nullable Instant connectedAt,
    @Nullable Duration latency,
    @Nullable String failure
) {
    public static final TunnelStatus OFFLINE = new TunnelStatus(TunnelPhase.OFFLINE, null, null, null, null);

    /**
     * @return whether a tunnel is open or being opened
     */
    public boolean active() {
        return this.phase != TunnelPhase.OFFLINE && this.phase != TunnelPhase.FAILED;
    }

    /**
     * @return the translation key describing the phase
     */
    public String phaseKey() {
        return this.phase.translationKey();
    }

    /**
     * @return the round trip time to play.hosting, if it is connected and has been measured
     */
    public Optional<Duration> roundTrip() {
        return Optional.ofNullable(this.latency);
    }

    /**
     * @return how long players have been able to join through the tunnel, if they ever could
     */
    public Optional<Duration> uptime() {
        return Optional.ofNullable(this.connectedAt).map(start -> Duration.between(start, Instant.now()));
    }
}
