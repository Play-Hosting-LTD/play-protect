package hosting.play.agent.modded.tunnel;

import hosting.play.agent.platform.FileStorage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.slf4j.Logger;

/**
 * Handles the persistent data for the agent
 * @author santio
 */
public final class ModdedStorage extends FileStorage {

    /**
     * @param directory the directory holding the {@code .play} folder
     * @param logger the logger to report storage failures to
     */
    public ModdedStorage(Path directory, Logger logger) {
        super(directory, logger);
        this.migrate(directory.resolve(".play").resolve("token"), logger);
    }

    private void migrate(Path legacy, Logger logger) {
        if (!Files.isRegularFile(legacy)) return;

        try {
            final String token = Files.readString(legacy).trim();
            if (!token.isEmpty() && this.token() == null) this.saveToken(token);

            Files.delete(legacy);
        } catch (IOException error) {
            logger.warn("Failed to move the tunnel token from {}", legacy, error);
        }
    }
}
