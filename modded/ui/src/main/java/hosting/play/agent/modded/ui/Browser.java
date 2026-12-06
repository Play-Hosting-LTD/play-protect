package hosting.play.agent.modded.ui;

import gg.essential.universal.UDesktop;
import java.io.IOException;
import java.net.URI;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Stream;
import lombok.experimental.UtilityClass;

/**
 * a utility class to make interacting with the browser safer
 * @author polar
 */
@UtilityClass
public class Browser {
    private final Set<String> SCHEMES = Set.of("http", "https");
    private final List<String> OPENER = UDesktop.isMac() ? List.of("open")
        : UDesktop.isWindows() ? List.of("rundll32", "url.dll,FileProtocolHandler")
        : List.of("xdg-open");

    /**
     * opens a url in the player's browser
     * @param uri the link to open
     * @return whether the uri is a web link and we could open the player's browser
     */
    public boolean open(URI uri) {
        if (!web(uri)) return false;

        try {
            new ProcessBuilder(Stream.concat(OPENER.stream(), Stream.of(uri.toASCIIString())).toList()).start();
            return true;
        } catch (IOException ignored) {
            return false;
        }
    }

    private boolean web(URI uri) {
        return uri.getScheme() != null
            && SCHEMES.contains(uri.getScheme().toLowerCase(Locale.ROOT))
            && uri.getHost() != null;
    }
}
