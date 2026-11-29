package hosting.play.agent.modded;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.Properties;
import lombok.experimental.UtilityClass;
import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * Identifiers shared by every Minecraft version of the play.hosting mod
 * @author santio
 */
@UtilityClass
public class PlayHostingMod {
    public final String MOD_ID = "playhosting";
    public final String VERSION = readVersion();

    private String readVersion() {
        final Properties properties = new Properties();

        try (final @Nullable InputStream stream = PlayHostingMod.class.getResourceAsStream("/playhosting.properties")) {
            if (stream != null) properties.load(stream);
        } catch (IOException error) {
            throw new UncheckedIOException("Failed to read the play.hosting mod properties", error);
        }

        return properties.getProperty("version", "unknown");
    }
}
