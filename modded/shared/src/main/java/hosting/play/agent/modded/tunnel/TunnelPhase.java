package hosting.play.agent.modded.tunnel;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;

/**
 * The lifecycle of the tunnel sharing a world, as shown to the player hosting it
 * @author santio
 */
@Getter
@Accessors(fluent = true)
@RequiredArgsConstructor
public enum TunnelPhase {
    OFFLINE("playhosting.tunnel.phase.offline"),
    CONNECTING("playhosting.tunnel.phase.connecting"),
    CONNECTED("playhosting.tunnel.phase.connected"),
    RECONNECTING("playhosting.tunnel.phase.reconnecting"),
    FAILED("playhosting.tunnel.phase.failed"),
    ;

    private final String translationKey;
}
