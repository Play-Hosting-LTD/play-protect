package hosting.play.agent.protocol.message;

import com.google.gson.JsonElement;
import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * The payload of ping and pong messages, a pong echoes the nonce of the ping it answers
 * @param nonce the opaque nonce of the ping, or null if it had none
 * @author santio
 */
public record Heartbeat(@Nullable JsonElement nonce) {}
