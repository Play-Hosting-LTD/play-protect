package hosting.play.agent.modded.tunnel;

import hosting.play.agent.platform.AgentStorage;
import java.io.IOException;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.PosixFilePermissions;
import org.checkerframework.checker.nullness.qual.Nullable;
import org.slf4j.Logger;

/**
 * Stores the tunnel token in {@code .play/token} inside the game directory, so every world reuses the same tunnel
 * @author santio
 */
public final class FileStorage implements AgentStorage {
    private static final String API_URL = "https://tunnel.play.hosting";

    private volatile @Nullable String token;

    private final Path file;
    private final Logger logger;

    /**
     * @param gameDirectory the game directory the launcher started the game in, usually {@code .minecraft}
     * @param logger the logger to report storage failures to
     */
    public FileStorage(Path gameDirectory, Logger logger) {
        this.file = gameDirectory.resolve(".play").resolve("token");
        this.logger = logger;
    }

    @Override
    public String apiUrl() {
        return API_URL;
    }

    @Override
    public synchronized @Nullable String token() {
        if (this.token != null) return this.token;
        if (!Files.isRegularFile(this.file)) return null;

        try {
            final String stored = Files.readString(this.file).trim();
            this.token = stored.isEmpty() ? null : stored;

            return this.token;
        } catch (IOException error) {
            this.logger.warn("Failed to read the tunnel token from {}", this.file, error);
            return null;
        }
    }

    @Override
    public synchronized void saveToken(String token) {
        this.token = token;

        try {
            this.write(token);
        } catch (IOException error) {
            this.logger.warn("Failed to save the tunnel token to {}, it is only kept until the game closes", this.file, error);
        }
    }

    @Override
    public synchronized void clearToken() {
        this.token = null;

        try {
            Files.deleteIfExists(this.file);
        } catch (IOException error) {
            this.logger.warn("Failed to delete the tunnel token at {}", this.file, error);
        }
    }

    private void write(String token) throws IOException {
        Files.createDirectories(this.file.getParent());

        final Path temporary = Files.createTempFile(this.file.getParent(), "token", ".tmp");

        if (FileSystems.getDefault().supportedFileAttributeViews().contains("posix")) {
            Files.setPosixFilePermissions(temporary, PosixFilePermissions.fromString("rw-------"));
        }

        Files.writeString(temporary, token);
        Files.move(temporary, this.file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    }
}
