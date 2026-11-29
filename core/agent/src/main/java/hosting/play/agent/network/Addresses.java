package hosting.play.agent.network;

import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.UnknownHostException;
import lombok.experimental.UtilityClass;

/**
 * Parses {@code host:port} addresses as sent by protect and the DSP protocol, including bracketed IPv6 hosts
 * @author santio
 */
@UtilityClass
public class Addresses {
    private static final int MAX_PORT = 65_535;

    /**
     * Parses an address without resolving it, leaving the lookup to the connection that dials it
     * @param address the address, for example {@code example.com:25565} or {@code [2001:db8::1]:25565}
     * @return the unresolved address
     * @throws IllegalArgumentException if the address is malformed
     */
    public static InetSocketAddress unresolved(String address) {
        final int separator = address.lastIndexOf(':');
        if (separator <= 0 || separator == address.length() - 1) {
            throw new IllegalArgumentException("missing port in address " + address);
        }

        final String host = host(address.substring(0, separator));
        final int port = port(address.substring(separator + 1));

        return InetSocketAddress.createUnresolved(host, port);
    }

    /**
     * Parses an address with an IP literal as its host
     * @param address the address, for example {@code 198.51.100.77:51234} or {@code [2001:db8::1]:51234}
     * @return the resolved address
     * @throws IllegalArgumentException if the address is malformed
     * @throws UnknownHostException if the host could not be resolved
     */
    public static InetSocketAddress resolved(String address) throws UnknownHostException {
        final InetSocketAddress parsed = unresolved(address);
        final InetAddress host = InetAddress.getByName(parsed.getHostString());

        return new InetSocketAddress(host, parsed.getPort());
    }

    private static String host(String host) {
        final boolean bracketed = host.startsWith("[") && host.endsWith("]");
        final String unwrapped = bracketed ? host.substring(1, host.length() - 1) : host;

        if (unwrapped.isEmpty()) throw new IllegalArgumentException("missing host in address");
        if (!bracketed && unwrapped.contains(":")) throw new IllegalArgumentException("IPv6 hosts must be bracketed");

        return unwrapped;
    }

    private static int port(String port) {
        final int parsed = Integer.parseInt(port);
        if (parsed < 1 || parsed > MAX_PORT) throw new IllegalArgumentException("port out of range: " + parsed);

        return parsed;
    }
}
