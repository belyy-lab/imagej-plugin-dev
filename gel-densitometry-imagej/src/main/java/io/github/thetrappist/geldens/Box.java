package io.github.thetrappist.geldens;

/**
 * A rectangle of whole pixels: columns {@code x .. x+width-1} and rows
 * {@code y .. y+height-1}.
 * <p>
 * Coordinates follow ImageJ: pixel {@code i} spans {@code [i, i+1)}, so the
 * center of pixel {@code i} is {@code i + 0.5} and {@code (x, y)} is the
 * top-left corner.
 */
public final class Box {

	public final int x, y, width, height;

	public Box(final int x, final int y, final int width, final int height) {
		if (width < 1 || height < 1) {
			throw new IllegalArgumentException("a box must be at least 1 x 1 pixel");
		}
		this.x = x;
		this.y = y;
		this.width = width;
		this.height = height;
	}

	/**
	 * Box of the given size whose center is as close as possible to
	 * {@code (cx, cy)}. For odd sizes it is centered exactly on a pixel center;
	 * for even sizes it is off by at most half a pixel.
	 */
	public static Box centeredAt(final double cx, final double cy,
		final int width, final int height)
	{
		return new Box((int) Math.round(cx - width / 2.0),
			(int) Math.round(cy - height / 2.0), width, height);
	}

	public double centerX() {
		return x + width / 2.0;
	}

	public double centerY() {
		return y + height / 2.0;
	}

	public Box translate(final int dx, final int dy) {
		return new Box(x + dx, y + dy, width, height);
	}

	/** True if the whole box lies inside an image of the given size. */
	public boolean fitsIn(final int imageWidth, final int imageHeight) {
		return x >= 0 && y >= 0 && x + width <= imageWidth &&
			y + height <= imageHeight;
	}

	@Override
	public boolean equals(final Object o) {
		if (!(o instanceof Box)) return false;
		final Box b = (Box) o;
		return x == b.x && y == b.y && width == b.width && height == b.height;
	}

	@Override
	public int hashCode() {
		return ((x * 31 + y) * 31 + width) * 31 + height;
	}

	@Override
	public String toString() {
		return "Box[x=" + x + ", y=" + y + ", " + width + "x" + height + "]";
	}
}
