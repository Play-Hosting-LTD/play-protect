package hosting.play.agent.modded.client.screen;

import gg.essential.elementa.UIComponent;
import hosting.play.agent.modded.ui.PlayerFaces;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.world.entity.player.PlayerSkin;
import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * Draws faces from the skins the client already loaded for the players it knows
 * @author polar
 */
@RequiredArgsConstructor
final class SkinFaces implements PlayerFaces {
    private final Minecraft minecraft;

    @Override
    public UIComponent face(UUID player) {
        return new SkinFace(this.minecraft.getTextureManager(), () -> this.skin(player));
    }

    private PlayerSkin skin(UUID player) {
        final @Nullable ClientPacketListener connection = this.minecraft.getConnection();
        final @Nullable PlayerInfo info = connection == null ? null : connection.getPlayerInfo(player);

        return info == null ? DefaultPlayerSkin.get(player) : info.getSkin();
    }
}
