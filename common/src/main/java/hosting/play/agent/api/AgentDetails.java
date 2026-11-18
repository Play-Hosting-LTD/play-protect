package hosting.play.agent.api;

import java.util.List;
import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * The response of {@code GET /agent}, describing the tunnel and the PoPs to connect to
 * @param tunnel the tunnel the token belongs to
 * @param pops the PoPs the agent should keep a control connection to
 * @param certificateAuthority the PEM encoded certificate authority PoP certificates are signed with
 * @param warnings warnings to surface to the user
 * @author santio
 */
public record AgentDetails(
    TunnelInfo tunnel,
    @Nullable List<Pop> pops,
    @Nullable String certificateAuthority,
    @Nullable List<String> warnings
) {
    public static final String ORIGIN_EXPOSED = "origin-exposed";

    public List<Pop> popList() {
        return this.pops == null ? List.of() : this.pops;
    }

    public List<String> warningList() {
        return this.warnings == null ? List.of() : this.warnings;
    }
}
