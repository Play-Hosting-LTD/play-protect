package hosting.play.agent.modded.client.screen;

import gg.essential.elementa.UIComponent;
import gg.essential.elementa.renderer.ElementaExtractor;
import gg.essential.universal.render.UGpuPlatformAdapterImpl;
import gg.essential.universal.render.UGpuSampler;
import gg.essential.universal.render.UGpuTextureView;
import java.util.function.Supplier;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerSkin;

/**
 * Draws a player's face and hat from their skin
 * @author polar
 */
final class SkinFace extends UIComponent {
    private static final float SKIN_SIZE = 64F;
    private static final Region FACE = new Region(8, 8);
    private static final Region HAT = new Region(40, 8);
    private static final UGpuSampler SAMPLER = UGpuSampler.Companion.get(
        UGpuSampler.AddressMode.CLAMP_TO_EDGE,
        UGpuSampler.AddressMode.CLAMP_TO_EDGE,
        UGpuSampler.FilterMode.NEAREST,
        UGpuSampler.FilterMode.NEAREST,
        false
    );

    private final TextureManager textures;
    private final Supplier<PlayerSkin> skin;

    SkinFace(TextureManager textures, Supplier<PlayerSkin> skin) {
        this.textures = textures;
        this.skin = skin;
    }

    @Override
    public void extractComponent(ElementaExtractor extractor) {
        final UGpuTextureView texture = this.texture();
        final float scale = extractor.getGuiScale();
        final int left = Math.round(this.getLeft() * scale);
        final int top = Math.round(this.getTop() * scale);
        final int right = Math.round(this.getRight() * scale);
        final int bottom = Math.round(this.getBottom() * scale);

        FACE.blit(extractor, texture, left, top, right, bottom, this);
        HAT.blit(extractor, texture, left, top, right, bottom, this);

        super.extractComponent(extractor);
    }

    private UGpuTextureView texture() {
        final Identifier path = this.skin.get().body().texturePath();
        return UGpuPlatformAdapterImpl.INSTANCE.textureView(this.textures.getTexture(path).getTextureView());
    }

    /**
     * An 8 by 8 region of a skin texture
     * @author polar
     */
    private record Region(int u, int v) {
        private static final int SIZE = 8;

        void blit(ElementaExtractor extractor, UGpuTextureView texture, int left, int top, int right, int bottom, UIComponent face) {
            extractor.blit(
                left, top, right, bottom,
                this.u / SKIN_SIZE, this.v / SKIN_SIZE, (this.u + SIZE) / SKIN_SIZE, (this.v + SIZE) / SKIN_SIZE,
                texture, SAMPLER, false, false, face.getColor()
            );
        }
    }
}
