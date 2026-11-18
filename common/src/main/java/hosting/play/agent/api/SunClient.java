package hosting.play.agent.api;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import hosting.play.agent.util.Json;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * A client for the agent endpoints of the sun API
 * @author santio
 */
public final class SunClient implements AutoCloseable {
    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(10);
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(15);

    private final HttpClient http = HttpClient.newBuilder()
        .connectTimeout(CONNECT_TIMEOUT)
        .followRedirects(HttpClient.Redirect.NEVER)
        .build();

    private final String baseUrl;
    private final String userAgent;

    public SunClient(String baseUrl, String userAgent) {
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.userAgent = userAgent;
    }

    /**
     * Creates a new anonymous tunnel, used when the agent has no token yet
     * @return the created tunnel, including its token
     */
    public CompletableFuture<CreatedTunnel> createTunnel() {
        final HttpRequest.Builder request = this.request("/agent", null)
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString("{}"));

        return this.send(request, CreatedTunnel.class);
    }

    /**
     * Fetches the tunnel and the PoPs this agent should connect to
     * @param token the tunnel token
     * @return the details of the agent
     */
    public CompletableFuture<AgentDetails> details(String token) {
        return this.send(this.request("/agent", token).GET(), AgentDetails.class);
    }

    /**
     * Requests a ticket for a new control connection to a PoP
     * @param token the tunnel token
     * @param pop the id of the PoP
     * @return the issued ticket
     */
    public CompletableFuture<Ticket> ticket(String token, String pop) {
        final String path = "/agent/ticket/" + URLEncoder.encode(pop, StandardCharsets.UTF_8);
        final HttpRequest.Builder request = this.request(path, token)
            .POST(HttpRequest.BodyPublishers.noBody());

        return this.send(request, Ticket.class);
    }

    @Override
    public void close() {
        this.http.close();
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
            throw new SunException(status, this.errorMessage(response.body(), status));
        }

        try {
            final @Nullable T body = Json.gson().fromJson(response.body(), type);
            if (body == null) throw new SunException(status, "sun returned an empty response");

            return body;
        } catch (JsonParseException error) {
            throw new SunException(status, "sun returned an invalid response");
        }
    }

    private String errorMessage(String body, int status) {
        try {
            final @Nullable JsonObject object = Json.gson().fromJson(body, JsonObject.class);
            final @Nullable JsonElement message = object == null ? null : object.get("message");
            if (message != null && message.isJsonPrimitive()) return message.getAsString();
        } catch (JsonParseException ignored) {
        }

        return "sun answered with status " + status;
    }
}
