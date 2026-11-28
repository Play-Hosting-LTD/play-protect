package hosting.play.agent.protocol;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.ByteToMessageDecoder;
import io.netty.handler.codec.CorruptedFrameException;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Decodes length-prefixed DSP messages, removing this handler switches the connection to raw mode and hands any
 * bytes read past the last message to the next handler
 * @author santio
 */
public final class MessageDecoder extends ByteToMessageDecoder {
    private static final int HEADER_LENGTH = 4;

    @Override
    protected void decode(ChannelHandlerContext ctx, ByteBuf in, List<Object> out) {
        if (in.readableBytes() < HEADER_LENGTH) return;

        final long length = in.getUnsignedInt(in.readerIndex());
        if (length < 1 || length > Dsp.MAX_MESSAGE_LENGTH) {
            throw new CorruptedFrameException("DSP message exceeds the size limit");
        }

        if (in.readableBytes() < HEADER_LENGTH + length) return;

        in.skipBytes(HEADER_LENGTH);

        final String content = in.readCharSequence((int) length, StandardCharsets.UTF_8).toString();
        final JsonObject object = this.parse(content);

        out.add(Message.parse(object));
    }

    private JsonObject parse(String content) {
        try {
            final JsonElement element = JsonParser.parseString(content);
            if (!element.isJsonObject()) throw new CorruptedFrameException("DSP message is not a JSON object");

            return element.getAsJsonObject();
        } catch (JsonParseException error) {
            throw new CorruptedFrameException("malformed DSP message", error);
        }
    }
}
