package hosting.play.agent.api;

import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * A message sun sends over the agent websocket, unknown types should be ignored
 * @param type the type of the message, such as {@code hello} or {@code updated}
 * @param tunnel the current tunnel, sent with {@code hello} and {@code updated}
 * @author santio
 */
public record SunMessage(@Nullable String type, @Nullable TunnelInfo tunnel) {}
