package hosting.play.agent.tunnel;

import io.netty.buffer.ByteBufAllocator;
import io.netty.handler.ssl.SslContext;
import io.netty.handler.ssl.SslContextBuilder;
import io.netty.handler.ssl.SslHandler;
import io.netty.handler.ssl.SslProvider;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.util.ArrayList;
import java.util.List;
import javax.net.ssl.SSLEngine;
import javax.net.ssl.SSLException;
import javax.net.ssl.SSLParameters;
import lombok.Getter;
import lombok.experimental.Accessors;
import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * Verifies PoP certificates against the play.hosting PoP certificate authority, never the system trust store
 * @author santio
 */
public final class PopTrust {
    private static final String BUNDLED_AUTHORITY = "/pop-ca.pem";

    @Getter @Accessors(fluent = true)
    private final @Nullable String authority;
    private final SslContext context;

    private PopTrust(@Nullable String authority, SslContext context) {
        this.authority = authority;
        this.context = context;
    }

    /**
     * Creates the trust from the bundled authority and the authority sun returned
     * @param authority the PEM encoded authority from {@code GET /agent}, if any
     * @return the created trust
     * @throws GeneralSecurityException if no valid certificate authority is available
     */
    public static PopTrust create(@Nullable String authority) throws GeneralSecurityException {
        final List<X509Certificate> certificates = new ArrayList<>(bundledCertificates());
        if (authority != null && !authority.isBlank()) {
            certificates.addAll(parse(authority.getBytes(StandardCharsets.US_ASCII)));
        }

        if (certificates.isEmpty()) {
            throw new GeneralSecurityException("no PoP certificate authority is available");
        }

        try {
            final SslContext context = SslContextBuilder.forClient()
                .sslProvider(SslProvider.JDK)
                .protocols("TLSv1.3")
                .trustManager(certificates.toArray(X509Certificate[]::new))
                .build();

            return new PopTrust(authority, context);
        } catch (SSLException error) {
            throw new GeneralSecurityException("failed to create the PoP TLS context", error);
        }
    }

    /**
     * Creates a TLS handler that verifies the PoP certificate, including its hostname or IP SAN
     * @param allocator the allocator of the channel
     * @param host the host of the PoP, exactly as sun returned it
     * @param port the port of the PoP
     * @return the created handler
     */
    public SslHandler handler(ByteBufAllocator allocator, String host, int port) {
        final SSLEngine engine = this.context.newEngine(allocator, host, port);
        final SSLParameters parameters = engine.getSSLParameters();

        parameters.setEndpointIdentificationAlgorithm("HTTPS");
        engine.setSSLParameters(parameters);

        return new SslHandler(engine);
    }

    private static List<X509Certificate> bundledCertificates() throws GeneralSecurityException {
        try (final @Nullable InputStream stream = PopTrust.class.getResourceAsStream(BUNDLED_AUTHORITY)) {
            if (stream == null) return List.of();

            return parse(stream.readAllBytes());
        } catch (IOException error) {
            throw new GeneralSecurityException("failed to read the bundled PoP certificate authority", error);
        }
    }

    private static List<X509Certificate> parse(byte[] pem) throws GeneralSecurityException {
        final CertificateFactory factory = CertificateFactory.getInstance("X.509");

        return factory.generateCertificates(new ByteArrayInputStream(pem)).stream()
            .map(X509Certificate.class::cast)
            .toList();
    }
}
