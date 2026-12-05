package hosting.play.agent.platform;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import java.io.IOException;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.PosixFilePermissions;
import org.checkerframework.checker.nullness.qual.Nullable;
import org.slf4j.Logger;

/**
 * Stores agent data inside of {@code .play/data.json}
 * @author santio
 */
public class FileStorage implements AgentStorage {
    private static final String DEFAULT_API_URL = "https://tunnel.play.hosting";
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    private @Nullable Data data;

    private final Path file;
    private final Logger logger;

    public FileStorage(Path directory, Logger logger) {
        this.file = directory.resolve(".play").resolve("data.json");
        this.logger = logger;
    }

    @Override
    public synchronized String apiUrl() {
        final @Nullable String apiUrl = this.data().apiUrl();
        if (apiUrl == null || apiUrl.isBlank()) return DEFAULT_API_URL;

        return apiUrl.trim();
    }

    @Override
    public synchronized @Nullable String token() {
        final @Nullable String token = this.data().token();
        if (token == null || token.isBlank()) return null;

        return token.trim();
    }

    @Override
    public synchronized void saveToken(String token) {
        this.save(new Data(this.apiUrl(), token, this.data().enabled()));
    }

    @Override
    public synchronized void clearToken() {
        this.save(new Data(this.apiUrl(), null, this.data().enabled()));
    }

    @Override
    public synchronized boolean enabled() {
        return this.data().enabled();
    }

    @Override
    public synchronized void saveEnabled(boolean enabled) {
        this.save(new Data(this.apiUrl(), this.data().token(), enabled));
    }

    @Override
    public synchronized void reload() {
        this.data = null;
    }

    private Data data() {
        if (this.data == null) this.data = this.read();
        return this.data;
    }

    private Data read() {
        if (!Files.isRegularFile(this.file)) return Data.EMPTY;

        try {
            final @Nullable Data stored = GSON.fromJson(Files.readString(this.file), Data.class);
            return stored == null ? Data.EMPTY : stored;
        } catch (IOException | JsonParseException error) {
            this.logger.warn("Failed to read the tunnel data from {}", this.file, error);
            return Data.EMPTY;
        }
    }

    private void save(Data data) {
        this.data = data;

        try {
            this.write(data);
        } catch (IOException error) {
            this.logger.warn("Failed to save the tunnel data to {}, it will only be held in memory", this.file, error);
        }
    }

    private void write(Data data) throws IOException {
        Files.createDirectories(this.file.getParent());

        final Path temporary = Files.createTempFile(this.file.getParent(), "data", ".tmp");

        // some garbage
        if (FileSystems.getDefault().supportedFileAttributeViews().contains("posix")) {
            Files.setPosixFilePermissions(temporary, PosixFilePermissions.fromString("rw-------"));
        }

        Files.writeString(temporary, GSON.toJson(data));
        Files.move(temporary, this.file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    }

    private record Data(@Nullable String apiUrl, @Nullable String token, boolean enabled) {
        private static final Data EMPTY = new Data(null, null, false);
    }
}
