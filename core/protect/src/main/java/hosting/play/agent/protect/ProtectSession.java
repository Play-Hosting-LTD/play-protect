package hosting.play.agent.protect;

import java.net.http.WebSocket;
import java.util.concurrent.CompletableFuture;

/**
 * The protect API endpoints for one tunnel, authenticated with its token
 * @author polar
 */
public record ProtectSession(ProtectClient client, String token) {

    /**
     * @see ProtectClient#tunnel(String)
     */
    public CompletableFuture<TunnelInfo> tunnel() {
        return this.client.tunnel(this.token);
    }

    /**
     * @see ProtectClient#join(String)
     */
    public CompletableFuture<JoinToken> join() {
        return this.client.join(this.token);
    }

    /**
     * @see ProtectClient#claim(String)
     */
    public CompletableFuture<ClaimLink> claim() {
        return this.client.claim(this.token);
    }

    /**
     * @see ProtectClient#connect(String, WebSocket.Listener)
     */
    public CompletableFuture<WebSocket> connect(WebSocket.Listener listener) {
        return this.client.connect(this.token, listener);
    }

    @Override
    public String toString() {
        return "ProtectSession[token=<redacted>]";
    }
}
