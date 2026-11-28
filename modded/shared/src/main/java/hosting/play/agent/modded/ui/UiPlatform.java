package hosting.play.agent.modded.ui;

/**
 * The services the interface needs from the game, implemented for each Minecraft version
 * @author santio
 */
public interface UiPlatform {

    /**
     * @param key the translation key
     * @param arguments the arguments to format into the translation
     * @return the translated text in the player's language
     */
    String translate(String key, Object... arguments);

    /**
     * @return the text currently on the clipboard
     */
    String clipboard();

    /**
     * @param text the text to put on the clipboard
     */
    void clipboard(String text);

    /**
     * Closes the screen the interface is shown on
     */
    void close();
}
