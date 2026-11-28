package hosting.play.agent.protocol.message;

import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * Sent right before the other side closes the connection
 * @param code the error code
 * @param reason a human readable description
 * @author santio
 */
public record ErrorMessage(@Nullable String code, @Nullable String reason) {}
