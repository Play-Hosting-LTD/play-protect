package hosting.play.agent.modded.panel;

import hosting.play.agent.modded.host.HostedPlayer;
import hosting.play.agent.modded.host.ListedPlayer;
import hosting.play.agent.modded.host.PlayerRole;
import hosting.play.agent.modded.host.WorldHost;
import hosting.play.agent.modded.host.WorldSnapshot;
import hosting.play.agent.modded.ui.Icon;
import hosting.play.agent.modded.ui.Rect;
import hosting.play.agent.modded.ui.Shapes;
import hosting.play.agent.modded.ui.TextInput;
import hosting.play.agent.modded.ui.TextStyle;
import hosting.play.agent.modded.ui.Theme;
import hosting.play.agent.modded.ui.Tone;
import hosting.play.agent.modded.ui.Ui;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * The card listing the players in the world, and the whitelist and ban list, with actions to manage them
 * @author santio
 */
@RequiredArgsConstructor
final class PlayersCard {
    private static final Pattern PLAYER_NAME = Pattern.compile("[A-Za-z0-9_]{1,16}");
    private static final int NAME_LENGTH = 16;
    private static final int ROW_HEIGHT = 38;
    private static final int ACTION_SIZE = 18;

    private volatile @Nullable Notice notice;
    private @Nullable Confirmation confirmation;

    private final TextInput search = new TextInput(NAME_LENGTH);
    private final TextInput addition = new TextInput(NAME_LENGTH);
    private final ScrollList scroll = new ScrollList();
    private View view = View.PLAYERS;

    private final WorldHost host;

    void render(Ui ui, Rect area, WorldSnapshot snapshot) {
        Shapes.rounded(ui.canvas(), area, 6, Theme.CARD, Theme.CARD_BORDER);

        final Rect inner = area.inset(14);
        this.header(ui, inner.top(21), snapshot);

        final Rect body = inner.cutTop(33);
        switch (this.view) {
            case PLAYERS -> this.players(ui, body, snapshot.players());
            case WHITELIST -> this.whitelist(ui, body, snapshot.whitelist());
            case BANS -> this.listed(ui, body, snapshot.bans(), ui.translate("playhosting.panel.bans.pardon"), this.host::pardon, "playhosting.panel.bans.empty");
        }
    }

    private void header(Ui ui, Rect area, WorldSnapshot snapshot) {
        final String count = switch (this.view) {
            case PLAYERS -> snapshot.players().size() + " / " + snapshot.maxPlayers();
            case WHITELIST -> String.valueOf(snapshot.whitelist().size());
            case BANS -> String.valueOf(snapshot.bans().size());
        };

        final String title = ui.translate(this.view.translationKey);
        final int textY = ui.textY(area, TextStyle.BOLD);
        final int countX = area.x() + ui.textWidth(title, TextStyle.BOLD) + 4;
        final int titleRight = countX + ui.textWidth(count, TextStyle.REGULAR);

        ui.text(title, area.x(), textY, Theme.TEXT, TextStyle.BOLD);
        ui.text(count, countX, textY, Theme.TEXT_MUTED, TextStyle.REGULAR);

        final int bansX = this.tab(ui, area, area.right(), View.BANS);
        final int whitelistX = this.tab(ui, area, bansX - 6, View.WHITELIST);
        final int searchWidth = Math.min(132, whitelistX - 6 - titleRight - 12);
        if (searchWidth < 60) return;

        final Rect field = new Rect(whitelistX - 6 - searchWidth, area.y(), searchWidth, area.height());
        ui.textField(field, this.search, ui.translate("playhosting.panel.players.search"));
    }

    /**
     * Draws a button switching to a view, or back to the players when it is already shown
     * @return the left edge of the button
     */
    private int tab(Ui ui, Rect area, int right, View target) {
        final String label = ui.translate(target.translationKey);
        final int width = ui.textWidth(label, TextStyle.LABEL) + 18;
        final Rect button = new Rect(right - width, area.y(), width, area.height());
        final boolean selected = this.view == target;

        if (ui.button(button, label, selected ? Tone.SELECTED : Tone.NEUTRAL)) this.show(selected ? View.PLAYERS : target);
        return button.x();
    }

    private void show(View target) {
        this.view = target;
        this.confirmation = null;
        this.notice = null;
        this.scroll.reset();
    }

    private void players(Ui ui, Rect body, List<HostedPlayer> players) {
        final Rect list = body.cutTop(26).cutRight(8);
        final Columns header = Columns.of(list);
        final String actions = ui.translate("playhosting.panel.players.column.actions");

        ui.text(ui.translate("playhosting.panel.players.column.player"), list.x() + 6, body.y() + 6, Theme.TEXT_MUTED, TextStyle.LABEL);
        ui.text(ui.translate("playhosting.panel.players.column.ping"), header.pingX(), body.y() + 6, Theme.TEXT_MUTED, TextStyle.LABEL);
        ui.text(ui.translate("playhosting.panel.players.column.role"), header.roleX(), body.y() + 6, Theme.TEXT_MUTED, TextStyle.LABEL);
        ui.text(actions, header.right() - ui.textWidth(actions, TextStyle.LABEL), body.y() + 6, Theme.TEXT_MUTED, TextStyle.LABEL);
        ui.canvas().fill(body.x(), body.y() + 18, body.width(), 1, Theme.DIVIDER);

        final List<HostedPlayer> shown = this.filter(players, HostedPlayer::name);
        if (shown.isEmpty()) {
            this.empty(ui, list, "playhosting.panel.players.empty");
            return;
        }

        final int height = shown.size() * ROW_HEIGHT;
        int y = this.scroll.begin(ui, list, height);

        for (final HostedPlayer player : shown) {
            if (this.scroll.visible(list, y, ROW_HEIGHT)) this.player(ui, new Rect(list.x(), y, list.width(), ROW_HEIGHT), player);
            y += ROW_HEIGHT;
        }

        this.scroll.end(ui, list, height);
    }

    private void player(Ui ui, Rect row, HostedPlayer player) {
        final Columns columns = Columns.of(row);
        final Rect background = row.inset(0, 2);

        if (ui.hovered(row)) Shapes.rounded(ui.canvas(), background, 5, Theme.ROW_HOVER);
        else if (player.host()) Shapes.rounded(ui.canvas(), background, 5, Theme.ROW_HIGHLIGHT);

        ui.canvas().face(player.id(), row.x() + 6, row.centerY() - 10, 20);
        ui.truncated(player.name(), columns.nameX(), row.y() + 10, columns.nameWidth(), Theme.TEXT, TextStyle.BOLD);

        final @Nullable String detail = this.detail(ui, player);
        if (detail != null) ui.truncated(detail, columns.nameX(), row.y() + 23, columns.nameWidth(), Theme.TEXT_MUTED, TextStyle.SMALL);

        this.ping(ui, row, columns.pingX(), player);
        ui.badge(columns.roleX(), row.centerY(), 15, ui.translate(player.role().translationKey()), TextStyle.LABEL, this.tone(player.role()), false);
        this.actions(ui, row, columns.actionsX(), player);
    }

    private @Nullable String detail(Ui ui, HostedPlayer player) {
        if (player.host()) return ui.translate("playhosting.panel.players.you");

        final @Nullable Instant joinedAt = player.joinedAt();
        if (joinedAt == null) return null;

        final Duration online = Duration.between(joinedAt, Instant.now());
        if (online.toMinutes() < 1) return ui.translate("playhosting.panel.players.joined_now");

        return ui.translate("playhosting.panel.players.joined", TimeFormat.compact(online));
    }

    private void ping(Ui ui, Rect row, int x, HostedPlayer player) {
        final int y = ui.textY(row, TextStyle.MONO_SMALL);

        if (player.host()) {
            ui.text(ui.translate("playhosting.panel.players.local"), x, y, Theme.TEXT_MUTED, TextStyle.MONO_SMALL);
            return;
        }

        final int color = player.latency() < 100 ? Theme.PING_GOOD : player.latency() < 200 ? Theme.PING_FAIR : Theme.PING_POOR;
        ui.text(player.latency() + " ms", x, y, color, TextStyle.MONO_SMALL);
    }

    private Tone tone(PlayerRole role) {
        return switch (role) {
            case HOST -> Tone.INFO;
            case OPERATOR -> Tone.WARNING;
            case PLAYER -> Tone.MUTED;
        };
    }

    private void actions(Ui ui, Rect row, int x, HostedPlayer player) {
        final int y = row.centerY() - ACTION_SIZE / 2;
        final boolean guest = !player.host();
        final boolean operator = player.role() != PlayerRole.PLAYER;

        final String operatorKey = !guest
            ? "playhosting.panel.players.action.host"
            : operator ? "playhosting.panel.players.action.deop" : "playhosting.panel.players.action.op";

        final Rect shield = new Rect(x, y, ACTION_SIZE, ACTION_SIZE);
        if (ui.button(shield, Icon.SHIELD, operator ? Tone.WARNING : Tone.NEUTRAL, ui.translate(operatorKey), guest)) {
            this.host.operator(player.id(), !operator);
        }

        this.confirmed(ui, new Rect(x + 24, y, ACTION_SIZE, ACTION_SIZE), Icon.KICK, Action.KICK, player, guest, this.host::kick);
        this.confirmed(ui, new Rect(x + 48, y, ACTION_SIZE, ACTION_SIZE), Icon.BAN, Action.BAN, player, guest, this.host::ban);
    }

    /**
     * Draws a button that has to be clicked twice in a row before it runs its action
     */
    private void confirmed(Ui ui, Rect area, Icon icon, Action action, HostedPlayer player, boolean enabled, Consumer<UUID> run) {
        final @Nullable Confirmation pending = this.confirmation;
        final boolean armed = pending != null && pending.matches(action, player.id());
        final String tooltip = ui.translate(armed ? action.confirmKey : action.translationKey);

        if (!ui.button(area, icon, armed ? Tone.DANGER : Tone.NEUTRAL, tooltip, enabled)) return;

        if (!armed) {
            this.confirmation = new Confirmation(action, player.id(), System.currentTimeMillis() + 3000);
            return;
        }

        this.confirmation = null;
        run.accept(player.id());
    }

    private void whitelist(Ui ui, Rect body, List<ListedPlayer> players) {
        final String label = ui.translate("playhosting.panel.whitelist.add");
        final Rect controls = body.top(21);
        final Rect button = controls.right(ui.textWidth(label, TextStyle.LABEL) + 18);

        ui.textField(controls.cutRight(button.width() + 6), this.addition, ui.translate("playhosting.panel.whitelist.placeholder"));
        final boolean clicked = ui.button(button, label, Tone.NEUTRAL);
        final boolean submitted = this.addition.takeSubmit();
        if (clicked || submitted) this.submitAddition(ui);

        Rect list = body.cutTop(29);
        final @Nullable Notice current = this.notice;

        if (current != null && current.until() > System.currentTimeMillis()) {
            ui.truncated(current.text(), list.x(), list.y(), list.width(), current.color(), TextStyle.SMALL);
            list = list.cutTop(16);
        }

        this.listed(ui, list, players, ui.translate("playhosting.panel.whitelist.remove"), this.host::unwhitelist, "playhosting.panel.whitelist.empty");
    }

    private void submitAddition(Ui ui) {
        final String name = this.addition.value().strip();
        if (name.isEmpty()) return;

        if (!PLAYER_NAME.matcher(name).matches()) {
            this.notify(ui.translate("playhosting.panel.whitelist.invalid", name), Tone.DANGER.text());
            return;
        }

        final String added = ui.translate("playhosting.panel.whitelist.added", name);
        final String missing = ui.translate("playhosting.panel.whitelist.missing", name);

        this.addition.clear();
        this.notify(ui.translate("playhosting.panel.whitelist.looking_up", name), Theme.TEXT_MUTED);

        this.host.whitelist(name).whenComplete((found, error) -> {
            final boolean success = error == null && Boolean.TRUE.equals(found);
            this.notify(success ? added : missing, success ? Tone.SUCCESS.text() : Tone.DANGER.text());
        });
    }

    private void notify(String text, int color) {
        this.notice = new Notice(text, color, System.currentTimeMillis() + 4000);
    }

    /**
     * Draws a scrolling list of players who may be offline, each with a single button to remove them from it
     */
    private void listed(Ui ui, Rect area, List<ListedPlayer> players, String tooltip, Consumer<UUID> remove, String emptyKey) {
        final Rect list = area.cutRight(8);
        final List<ListedPlayer> shown = this.filter(players, ListedPlayer::name);

        if (shown.isEmpty()) {
            this.empty(ui, list, emptyKey);
            return;
        }

        final int height = shown.size() * ROW_HEIGHT;
        int y = this.scroll.begin(ui, list, height);

        for (final ListedPlayer player : shown) {
            final Rect row = new Rect(list.x(), y, list.width(), ROW_HEIGHT);
            if (this.scroll.visible(list, y, ROW_HEIGHT)) this.listedRow(ui, row, player, tooltip, remove);

            y += ROW_HEIGHT;
        }

        this.scroll.end(ui, list, height);
    }

    private void listedRow(Ui ui, Rect row, ListedPlayer player, String tooltip, Consumer<UUID> remove) {
        final Rect button = new Rect(row.right() - ACTION_SIZE - 6, row.centerY() - ACTION_SIZE / 2, ACTION_SIZE, ACTION_SIZE);
        final int nameX = row.x() + 36;

        if (ui.hovered(row)) Shapes.rounded(ui.canvas(), row.inset(0, 2), 5, Theme.ROW_HOVER);

        ui.canvas().face(player.id(), row.x() + 6, row.centerY() - 10, 20);
        ui.truncated(player.name(), nameX, ui.textY(row, TextStyle.BOLD), button.x() - nameX - 8, Theme.TEXT, TextStyle.BOLD);

        if (ui.button(button, Icon.CLOSE, Tone.NEUTRAL, tooltip, true)) remove.accept(player.id());
    }

    private void empty(Ui ui, Rect area, String key) {
        final String query = this.search.value().strip();
        final String text = query.isEmpty() ? ui.translate(key) : ui.translate("playhosting.panel.players.no_match", query);
        final String shown = ui.ellipsize(text, area.width() - 16, TextStyle.SMALL);
        final int x = area.x() + (area.width() - ui.textWidth(shown, TextStyle.SMALL)) / 2;

        ui.text(shown, x, area.y() + 24, Theme.TEXT_FAINT, TextStyle.SMALL);
    }

    private <T> List<T> filter(List<T> players, Function<T, String> name) {
        final String query = this.search.value().strip().toLowerCase(Locale.ROOT);
        if (query.isEmpty()) return players;

        return players.stream()
            .filter(player -> name.apply(player).toLowerCase(Locale.ROOT).contains(query))
            .toList();
    }

    /**
     * What the card is currently listing
     * @author santio
     */
    @RequiredArgsConstructor
    private enum View {
        PLAYERS("playhosting.panel.players"),
        WHITELIST("playhosting.panel.whitelist"),
        BANS("playhosting.panel.bans"),
        ;

        private final String translationKey;
    }

    /**
     * An action that removes a player and has to be confirmed
     * @author santio
     */
    @RequiredArgsConstructor
    private enum Action {
        KICK("playhosting.panel.players.action.kick", "playhosting.panel.players.action.kick.confirm"),
        BAN("playhosting.panel.players.action.ban", "playhosting.panel.players.action.ban.confirm"),
        ;

        private final String translationKey;
        private final String confirmKey;
    }

    /**
     * An action waiting for a second click to confirm it
     * @author santio
     */
    private record Confirmation(Action action, UUID player, long until) {
        boolean matches(Action other, UUID target) {
            return this.action == other && this.player.equals(target) && this.until > System.currentTimeMillis();
        }
    }

    /**
     * A short lived message about the last whitelist change
     * @author santio
     */
    private record Notice(String text, int color, long until) {}

    /**
     * Where each column of the player table starts, laid out from the right edge of a row
     * @author santio
     */
    private record Columns(int nameX, int nameWidth, int pingX, int roleX, int actionsX, int right) {
        static Columns of(Rect row) {
            final int right = row.right() - 6;
            final int actionsX = right - ACTION_SIZE * 3 - 12;
            final int roleX = actionsX - 92;
            final int pingX = roleX - 73;
            final int nameX = row.x() + 36;

            return new Columns(nameX, pingX - nameX - 8, pingX, roleX, actionsX, right);
        }
    }
}
