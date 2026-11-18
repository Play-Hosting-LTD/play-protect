package hosting.play.agent.protocol.message;

import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * Sent by the PoP right before it closes the control connection
 * @param code the error code
 * @param message a human readable description
 * @author santio
 */
public record ErrorMessage(@Nullable String code, @Nullable String message) {}
