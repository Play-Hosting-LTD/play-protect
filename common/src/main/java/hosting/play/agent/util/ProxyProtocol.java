package hosting.play.agent.util;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.ByteBufAllocator;
import java.net.InetSocketAddress;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.UtilityClass;

/**
 * Encodes PROXY protocol v2 headers, used to pass the player address to local servers that trust the agent
 * @author santio
 */
@UtilityClass
public class ProxyProtocol {
    private static final byte[] SIGNATURE = {0x0D, 0x0A, 0x0D, 0x0A, 0x00, 0x0D, 0x0A, 0x51, 0x55, 0x49, 0x54, 0x0A};
    private static final int VERSION_PROXY = 0x21;
    private static final int FAMILY_INET = 0x10;
    private static final int FAMILY_INET6 = 0x20;
    private static final int INET_LENGTH = 12;
    private static final int INET6_LENGTH = 36;

    /**
     * Encodes a PROXY header, mapping IPv4 addresses into IPv6 if only one side is IPv6
     * @param allocator the allocator to create the header with
     * @param source the resolved address of the player
     * @param destination the resolved address of the local server
     * @param transport the transport the header is sent over
     * @return the encoded header
     */
    public static ByteBuf header(ByteBufAllocator allocator, InetSocketAddress source, InetSocketAddress destination, Transport transport) {
        final byte[] sourceAddress = source.getAddress().getAddress();
        final byte[] destinationAddress = destination.getAddress().getAddress();
        final boolean inet = sourceAddress.length == 4 && destinationAddress.length == 4;

        final ByteBuf header = allocator.buffer(SIGNATURE.length + 4 + INET6_LENGTH);
        header.writeBytes(SIGNATURE);
        header.writeByte(VERSION_PROXY);
        header.writeByte((inet ? FAMILY_INET : FAMILY_INET6) | transport.code());
        header.writeShort(inet ? INET_LENGTH : INET6_LENGTH);
        header.writeBytes(inet ? sourceAddress : inet6(sourceAddress));
        header.writeBytes(inet ? destinationAddress : inet6(destinationAddress));
        header.writeShort(source.getPort());
        header.writeShort(destination.getPort());

        return header;
    }

    private static byte[] inet6(byte[] address) {
        if (address.length == 16) return address;

        final byte[] mapped = new byte[16];
        mapped[10] = (byte) 0xFF;
        mapped[11] = (byte) 0xFF;
        System.arraycopy(address, 0, mapped, 12, 4);

        return mapped;
    }

    /**
     * The transport protocol a PROXY header describes
     * @author santio
     */
    @Getter
    @Accessors(fluent = true)
    @RequiredArgsConstructor
    public enum Transport {
        STREAM(0x01),
        DATAGRAM(0x02),
        ;

        private final int code;
    }
}
