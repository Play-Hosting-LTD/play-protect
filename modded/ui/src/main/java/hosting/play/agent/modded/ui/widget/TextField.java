package hosting.play.agent.modded.ui.widget;

import gg.essential.elementa.components.input.UITextInput;
import hosting.play.agent.modded.ui.Layout;
import hosting.play.agent.modded.ui.style.TextStyle;
import hosting.play.agent.modded.ui.style.Theme;
import java.util.function.Consumer;
import kotlin.Unit;

/**
 * A single line text field
 * @author polar
 */
public final class TextField extends Surface {
    private static final float PADDING = 5F;
    private static final float HEIGHT = 20F;
    private static final TextStyle STYLE = TextStyle.BODY;

    private final UITextInput input;
    private final int maxLength;
    private Consumer<String> change = text -> {};
    private Consumer<String> submit = text -> {};

    public TextField(String placeholder, int maxLength) {
        this.maxLength = maxLength;
        this.setHeight(Layout.px(HEIGHT));
        this.focused(false);

        this.input = new UITextInput(placeholder, true);
        this.input.setX(Layout.px(PADDING));
        this.input.setY(Layout.centerText());
        this.input.setWidth(Layout.fillLess(PADDING * 2));
        this.input.setHeight(Layout.px(STYLE.height()));
        this.input.setColor(Theme.TEXT_HIGHLIGHT);
        STYLE.applyTo(this.input);
        this.addChild(this.input);

        this.onMouseClickConsumer(event -> this.input.grabWindowFocus());
        this.input.onFocus(component -> this.focused(true));
        this.input.onFocusLost(component -> this.focused(false));
        this.input.onUpdate(this::updated);
        this.input.onActivate(text -> {
            this.submit.accept(text);
            return Unit.INSTANCE;
        });
    }

    /**
     * @return the text in the field
     */
    public String value() {
        return this.input.getText();
    }

    public void clear() {
        this.input.setText("");
    }

    /**
     * @param change what to run with the new text whenever it changes
     */
    public void onChange(Consumer<String> change) {
        this.change = change;
    }

    /**
     * @param submit what to run with the text when enter is pressed
     */
    public void onSubmit(Consumer<String> submit) {
        this.submit = submit;
    }

    private Unit updated(String text) {
        if (text.length() > this.maxLength) {
            this.input.setText(text.substring(0, this.maxLength));
            return Unit.INSTANCE;
        }

        this.change.accept(text);
        return Unit.INSTANCE;
    }

    private Unit focused(boolean focused) {
        this.paint(Theme.INPUT, focused ? Theme.ACCENT : Theme.INPUT_OUTLINE);
        return Unit.INSTANCE;
    }
}
