package hosting.play.agent.modded.ui.style;

import gg.essential.elementa.components.UIImage;
import gg.essential.elementa.constraints.PixelConstraint;
import gg.essential.elementa.utils.ResourceCache;

/**
 * A white pixel art PNG icon, tinted by the image's color
 * @param resource the path of the PNG in the jar
 * @param size the width and height in pixels
 * @author polar
 */
public record Icon(String resource, int size) {
    private static final ResourceCache CACHE = new ResourceCache(32, Icon.class);

    /**
     * @return a new image of this icon
     */
    public UIImage image() {
        final UIImage image = UIImage.Companion.ofResourceCached(this.resource, CACHE);

        image.setTextureMinFilter(UIImage.TextureScalingMode.NEAREST);
        image.setTextureMagFilter(UIImage.TextureScalingMode.NEAREST);
        image.setWidth(new PixelConstraint(this.size));
        image.setHeight(new PixelConstraint(this.size));

        return image;
    }
}
