package hosting.play.agent.tunnel;

import hosting.play.agent.platform.PlayerCount;
import hosting.play.agent.protect.ProtectSession;
import io.netty.channel.EventLoop;
import java.util.concurrent.CompletionStage;
import java.util.function.Supplier;
import org.slf4j.Logger;

/**
 * What the connections of an authenticated agent share
 * @param players counts the players online, called on the event loop
 * @author polar
 */
public record TunnelContext(
    Logger logger,
    EventLoop loop,
    ProtectSession protect,
    TunnelEvents events,
    Supplier<CompletionStage<PlayerCount>> players
) {}
