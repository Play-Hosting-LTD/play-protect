package hosting.play.agent.protocol;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.ByteBufUtil;
import io.netty.channel.ChannelHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.MessageToMessageEncoder;
import java.util.List;

/**
 * Wraps every buffer written to a data connection in a Packet frame, letting empty flush markers through untouched
 * @author santio
 */
@ChannelHandler.Sharable
public final class PacketEncoder extends MessageToMessageEncoder<ByteBuf> {
    public static final PacketEncoder INSTANCE = new PacketEncoder();

    private PacketEncoder() {}

    @Override
    protected void encode(ChannelHandlerContext ctx, ByteBuf packet, List<Object> out) {
        if (!packet.isReadable()) {
            out.add(packet.retain());
            return;
        }

        out.add(Frame.of(FrameType.PACKET, ByteBufUtil.getBytes(packet)));
    }
}
