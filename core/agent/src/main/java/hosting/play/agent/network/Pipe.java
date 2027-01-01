package hosting.play.agent.network;

import io.netty.buffer.Unpooled;
import io.netty.channel.Channel;
import io.netty.channel.ChannelFutureListener;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import io.netty.util.ReferenceCountUtil;
import lombok.RequiredArgsConstructor;

/**
 * Forwards everything read from one channel to its peer, pausing reads while the peer is not writable
 * @author santio
 */
@RequiredArgsConstructor
public final class Pipe extends ChannelInboundHandlerAdapter {
    private final Channel peer;

    /**
     * Closes a channel once everything written to it has been flushed
     * @param channel the channel to close
     */
    public static void closeOnFlush(Channel channel) {
        if (!channel.isActive()) {
            channel.close();
            return;
        }

        channel.writeAndFlush(Unpooled.EMPTY_BUFFER).addListener(ChannelFutureListener.CLOSE);
    }

    @Override
    public void channelRead(ChannelHandlerContext ctx, Object msg) {
        if (!this.peer.isActive()) {
            ReferenceCountUtil.release(msg);
            ctx.close();
            return;
        }

        this.peer.write(msg).addListener(ChannelFutureListener.CLOSE_ON_FAILURE);

        if (!this.peer.isWritable()) {
            ctx.channel().config().setAutoRead(false);
            this.peer.flush();
        }
    }

    @Override
    public void channelReadComplete(ChannelHandlerContext ctx) {
        this.peer.flush();
    }

    @Override
    public void channelWritabilityChanged(ChannelHandlerContext ctx) {
        final Channel channel = ctx.channel();
        this.peer.eventLoop().execute(() -> this.peer.config().setAutoRead(channel.isWritable()));

        ctx.fireChannelWritabilityChanged();
    }

    @Override
    public void channelInactive(ChannelHandlerContext ctx) {
        closeOnFlush(this.peer);
    }

    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) {
        ctx.close();
    }
}
