package hosting.play.agent.tunnel;

import hosting.play.agent.protect.ProtectSession;
import io.netty.channel.EventLoop;
import org.slf4j.Logger;

/**
 * What the connections of an authenticated agent share
 * @author polar
 */
public record TunnelContext(Logger logger, EventLoop loop, ProtectSession protect, TunnelEvents events) {}
