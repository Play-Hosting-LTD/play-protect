package hosting.play.agent.network;

import io.netty.channel.ChannelHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.socket.DatagramPacket;
import io.netty.handler.codec.MessageToMessageDecoder;
import java.util.List;

/**
 * Unwraps the datagrams read from a connected datagram channel into their contents, so they can be piped like a stream
 * @author santio
 */
@ChannelHandler.Sharable
public final class DatagramContents extends MessageToMessageDecoder<DatagramPacket> {
    public static final DatagramContents INSTANCE = new DatagramContents();

    private DatagramContents() {}

    @Override
    protected void decode(ChannelHandlerContext ctx, DatagramPacket packet, List<Object> out) {
        out.add(packet.content().retain());
    }
}
