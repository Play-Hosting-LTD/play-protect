package hosting.play.agent.modded.ui;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;

/**
 * The state of a single line text field, edited at its end
 * @author santio
 */
@Accessors(fluent = true)
@RequiredArgsConstructor
public final class TextInput {
    @Getter private String value = "";
    private boolean submitted;

    private final int maxLength;

    public void clear() {
        this.value = "";
    }

    /**
     * Appends text to the field, dropping control characters and anything past the maximum length
     * @param text the text to append
     */
    public void type(String text) {
        final StringBuilder builder = new StringBuilder(this.value);

        text.codePoints()
            .filter(codePoint -> !Character.isISOControl(codePoint))
            .forEach(builder::appendCodePoint);

        this.value = builder.length() > this.maxLength ? builder.substring(0, this.maxLength) : builder.toString();
    }

    /**
     * @param key the key that was pressed
     * @param platform the platform to access the clipboard through
     * @return whether the key was handled
     */
    public boolean press(Key key, UiPlatform platform) {
        switch (key) {
            case BACKSPACE -> this.value = this.value.isEmpty() ? "" : this.value.substring(0, this.value.length() - 1);
            case DELETE_WORD -> this.value = this.value.substring(0, this.value.stripTrailing().lastIndexOf(' ') + 1);
            case PASTE -> this.type(platform.clipboard());
            case COPY -> platform.clipboard(this.value);
            case CUT -> this.cut(platform);
            case ENTER -> this.submitted = true;
            default -> {
                return false;
            }
        }

        return true;
    }

    /**
     * @return whether enter was pressed since this was last called
     */
    public boolean takeSubmit() {
        final boolean result = this.submitted;
        this.submitted = false;

        return result;
    }

    private void cut(UiPlatform platform) {
        platform.clipboard(this.value);
        this.clear();
    }
}
