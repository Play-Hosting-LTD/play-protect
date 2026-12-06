package hosting.play.agent.voicechat;

import de.maxhenkel.voicechat.api.RawUdpPacket;
import de.maxhenkel.voicechat.api.VoicechatSocket;
import hosting.play.agent.voice.VoiceChat;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.net.UnknownHostException;
import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * Wraps the socket Simple Voice Chat listens on
 * @author santio
 */
final class TrackedVoicechatSocket implements VoicechatSocket {
    private volatile @Nullable InetSocketAddress address;

    private final VoicechatSocket delegate;

    TrackedVoicechatSocket(VoicechatSocket delegate) {
        this.delegate = delegate;
    }

    @Override
    public void open(int port, String bindAddress) throws Exception {
        this.delegate.open(port, bindAddress);

        final InetSocketAddress address = new InetSocketAddress(this.reachableHost(bindAddress), this.delegate.getLocalPort());
        this.address = address;

        VoiceChat.instance().started(address);
    }

    @Override
    public RawUdpPacket read() throws Exception {
        return this.delegate.read();
    }

    @Override
    public void send(byte[] data, SocketAddress address) throws Exception {
        this.delegate.send(data, address);
    }

    @Override
    public int getLocalPort() {
        return this.delegate.getLocalPort();
    }

    @Override
    public void close() {
        this.delegate.close();

        final @Nullable InetSocketAddress current = this.address;
        if (current != null) VoiceChat.instance().stopped(current);
    }

    @Override
    public boolean isClosed() {
        return this.delegate.isClosed();
    }

    private InetAddress reachableHost(@Nullable String bindAddress) {
        final InetAddress loopback = InetAddress.getLoopbackAddress();
        if (bindAddress == null || bindAddress.isBlank() || bindAddress.equals("*")) return loopback;

        try {
            final InetAddress bound = InetAddress.getByName(bindAddress);
            return bound.isAnyLocalAddress() ? loopback : bound;
        } catch (UnknownHostException error) {
            return loopback;
        }
    }
}
