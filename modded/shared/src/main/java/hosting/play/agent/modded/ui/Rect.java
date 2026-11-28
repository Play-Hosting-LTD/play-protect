package hosting.play.agent.modded.ui;

/**
 * An axis aligned rectangle in GUI units
 * @param x the left edge
 * @param y the top edge
 * @param width the width
 * @param height the height
 * @author santio
 */
public record Rect(int x, int y, int width, int height) {

    public int right() {
        return this.x + this.width;
    }

    public int bottom() {
        return this.y + this.height;
    }

    public int centerY() {
        return this.y + this.height / 2;
    }

    /**
     * @param pointX the x position of the point
     * @param pointY the y position of the point
     * @return whether the point lies inside this rectangle
     */
    public boolean contains(int pointX, int pointY) {
        return pointX >= this.x && pointX < this.right() && pointY >= this.y && pointY < this.bottom();
    }

    /**
     * @param amount how far to move each edge inwards
     * @return this rectangle shrunk on every side
     */
    public Rect inset(int amount) {
        return this.inset(amount, amount);
    }

    /**
     * @param horizontal how far to move the left and right edges inwards
     * @param vertical how far to move the top and bottom edges inwards
     * @return this rectangle shrunk on every side
     */
    public Rect inset(int horizontal, int vertical) {
        return new Rect(this.x + horizontal, this.y + vertical, this.width - horizontal * 2, this.height - vertical * 2);
    }

    /**
     * @param amount the height of the slice
     * @return the top slice of this rectangle
     */
    public Rect top(int amount) {
        return new Rect(this.x, this.y, this.width, amount);
    }

    /**
     * @param amount how much to cut off the top
     * @return this rectangle without its top slice
     */
    public Rect cutTop(int amount) {
        return new Rect(this.x, this.y + amount, this.width, this.height - amount);
    }

    /**
     * @param amount the width of the slice
     * @return the left slice of this rectangle
     */
    public Rect left(int amount) {
        return new Rect(this.x, this.y, amount, this.height);
    }

    /**
     * @param amount the width of the slice
     * @return the right slice of this rectangle
     */
    public Rect right(int amount) {
        return new Rect(this.right() - amount, this.y, amount, this.height);
    }

    /**
     * @param amount how much to cut off the left
     * @return this rectangle without its left slice
     */
    public Rect cutLeft(int amount) {
        return new Rect(this.x + amount, this.y, this.width - amount, this.height);
    }

    /**
     * @param amount how much to cut off the right
     * @return this rectangle without its right slice
     */
    public Rect cutRight(int amount) {
        return new Rect(this.x, this.y, this.width - amount, this.height);
    }

    /**
     * @param width the width of the centered rectangle
     * @param height the height of the centered rectangle
     * @return a rectangle of the given size centered within this one
     */
    public Rect center(int width, int height) {
        return new Rect(this.x + (this.width - width) / 2, this.y + (this.height - height) / 2, width, height);
    }
}
