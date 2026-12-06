package hosting.play.agent.protect;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.WebSocket;
import java.net.http.WebSocketHandshakeException;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * A client for the agent endpoints of the Play Hosting Protect API
 * @author santio
 */
public final class ProtectClient implements AutoCloseable {
    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(10);
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(15);
    private static final Duration CLOSE_TIMEOUT = Duration.ofSeconds(2);

    private final HttpClient http = HttpClient.newBuilder()
        .connectTimeout(CONNECT_TIMEOUT)
        .followRedirects(HttpClient.Redirect.NEVER)
        .build();

    private final String baseUrl;
    private final String userAgent;

    public ProtectClient(String baseUrl, String userAgent) {
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.userAgent = userAgent;
    }

    /**
     * Creates a new anonymous tunnel, used when the agent has no token yet
     * @param ttl the hours protect keeps the tunnel once the agent stops using it
     * @return the created tunnel, including its token
     */
    public CompletableFuture<CreatedTunnel> createTunnel(int ttl) {
        final JsonObject body = new JsonObject();
        body.addProperty("ttl", ttl);

        final HttpRequest.Builder request = this.request("/agent", null)
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(Json.gson().toJson(body)));

        return this.send(request, CreatedTunnel.class);
    }

    /**
     * Fetches the tunnel the token belongs to
     * @param token the tunnel token
     * @return the tunnel the token belongs to
     */
    public CompletableFuture<TunnelInfo> tunnel(String token) {
        return this.send(this.request("/agent", token).GET(), TunnelResponse.class)
            .thenApply(TunnelResponse::tunnel);
    }

    /**
     * Requests a fresh join token and the address of central, must be called before every connection to central
     * @param token the tunnel token
     * @return the issued join token
     */
    public CompletableFuture<JoinToken> join(String token) {
        final HttpRequest.Builder request = this.request("/agent/join", token)
            .POST(HttpRequest.BodyPublishers.noBody());

        return this.send(request, JoinToken.class);
    }

    /**
     * Requests a link to the tunnel's dashboard page and allows for claiming the tunnel
     * @param token the tunnel token
     * @return the link to open in a browser
     */
    public CompletableFuture<ClaimLink> claim(String token) {
        final HttpRequest.Builder request = this.request("/agent/claim", token)
            .POST(HttpRequest.BodyPublishers.noBody());

        return this.send(request, ClaimResponse.class)
            .thenApply(response -> new ClaimLink(this.link(response.path()), response.claimed()));
    }

    /**
     * constructs a link from our base url
     * @param path the path to append to the base url
     * @return the final link
     * @throws IllegalArgumentException if the link leaves our base url
     */
    private String link(String path) {
        final URI base = URI.create(this.baseUrl);
        final URI link = URI.create(this.baseUrl + path);

        final boolean own = base.getScheme().equalsIgnoreCase(link.getScheme())
            && base.getHost().equalsIgnoreCase(link.getHost())
            && base.getPort() == link.getPort()
            && link.getRawUserInfo() == null;

        if (!own) throw new IllegalArgumentException("play protect sent a link that isn't on its base url");
        return link.toASCIIString();
    }

    /**
     * Opens the agent websocket, protect keeps the tunnel alive for as long as it stays open
     * @param token the tunnel token
     * @param listener the listener receiving the messages protect sends
     * @return the opened websocket, failing with a {@link ProtectException} if protect refused the connection
     */
    public CompletableFuture<WebSocket> connect(String token, WebSocket.Listener listener) {
        final URI uri = URI.create(this.baseUrl.replaceFirst("^http", "ws") + "/agent/ws");

        return this.http.newWebSocketBuilder()
            .connectTimeout(CONNECT_TIMEOUT)
            .header("Authorization", "Bearer " + token)
            .header("User-Agent", this.userAgent)
            .buildAsync(uri, listener)
            .exceptionallyCompose(error -> CompletableFuture.failedFuture(this.refused(error)));
    }

    @Override
    public void close() {
        this.http.shutdown();

        try {
            if (!this.http.awaitTermination(CLOSE_TIMEOUT)) this.http.shutdownNow();
        } catch (InterruptedException error) {
            this.http.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }

    private HttpRequest.Builder request(String path, @Nullable String token) {
        final HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(this.baseUrl + path))
            .timeout(REQUEST_TIMEOUT)
            .header("Accept", "application/json")
            .header("User-Agent", this.userAgent);

        if (token != null) builder.header("Authorization", "Bearer " + token);

        return builder;
    }

    private <T> CompletableFuture<T> send(HttpRequest.Builder request, Class<T> type) {
        return this.http.sendAsync(request.build(), HttpResponse.BodyHandlers.ofString())
            .thenApply(response -> this.parse(response, type));
    }

    private <T> T parse(HttpResponse<String> response, Class<T> type) {
        final int status = response.statusCode();
        if (status < 200 || status >= 300) {
            throw new ProtectException(status, this.errorMessage(response.body(), status));
        }

        try {
            final @Nullable T body = Json.gson().fromJson(response.body(), type);
            if (body == null) throw new ProtectException(status, "protect returned an empty response");

            return body;
        } catch (JsonParseException error) {
            throw new ProtectException(status, "protect returned an invalid response");
        }
    }

    private Throwable refused(Throwable error) {
        if (!(ProtectException.unwrap(error) instanceof WebSocketHandshakeException handshake)) return error;

        final HttpResponse<?> response = handshake.getResponse();
        final String body = response.body() instanceof String text ? text : "";

        return new ProtectException(response.statusCode(), this.errorMessage(body, response.statusCode()));
    }

    private String errorMessage(String body, int status) {
        try {
            final @Nullable JsonObject object = Json.gson().fromJson(body, JsonObject.class);
            final @Nullable JsonElement message = object == null ? null : object.get("message");
            if (message != null && message.isJsonPrimitive()) return message.getAsString();
        } catch (JsonParseException ignored) {
        }

        return "protect answered with status " + status;
    }

    /**
     * The response of {@code GET /agent}
     * @param tunnel the tunnel the token belongs to
     * @author santio
     */
    private record TunnelResponse(TunnelInfo tunnel) {}

    /**
     * The response of {@code POST /agent/claim}
     * @param claimed whether the tunnel already belongs to an account
     * @param path the dashboard path to open, relative to the base api url
     * @author santio
     */
    private record ClaimResponse(boolean claimed, String path) {}
}
