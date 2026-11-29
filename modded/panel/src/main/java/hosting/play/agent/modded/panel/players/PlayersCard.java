package hosting.play.agent.modded.panel.players;

import gg.essential.elementa.components.UIBlock;
import gg.essential.elementa.components.UIContainer;
import gg.essential.elementa.constraints.PixelConstraint;
import gg.essential.elementa.constraints.SiblingConstraint;
import hosting.play.agent.modded.host.WorldHost;
import hosting.play.agent.modded.host.WorldSnapshot;
import hosting.play.agent.modded.ui.Layout;
import hosting.play.agent.modded.ui.PlayerFaces;
import hosting.play.agent.modded.ui.Presence;
import hosting.play.agent.modded.ui.Translations;
import hosting.play.agent.modded.ui.style.ButtonStyle;
import hosting.play.agent.modded.ui.style.TextStyle;
import hosting.play.agent.modded.ui.style.Theme;
import hosting.play.agent.modded.ui.widget.Button;
import hosting.play.agent.modded.ui.widget.Card;
import hosting.play.agent.modded.ui.widget.Text;
import hosting.play.agent.modded.ui.widget.TextField;
import java.util.EnumMap;
import java.util.Map;
import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * The card listing players, the whitelist or the ban list
 * @author polar
 */
public final class PlayersCard extends Card {
    private static final float PADDING = 8F;
    private static final float HEADER_HEIGHT = 32F;
    private static final float SEARCH_WIDTH = 96F;
    private static final int NAME_LENGTH = 16;

    private final Text title = new Text(TextStyle.BODY, "", Theme.TEXT_HIGHLIGHT);
    private final Text count = new Text(TextStyle.BODY, "", Theme.TEXT_MUTED);
    private final TextField search = new TextField(Translations.get("playhosting.panel.players.search"), NAME_LENGTH);
    private final Map<PanelView, Button> tabs = new EnumMap<>(PanelView.class);
    private final Map<PanelView, PlayerView> views = new EnumMap<>(PanelView.class);
    private final Map<PanelView, Presence> presences = new EnumMap<>(PanelView.class);

    private PanelView shown = PanelView.PLAYERS;
    private @Nullable WorldSnapshot snapshot;

    public PlayersCard(WorldHost host, PlayerFaces faces) {
        this.views.put(PanelView.PLAYERS, new PlayerTable(host, faces));
        this.views.put(PanelView.WHITELIST, new WhitelistView(host, faces));
        this.views.put(PanelView.BANS, new ListedPlayers(
            faces,
            WorldSnapshot::bans,
            host::pardon,
            "playhosting.panel.bans.pardon",
            "playhosting.panel.bans.empty"
        ));

        final UIBlock divider = new UIBlock(Theme.DIVIDER);
        divider.setY(Layout.px(HEADER_HEIGHT));
        divider.setWidth(Layout.fraction(1F));
        divider.setHeight(Layout.px(1F));

        this.addChildren(this.header(), divider, this.body());
        this.views.forEach((view, component) -> this.presences.put(view, new Presence(component)));
        this.search.onChange(text -> this.render());
        this.show(PanelView.PLAYERS);
    }

    public void update(WorldSnapshot snapshot) {
        this.snapshot = snapshot;
        this.render();
    }

    /**
     * Shows the latest snapshot in the current view
     */
    private void render() {
        final @Nullable WorldSnapshot current = this.snapshot;
        if (current == null) return;

        this.title.show(this.shown.title());
        this.count.show(this.shown.count(current));
        this.views.get(this.shown).update(current, new PlayerSearch(this.search.value()));
    }

    private UIContainer header() {
        final UIContainer header = new UIContainer();
        header.setX(Layout.px(PADDING));
        header.setWidth(Layout.fillLess(PADDING * 2));
        header.setHeight(Layout.px(HEADER_HEIGHT));

        this.title.setY(Layout.centerText());
        this.count.setX(new SiblingConstraint(6F));
        this.count.setY(Layout.centerText());
        header.addChildren(this.title, this.count);

        this.tab(header, PanelView.BANS).setX(new PixelConstraint(0F, true));
        this.tab(header, PanelView.WHITELIST).setX(new SiblingConstraint(4F, true));

        this.search.setX(new SiblingConstraint(4F, true));
        this.search.setY(Layout.centerY());
        this.search.setWidth(Layout.px(SEARCH_WIDTH));
        header.addChild(this.search);

        return header;
    }

    private Button tab(UIContainer header, PanelView view) {
        final Button tab = new Button(view.title(), ButtonStyle.NEUTRAL);
        tab.setY(Layout.centerY());
        tab.onClick(() -> this.show(this.shown.toggle(view)));

        this.tabs.put(view, tab);
        header.addChild(tab);

        return tab;
    }

    private UIContainer body() {
        final float bodyY = HEADER_HEIGHT + 1F + PADDING / 2;

        final UIContainer body = new UIContainer();
        body.setX(Layout.px(PADDING / 2));
        body.setY(Layout.px(bodyY));
        body.setWidth(Layout.fillLess(PADDING));
        body.setHeight(Layout.fillLess(bodyY + PADDING / 2));

        for (final PlayerView view : this.views.values()) {
            view.setWidth(Layout.fraction(1F));
            view.setHeight(Layout.fraction(1F));
            body.addChild(view);
        }

        return body;
    }

    private void show(PanelView view) {
        this.shown = view;

        this.presences.forEach((candidate, presence) -> presence.show(candidate == view));
        this.tabs.forEach((candidate, tab) -> tab.show(candidate.title(), candidate == view ? ButtonStyle.SELECTED : ButtonStyle.NEUTRAL));
        this.render();
    }
}
