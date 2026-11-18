package hosting.play.agent.protocol.message;

import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * Sent by a PoP that is shutting down or restarting
 * @param reason why the PoP is going away
 * @author santio
 */
public record GoAway(@Nullable String reason) {}
