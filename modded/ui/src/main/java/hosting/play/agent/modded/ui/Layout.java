package hosting.play.agent.modded.ui;

import gg.essential.elementa.UIComponent;
import gg.essential.elementa.constraints.HeightConstraint;
import gg.essential.elementa.constraints.PixelConstraint;
import gg.essential.elementa.constraints.RelativeConstraint;
import gg.essential.elementa.constraints.SubtractiveConstraint;
import gg.essential.elementa.constraints.WidthConstraint;
import gg.essential.elementa.constraints.XConstraint;
import gg.essential.elementa.constraints.YConstraint;
import gg.essential.elementa.dsl.BasicConstraintsKt;
import lombok.experimental.UtilityClass;

/**
 * Pixel-snapped constraints, so the pixel font and icons never blur
 * @author polar
 */
@UtilityClass
public class Layout {
    /**
     * The height text actually draws, a pixel less than its line height
     */
    private static final float TEXT_HEIGHT = 8F;

    public PixelConstraint px(float pixels) {
        return new PixelConstraint(pixels);
    }

    /**
     * @return a position the given distance from the parent's far edge
     */
    public SubtractiveConstraint fromEnd(float distance) {
        return new SubtractiveConstraint(new RelativeConstraint(1F), new PixelConstraint(distance));
    }

    /**
     * @return a size filling the parent minus the margin
     */
    public SubtractiveConstraint fillLess(float margin) {
        return new SubtractiveConstraint(new RelativeConstraint(1F), new PixelConstraint(margin));
    }

    public RelativeConstraint fraction(float fraction) {
        return new RelativeConstraint(fraction);
    }

    /**
     * @return a width filling the parent minus the margin, capped at the given size
     */
    public WidthConstraint atMost(float pixels, float margin) {
        return BasicConstraintsKt.basicWidthConstraint(component -> snap(Math.min(pixels, parentWidth(component) - margin)));
    }

    /**
     * @return a height filling the parent minus the margin, capped at the given size
     */
    public HeightConstraint atMostTall(float pixels, float margin) {
        return BasicConstraintsKt.basicHeightConstraint(component -> snap(Math.min(pixels, parentHeight(component) - margin)));
    }

    /**
     * @return a width of the given fraction of the parent, capped at the given size
     */
    public WidthConstraint fractionAtMost(float pixels, float fraction) {
        return BasicConstraintsKt.basicWidthConstraint(component -> snap(Math.min(pixels, parentWidth(component) * fraction)));
    }

    /**
     * @return a position centering the component horizontally in its parent, on a whole pixel
     */
    public XConstraint centerX() {
        return BasicConstraintsKt.basicXConstraint(component -> {
            final UIComponent parent = component.getParent();
            return parent.getLeft() + snap((parent.getWidth() - component.getWidth()) / 2);
        });
    }

    /**
     * @return a position centering the component vertically in its parent, on a whole pixel
     */
    public YConstraint centerY() {
        return BasicConstraintsKt.basicYConstraint(component -> {
            final UIComponent parent = component.getParent();
            return parent.getTop() + snap((parent.getHeight() - component.getHeight()) / 2);
        });
    }

    /**
     * @return a position centering text by the pixels it draws
     */
    public YConstraint centerText() {
        return BasicConstraintsKt.basicYConstraint(component -> {
            final UIComponent parent = component.getParent();
            return parent.getTop() + snap((parent.getHeight() - TEXT_HEIGHT) / 2);
        });
    }

    private float parentWidth(UIComponent component) {
        return component.getParent().getWidth();
    }

    private float parentHeight(UIComponent component) {
        return component.getParent().getHeight();
    }

    private float snap(float pixels) {
        return (float) Math.floor(pixels);
    }
}
