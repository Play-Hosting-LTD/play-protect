package hosting.play.agent.proxy;

import hosting.play.agent.platform.AgentStorage;
import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import org.checkerframework.checker.nullness.qual.Nullable;
import org.yaml.snakeyaml.DumperOptions;
import org.yaml.snakeyaml.Yaml;

/**
 * Stores the agent settings and tunnel token in the plugin's config.yml
 * @author polar
 */
final class YamlStorage implements AgentStorage {
    private static final String API_URL = "api-url";
    private static final String TOKEN = "token";
    private static final String DEFAULT_API_URL = "https://tunnel.play.hosting";

    private final Path file;
    private Map<String, Object> config;

    private YamlStorage(Path file) throws IOException {
        this.file = file;
        this.config = read(file);
    }

    /**
     * Loads the config from the data directory, writing the default one first if it is missing
     * @param dataDirectory the plugin's data directory
     */
    static YamlStorage load(Path dataDirectory) throws IOException {
        final Path file = dataDirectory.resolve("config.yml");

        if (Files.notExists(file)) {
            Files.createDirectories(dataDirectory);

            try (final InputStream defaults = Objects.requireNonNull(YamlStorage.class.getResourceAsStream("/config.yml"))) {
                Files.copy(defaults, file);
            }
        }

        return new YamlStorage(file);
    }

    @Override
    public synchronized String apiUrl() {
        return this.config.get(API_URL) instanceof String url && !url.isBlank() ? url : DEFAULT_API_URL;
    }

    @Override
    public synchronized @Nullable String token() {
        if (!(this.config.get(TOKEN) instanceof String token) || token.isBlank()) return null;

        return token.trim();
    }

    @Override
    public synchronized void saveToken(String token) {
        this.config.put(TOKEN, token);

        try {
            Files.writeString(this.file, yaml().dump(this.config));
        } catch (IOException error) {
            throw new UncheckedIOException(error);
        }
    }

    @Override
    public synchronized void clearToken() {
        this.saveToken("");
    }

    @Override
    public synchronized void reload() {
        try {
            this.config = read(this.file);
        } catch (IOException error) {
            throw new UncheckedIOException(error);
        }
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> read(Path file) throws IOException {
        try (final Reader reader = Files.newBufferedReader(file)) {
            final @Nullable Object loaded = yaml().load(reader);
            return loaded instanceof Map<?, ?> map ? new LinkedHashMap<>((Map<String, Object>) map) : new LinkedHashMap<>();
        }
    }

    private static Yaml yaml() {
        final DumperOptions options = new DumperOptions();
        options.setDefaultFlowStyle(DumperOptions.FlowStyle.BLOCK);

        return new Yaml(options);
    }
}
