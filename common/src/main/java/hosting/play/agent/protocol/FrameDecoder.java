package hosting.play.agent.protocol;

import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.ByteToMessageDecoder;
import io.netty.handler.codec.CorruptedFrameException;
import java.util.List;

/**
 * Decodes length-prefixed tunnel frames, removing this handler switches the connection to raw mode
 * @author santio
 */
public final class FrameDecoder extends ByteToMessageDecoder {
    private static final int HEADER_LENGTH = 4;

    @Override
    protected void decode(ChannelHandlerContext ctx, ByteBuf in, List<Object> out) {
        if (in.readableBytes() < HEADER_LENGTH + 1) return;

        final long length = in.getUnsignedInt(in.readerIndex());
        final byte code = in.getByte(in.readerIndex() + HEADER_LENGTH);
        if (length < 1 || length > limit(code) + 1L) {
            throw new CorruptedFrameException("tunnel frame exceeds the size limit");
        }

        if (in.readableBytes() < HEADER_LENGTH + length) return;

        in.skipBytes(HEADER_LENGTH + 1);

        final byte[] payload = new byte[(int) length - 1];
        in.readBytes(payload);

        out.add(new Frame(code, payload));
    }

    private static int limit(byte code) {
        return code == FrameType.PACKET.code() ? Protocol.MAX_PACKET_PAYLOAD : Protocol.MAX_JSON_PAYLOAD;
    }
}
