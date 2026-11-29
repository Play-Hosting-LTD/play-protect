package hosting.play.agent.tunnel.session;

import java.net.InetSocketAddress;

/**
 * A validated request from central to link a player to the local server
 * @author polar
 */
record SessionRequest(String session, String token, InetSocketAddress worker, InetSocketAddress player) {}
