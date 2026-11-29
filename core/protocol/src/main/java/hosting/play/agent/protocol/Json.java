package hosting.play.agent.protocol;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import lombok.Getter;
import lombok.experimental.Accessors;
import lombok.experimental.UtilityClass;

/**
 * Holds the Gson instance this module reads and writes JSON with
 * @author santio
 */
@UtilityClass
class Json {
    @Getter
    @Accessors(fluent = true)
    private static final Gson gson = new GsonBuilder().disableHtmlEscaping().create();
}
