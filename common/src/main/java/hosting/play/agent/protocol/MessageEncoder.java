package hosting.play.agent.protocol;

import hosting.play.agent.util.Json;
import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.EncoderException;
import io.netty.handler.codec.MessageToByteEncoder;
import java.nio.charset.StandardCharsets;

/**
 * Encodes DSP messages as a big-endian length followed by their UTF-8 JSON, other buffers pass through unchanged
 * @author santio
 */
@ChannelHandler.Sharable
public final class MessageEncoder extends MessageToByteEncoder<Message> {
    public static final MessageEncoder INSTANCE = new MessageEncoder();

    private MessageEncoder() {}

    @Override
    protected void encode(ChannelHandlerContext ctx, Message message, ByteBuf out) {
        final byte[] payload = Json.gson().toJson(message.toJson()).getBytes(StandardCharsets.UTF_8);
        if (payload.length > Dsp.MAX_MESSAGE_LENGTH) {
            throw new EncoderException("DSP message exceeds the size limit");
        }

        out.writeInt(payload.length);
        out.writeBytes(payload);
    }
}
