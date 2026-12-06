package hosting.play.agent.tunnel.session;

import java.net.InetSocketAddress;

/**
 * A validated request from central to link a session to a local service
 * @author polar
 */
record SessionRequest(String session, String kind, String token, InetSocketAddress worker) {}
