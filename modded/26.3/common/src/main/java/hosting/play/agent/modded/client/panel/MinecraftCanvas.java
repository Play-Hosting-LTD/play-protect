package hosting.play.agent.modded.client.panel;

import com.mojang.blaze3d.platform.cursor.CursorType;
import com.mojang.blaze3d.platform.cursor.CursorTypes;
import hosting.play.agent.modded.ui.Canvas;
import hosting.play.agent.modded.ui.Cursor;
import hosting.play.agent.modded.ui.Raster;
import hosting.play.agent.modded.ui.Rect;
import java.util.UUID;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerSkin;
import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * Draws the play.hosting interface through Minecraft's GUI renderer, expecting the pose to already map interface units
 * to {@link #pixelScale()} screen pixels
 * @author santio
 */
@Accessors(fluent = true)
@RequiredArgsConstructor
final class MinecraftCanvas implements Canvas {
    private final Minecraft minecraft;
    private final GuiGraphicsExtractor graphics;
    private final RasterTextures textures;

    @Getter private final float pixelScale;
    @Getter private final int width;
    @Getter private final int height;

    @Override
    public void gradient(int x, int y, int width, int height, int top, int bottom) {
        this.graphics.fillGradient(x, y, x + width, y + height, top, bottom);
    }

    @Override
    public void fillPixels(int x, int y, int width, int height, int color) {
        if (width <= 0 || height <= 0) return;

        this.graphics.pose().pushMatrix();
        this.graphics.pose().scale(1F / this.pixelScale);
        this.graphics.fill(x, y, x + width, y + height, color);
        this.graphics.pose().popMatrix();
    }

    @Override
    public void image(Raster raster, int x, int y, int color) {
        final Identifier texture = this.textures.get(raster);
        final int width = raster.width();
        final int height = raster.height();

        this.graphics.pose().pushMatrix();
        this.graphics.pose().scale(1F / this.pixelScale);
        this.graphics.blit(RenderPipelines.GUI_TEXTURED, texture, x, y, 0, 0, width, height, width, height, color);
        this.graphics.pose().popMatrix();
    }

    @Override
    public void face(UUID player, int x, int y, int size) {
        PlayerFaceExtractor.extractRenderState(this.graphics, this.skin(player), x, y, size);
    }

    @Override
    public void pushClip(Rect area) {
        this.graphics.enableScissor(area.x(), area.y(), area.right(), area.bottom());
    }

    @Override
    public void popClip() {
        this.graphics.disableScissor();
    }

    @Override
    public void cursor(Cursor cursor) {
        final CursorType type = switch (cursor) {
            case DEFAULT -> CursorType.DEFAULT;
            case POINTER -> CursorTypes.POINTING_HAND;
            case TEXT -> CursorTypes.IBEAM;
            case NOT_ALLOWED -> CursorTypes.NOT_ALLOWED;
        };

        this.graphics.requestCursor(type);
    }

    private PlayerSkin skin(UUID player) {
        final @Nullable ClientPacketListener connection = this.minecraft.getConnection();
        final @Nullable PlayerInfo info = connection == null ? null : connection.getPlayerInfo(player);
        if (info == null) return DefaultPlayerSkin.get(player);

        return info.getSkin();
    }
}
