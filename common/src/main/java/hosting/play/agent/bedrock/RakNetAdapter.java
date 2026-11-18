package hosting.play.agent.bedrock;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.ByteBufHolder;
import io.netty.channel.ChannelDuplexHandler;
import io.netty.channel.ChannelHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelPromise;

/**
 * Unwraps received RakNet messages into plain buffers, and swallows the empty buffers used to flush a channel before
 * closing it, which RakNet would otherwise send as an empty game packet
 * @author santio
 */
@ChannelHandler.Sharable
final class RakNetAdapter extends ChannelDuplexHandler {
    static final RakNetAdapter INSTANCE = new RakNetAdapter();

    private RakNetAdapter() {}

    @Override
    public void channelRead(ChannelHandlerContext ctx, Object msg) {
        if (!(msg instanceof ByteBufHolder holder)) {
            ctx.fireChannelRead(msg);
            return;
        }

        final ByteBuf content = holder.content().retain();
        holder.release();

        ctx.fireChannelRead(content);
    }

    @Override
    public void write(ChannelHandlerContext ctx, Object msg, ChannelPromise promise) {
        if (msg instanceof ByteBuf buffer && !buffer.isReadable()) {
            buffer.release();
            ctx.flush();
            promise.trySuccess();
            return;
        }

        ctx.write(msg, promise);
    }
}
