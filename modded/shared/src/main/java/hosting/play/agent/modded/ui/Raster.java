package hosting.play.agent.modded.ui;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;

/**
 * A white image drawn by the {@link Rasterizer} and tinted when shown, compared by identity so it can key a texture
 * cache
 * @author santio
 */
@Getter
@Accessors(fluent = true)
@RequiredArgsConstructor
public final class Raster {
    private final int width;
    private final int height;
    private final int offsetX;
    private final int offsetY;
    private final int[] pixels;
}
