package hosting.play.agent.modded.client.panel;

import com.mojang.blaze3d.platform.NativeImage;
import hosting.play.agent.modded.PlayHostingMod;
import hosting.play.agent.modded.ui.Raster;
import java.util.LinkedHashMap;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.Identifier;
import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * Uploads rasters as textures the first time they are drawn, releasing the least recently drawn ones once too many
 * are held, must only be used from the render thread
 * @author santio
 */
@RequiredArgsConstructor
final class RasterTextures implements AutoCloseable {
    private int nextId;

    private final Map<Raster, Identifier> textures = new LinkedHashMap<>(64, 0.75F, true);

    private final TextureManager manager;

    /**
     * @return the texture holding the raster, uploading it if needed
     */
    Identifier get(Raster raster) {
        final @Nullable Identifier existing = this.textures.get(raster);
        if (existing != null) return existing;

        final Identifier id = Identifier.fromNamespaceAndPath(PlayHostingMod.MOD_ID, "panel/raster_" + this.nextId++);
        this.manager.register(id, new DynamicTexture(id::toString, this.image(raster)));
        this.textures.put(raster, id);
        this.evict();

        return id;
    }

    @Override
    public void close() {
        this.textures.values().forEach(this.manager::release);
        this.textures.clear();
    }

    private NativeImage image(Raster raster) {
        final NativeImage image = new NativeImage(raster.width(), raster.height(), false);

        for (int y = 0; y < raster.height(); y++) {
            for (int x = 0; x < raster.width(); x++) {
                image.setPixel(x, y, raster.pixels()[y * raster.width() + x]);
            }
        }

        return image;
    }

    private void evict() {
        if (this.textures.size() <= 512) return;

        final Map.Entry<Raster, Identifier> eldest = this.textures.entrySet().iterator().next();
        this.manager.release(eldest.getValue());
        this.textures.remove(eldest.getKey());
    }
}
