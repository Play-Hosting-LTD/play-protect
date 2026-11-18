package hosting.play.agent.protocol;

import io.netty.buffer.Unpooled;
import io.netty.channel.ChannelHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.CorruptedFrameException;
import io.netty.handler.codec.MessageToMessageDecoder;
import java.util.List;

/**
 * Unwraps the Packet frames of a data connection into buffers, rejecting any other frame
 * @author santio
 */
@ChannelHandler.Sharable
public final class PacketDecoder extends MessageToMessageDecoder<Frame> {
    public static final PacketDecoder INSTANCE = new PacketDecoder();

    private PacketDecoder() {}

    @Override
    protected void decode(ChannelHandlerContext ctx, Frame frame, List<Object> out) {
        if (frame.type() != FrameType.PACKET) {
            throw new CorruptedFrameException("expected a packet frame, got 0x%02x".formatted(frame.code()));
        }

        out.add(Unpooled.wrappedBuffer(frame.payload()));
    }
}
