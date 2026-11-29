package hosting.play.agent.modded.ui.widget;

import gg.essential.elementa.UIComponent;
import gg.essential.elementa.components.ScrollComponent;
import gg.essential.elementa.components.UIBlock;
import gg.essential.elementa.components.UIContainer;
import gg.essential.elementa.constraints.SiblingConstraint;
import hosting.play.agent.modded.ui.Layout;
import hosting.play.agent.modded.ui.style.Theme;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * A scrolling list that keeps each row by key across updates, so hover and confirm state survive refreshes
 * @author polar
 */
public final class KeyedRows<K, T> extends UIContainer {
    private static final float SCROLLBAR_WIDTH = 3F;
    private static final float SCROLLBAR_GAP = 4F;

    private final ScrollComponent scroll = new ScrollComponent("", 0F, Theme.TEXT_MUTED, false, true);
    private final Map<K, Row<T>> rows = new HashMap<>();
    private List<K> order = List.of();
    private String empty = "";

    private final Function<T, K> key;
    private final Function<T, Row<T>> factory;
    private final float rowHeight;

    public KeyedRows(Function<T, K> key, Function<T, Row<T>> factory, float rowHeight) {
        this.key = key;
        this.factory = factory;
        this.rowHeight = rowHeight;

        this.scroll.setWidth(Layout.fillLess(SCROLLBAR_WIDTH + SCROLLBAR_GAP));
        this.scroll.setHeight(Layout.fraction(1F));
        this.addChild(this.scroll);

        final UIContainer track = new UIContainer();
        track.setX(Layout.fromEnd(SCROLLBAR_WIDTH));
        track.setWidth(Layout.px(SCROLLBAR_WIDTH));
        track.setHeight(Layout.fraction(1F));
        this.addChild(track);

        final UIBlock grip = new UIBlock(Theme.SCROLLBAR);
        grip.setWidth(Layout.fraction(1F));
        track.addChild(grip);

        this.scroll.setVerticalScrollBarComponent(grip, true);
    }

    /**
     * Shows the items in order, reusing existing rows
     */
    public void show(List<T> items, String empty) {
        final List<K> keys = new ArrayList<>(items.size());

        for (final T item : items) {
            final K current = this.key.apply(item);
            keys.add(current);
            this.row(current, item).update(item);
        }

        this.rows.keySet().retainAll(keys);
        if (!empty.equals(this.empty)) {
            this.empty = empty;
            this.scroll.setEmptyText(empty);
        }

        if (keys.equals(this.order)) return;

        this.order = List.copyOf(keys);
        this.scroll.setChildren(keys.stream().<UIComponent>map(this.rows::get).toList());
    }

    private Row<T> row(K current, T item) {
        final @Nullable Row<T> existing = this.rows.get(current);
        if (existing != null) return existing;

        final Row<T> created = this.factory.apply(item);
        created.setY(new SiblingConstraint());
        created.setWidth(Layout.fraction(1F));
        created.setHeight(Layout.px(this.rowHeight));

        this.rows.put(current, created);
        return created;
    }

    /**
     * A row of a {@link KeyedRows} list, laid out by the list
     * @param <T> the item the row shows
     * @author polar
     */
    public abstract static class Row<T> extends UIContainer {

        /**
         * @param item the latest version of the item the row shows
         */
        public abstract void update(T item);
    }
}
