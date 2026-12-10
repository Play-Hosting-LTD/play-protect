package hosting.play.agent.modded.client.host;

import com.mojang.authlib.GameProfile;
import hosting.play.agent.modded.client.tunnel.LanTunnel;
import hosting.play.agent.modded.host.HostSetting;
import hosting.play.agent.modded.host.HostedPlayer;
import hosting.play.agent.modded.host.JoinTracker;
import hosting.play.agent.modded.host.ListedPlayer;
import hosting.play.agent.modded.host.PlayerRole;
import hosting.play.agent.modded.host.WorldHost;
import hosting.play.agent.modded.host.WorldSnapshot;
import hosting.play.agent.modded.tunnel.TunnelController;
import hosting.play.agent.modded.tunnel.TunnelStatus;
import hosting.play.agent.protect.ClaimLink;
import java.util.Comparator;
import java.util.Date;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import lombok.RequiredArgsConstructor;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.LevelBasedPermissionSet;
import net.minecraft.server.players.NameAndId;
import net.minecraft.server.players.PlayerList;
import net.minecraft.server.players.StoredUserEntry;
import net.minecraft.server.players.StoredUserList;
import net.minecraft.server.players.UserBanListEntry;
import net.minecraft.server.players.UserWhiteListEntry;
import net.minecraft.util.Util;
import net.minecraft.world.level.gamerules.GameRules;
import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * Reads and manages the singleplayer world, running every change on the server thread
 * @author santio
 */
@RequiredArgsConstructor
public final class IntegratedWorldHost implements WorldHost {
    private static final Comparator<HostedPlayer> PLAYER_ORDER = Comparator
        .comparing((HostedPlayer player) -> player.role().ordinal())
        .thenComparing(HostedPlayer::name, String.CASE_INSENSITIVE_ORDER);

    private static final String BAN_SOURCE = "play.hosting";
    private static final double NANOS_PER_SECOND = 1_000_000_000D;

    private volatile WorldSnapshot snapshot = WorldSnapshot.EMPTY;

    private final AtomicBoolean refreshing = new AtomicBoolean();

    private final Minecraft minecraft;
    private final IntegratedServer server;

    @Override
    public WorldSnapshot snapshot() {
        return this.snapshot;
    }

    @Override
    public void refresh() {
        if (!this.refreshing.compareAndSet(false, true)) return;

        this.server.execute(() -> {
            try {
                this.snapshot = this.capture();
            } finally {
                this.refreshing.set(false);
            }
        });
    }

    @Override
    public void share() {
        this.minecraft.execute(() -> LanTunnel.instance().start());
    }

    @Override
    public void unshare() {
        LanTunnel.instance().stop();
    }

    @Override
    public TunnelStatus tunnel() {
        return TunnelController.instance().status();
    }

    @Override
    public CompletableFuture<ClaimLink> console() {
        return TunnelController.instance().console();
    }

    @Override
    public void setting(HostSetting setting, boolean enabled) {
        this.update(() -> {
            switch (setting) {
                case OPERATOR -> this.hostOperator(enabled);
                case WHITELIST -> this.whitelistEnabled(enabled);
                case PVP -> this.gameRules().set(GameRules.PVP, enabled, this.server);
                case ALLOW_FLIGHT -> ((FlightControl) this.server).playhosting$flightAllowed(enabled);
                case GUEST_COMMANDS -> this.guestCommands(enabled);
            }
        });
    }

    @Override
    public void operator(UUID player, boolean operator) {
        this.updateGuest(player, target -> {
            if (operator) this.players().op(target.nameAndId(), Optional.of(LevelBasedPermissionSet.OWNER), Optional.empty());
            else this.players().deop(target.nameAndId());
        });
    }

    @Override
    public void kick(UUID player) {
        this.updateGuest(player, target -> target.connection.disconnect(Component.translatable("multiplayer.disconnect.kicked")));
    }

    @Override
    public void ban(UUID player) {
        this.updateGuest(player, target -> {
            final UserBanListEntry entry = new UserBanListEntry(target.nameAndId(), new Date(), BAN_SOURCE, null, null);

            this.players().getBans().add(entry);
            target.connection.disconnect(Component.translatable("multiplayer.disconnect.banned"));
        });
    }

    @Override
    public void pardon(UUID player) {
        this.update(() -> this.remove(this.players().getBans(), player));
    }

    @Override
    public CompletableFuture<Boolean> whitelist(String name) {
        return CompletableFuture
            .supplyAsync(() -> this.server.services().nameToIdCache().get(name), Util.nonCriticalIoPool())
            .thenApplyAsync(this::addToWhitelist, this.server);
    }

    @Override
    public void unwhitelist(UUID player) {
        this.update(() -> this.remove(this.players().getWhiteList(), player));
    }

    private boolean addToWhitelist(Optional<NameAndId> profile) {
        if (profile.isEmpty()) return false;

        this.players().getWhiteList().add(new UserWhiteListEntry(profile.get()));
        this.snapshot = this.capture();

        return true;
    }

    /**
     * Enables the whitelist after adding everyone already in the world to it, so turning it on never kicks anyone
     */
    private void whitelistEnabled(boolean enabled) {
        if (enabled) {
            for (final ServerPlayer player : this.players().getPlayers()) {
                this.players().getWhiteList().add(new UserWhiteListEntry(player.nameAndId()));
            }
        }

        this.server.setUsingWhitelist(enabled);
    }

    private void hostOperator(boolean operator) {
        final @Nullable NameAndId host = this.host();
        if (host == null || this.cheatsEnabled()) return;

        if (operator) this.players().op(host, Optional.of(LevelBasedPermissionSet.OWNER), Optional.empty());
        else this.players().deop(host);
    }

    private void guestCommands(boolean enabled) {
        this.players().setAllowCommandsForAllPlayers(enabled);

        for (final ServerPlayer player : this.players().getPlayers()) {
            this.players().sendPlayerPermissionLevel(player);
        }
    }

    private boolean isHostOperator() {
        final @Nullable NameAndId host = this.host();

        return host != null && (this.isListedOperator(host) || this.cheatsEnabled());
    }

    private boolean isListedOperator(NameAndId profile) {
        return this.players().getOps().get(profile) != null;
    }

    private @Nullable NameAndId host() {
        final @Nullable GameProfile profile = this.server.getSingleplayerProfile();
        if (profile == null) return null;

        return new NameAndId(profile);
    }

    private <V extends StoredUserEntry<NameAndId>> void remove(StoredUserList<NameAndId, V> list, UUID player) {
        list.getEntries().stream()
            .map(StoredUserEntry::getUser)
            .filter(user -> user.id().equals(player))
            .findFirst()
            .ifPresent(list::remove);
    }

    private void update(Runnable change) {
        this.server.execute(() -> {
            change.run();
            this.snapshot = this.capture();
        });
    }

    /**
     * Changes a player in the world, refusing to change the host
     */
    private void updateGuest(UUID player, Consumer<ServerPlayer> change) {
        this.update(() -> {
            final @Nullable ServerPlayer target = this.players().getPlayer(player);
            if (target == null) return;
            if (this.server.isSingleplayerOwner(target.nameAndId())) return;

            change.accept(target);
        });
    }

    private GameRules gameRules() {
        return this.server.overworld().getGameRules();
    }

    private PlayerList players() {
        return this.server.getPlayerList();
    }

    private WorldSnapshot capture() {
        final List<HostedPlayer> players = this.players().getPlayers().stream()
            .map(this::hosted)
            .sorted(PLAYER_ORDER)
            .toList();

        return new WorldSnapshot(
            SharedConstants.getCurrentVersion().name(),
            this.tps(),
            this.server.getMaxPlayers(),
            this.enabledSettings(),
            this.lockedSettings(),
            players,
            this.listed(this.players().getWhiteList()),
            this.listed(this.players().getBans())
        );
    }

    private HostedPlayer hosted(ServerPlayer player) {
        final NameAndId profile = player.nameAndId();
        final PlayerRole role = this.server.isSingleplayerOwner(profile)
            ? PlayerRole.HOST
            : this.isListedOperator(profile) ? PlayerRole.OPERATOR : PlayerRole.PLAYER;

        return new HostedPlayer(profile.id(), profile.name(), role, player.connection.latency(), JoinTracker.instance().joinedAt(profile.id()));
    }

    private double tps() {
        final float target = this.server.tickRateManager().tickrate();
        final long average = this.server.getAverageTickTimeNanos();
        if (average <= 0) return target;

        return Math.min(target, NANOS_PER_SECOND / average);
    }

    private Set<HostSetting> enabledSettings() {
        final Set<HostSetting> enabled = EnumSet.noneOf(HostSetting.class);

        if (this.isHostOperator()) enabled.add(HostSetting.OPERATOR);
        if (this.server.isUsingWhitelist()) enabled.add(HostSetting.WHITELIST);
        if (this.gameRules().get(GameRules.PVP)) enabled.add(HostSetting.PVP);
        if (((FlightControl) this.server).playhosting$flightAllowed()) enabled.add(HostSetting.ALLOW_FLIGHT);
        if (this.players().isAllowCommandsForAllPlayers()) enabled.add(HostSetting.GUEST_COMMANDS);

        return Set.copyOf(enabled);
    }

    private Set<HostSetting> lockedSettings() {
        if (this.cheatsEnabled()) return Set.of(HostSetting.OPERATOR);

        return Set.of();
    }

    private boolean cheatsEnabled() {
        return this.server.getWorldData().isAllowCommands();
    }

    private List<ListedPlayer> listed(StoredUserList<NameAndId, ? extends StoredUserEntry<NameAndId>> list) {
        return list.getEntries().stream()
            .map(StoredUserEntry::getUser)
            .map(user -> new ListedPlayer(user.id(), user.name()))
            .sorted(Comparator.comparing(ListedPlayer::name, String.CASE_INSENSITIVE_ORDER))
            .toList();
    }
}
