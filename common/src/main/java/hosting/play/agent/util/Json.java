package hosting.play.agent.util;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import lombok.Getter;
import lombok.experimental.Accessors;
import lombok.experimental.UtilityClass;

/**
 * Holds the shared Gson instance used for the tunnel protocol and the sun API
 * @author santio
 */
@UtilityClass
public class Json {
    @Getter
    @Accessors(fluent = true)
    private static final Gson gson = new GsonBuilder().disableHtmlEscaping().create();
}
