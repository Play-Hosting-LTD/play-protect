package hosting.play.agent.protocol;

import hosting.play.agent.protocol.message.Hello;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.ChannelFutureListener;
import io.netty.channel.ChannelHandlerContext;
import java.time.Duration;
import lombok.experimental.UtilityClass;

/**
 * Constants defined by version 1 of the DSP tunneling protocol
 * @author santio
 */
@UtilityClass
public class Dsp {
    public static final int MAX_MESSAGE_LENGTH = 256 * 1024;

    public static final Duration HEARTBEAT_INTERVAL = Duration.ofSeconds(15);
    public static final Duration IDLE_TIMEOUT = Duration.ofSeconds(45);
    public static final Duration HELLO_TIMEOUT = Duration.ofSeconds(15);

    public static final String KIND_PLAYER = "player";

    private static final byte[] PREAMBLE = {0x00, 0x44, 0x53, 0x50, 0x01};

    /**
     * Creates the preamble every connection opened by the agent starts with
     * @return a new buffer holding the preamble
     */
    public static ByteBuf preamble() {
        return Unpooled.wrappedBuffer(PREAMBLE.clone());
    }

    /**
     * Starts a connection opened by the agent, sending the preamble followed by a hello, closing it if either fails
     * @param ctx the context of the connection
     * @param token the token authenticating the connection
     */
    public static void greet(ChannelHandlerContext ctx, String token) {
        ctx.write(preamble()).addListener(ChannelFutureListener.CLOSE_ON_FAILURE);
        ctx.writeAndFlush(Message.of(MessageType.HELLO, new Hello(token)))
            .addListener(ChannelFutureListener.CLOSE_ON_FAILURE);
    }
}
