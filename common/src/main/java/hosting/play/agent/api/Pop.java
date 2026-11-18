package hosting.play.agent.api;

import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * A point of presence players connect through
 * @param id the PoP id
 * @param name the PoP name
 * @param host the host of the instance sun assigned, used until a ticket names a different one
 * @param port the port of the tunnel listener
 * @author santio
 */
public record Pop(String id, @Nullable String name, String host, int port) {

    public String displayName() {
        return this.name == null ? this.id : this.name;
    }
}
