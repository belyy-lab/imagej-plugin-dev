package io.github.thetrappist.geldens;

import ij.process.ByteProcessor;
import ij.process.ColorProcessor;
import ij.process.FloatProcessor;
import ij.process.ImageProcessor;
import ij.process.ShortProcessor;

/**
 * A gel image prepared for measuring: one value per pixel, oriented so that
 * bands are bright (dark-band gels are inverted), plus a flag for pixels at
 * the detector's limit (saturated).
 */
public final class GelImage {

	public final int width, height;
	private final double[] values;
	private final boolean[] saturated;

	/**
	 * @param values one value per pixel, row-major, already oriented so that
	 *          bands are bright
	 * @param saturated one flag per pixel, row-major
	 */
	public GelImage(final int width, final int height, final double[] values,
		final boolean[] saturated)
	{
		if (values.length != width * height || saturated.length != width * height) {
			throw new IllegalArgumentException("array sizes do not match the image size");
		}
		this.width = width;
		this.height = height;
		this.values = values;
		this.saturated = saturated;
	}

	/**
	 * Reads an ImageJ processor (raw pixel values, no calibration).
	 * <ul>
	 * <li>8-bit and 16-bit: values as stored. Saturated means 255 / 65535, or 0
	 * for dark bands.</li>
	 * <li>RGB: the mean of the three channels. Saturated means any channel at
	 * 255, or at 0 for dark bands.</li>
	 * <li>32-bit: values as stored; saturation is not detected.</li>
	 * </ul>
	 *
	 * @param darkBands true for dark bands on a light background (e.g.
	 *          Coomassie); values are then inverted as {@code max - value}, so
	 *          stronger bands always give larger numbers
	 */
	public static GelImage fromProcessor(final ImageProcessor ip,
		final boolean darkBands)
	{
		final int w = ip.getWidth(), h = ip.getHeight(), n = w * h;
		final double[] v = new double[n];
		final boolean[] sat = new boolean[n];
		if (ip instanceof ColorProcessor) {
			final int[] rgb = (int[]) ip.getPixels();
			final int limit = darkBands ? 0 : 255;
			for (int i = 0; i < n; i++) {
				final int r = (rgb[i] >> 16) & 0xff, g = (rgb[i] >> 8) & 0xff,
					b = rgb[i] & 0xff;
				final double mean = (r + g + b) / 3.0;
				v[i] = darkBands ? 255 - mean : mean;
				sat[i] = r == limit || g == limit || b == limit;
			}
		}
		else if (ip instanceof ByteProcessor || ip instanceof ShortProcessor) {
			final double max = ip instanceof ByteProcessor ? 255 : 65535;
			final double limit = darkBands ? 0 : max;
			for (int i = 0; i < n; i++) {
				final double raw = ip.get(i);
				v[i] = darkBands ? max - raw : raw;
				sat[i] = raw == limit;
			}
		}
		else if (ip instanceof FloatProcessor) {
			final float[] f = (float[]) ip.getPixels();
			double max = Double.NEGATIVE_INFINITY;
			for (final float x : f) if (x > max) max = x;
			for (int i = 0; i < n; i++) v[i] = darkBands ? max - f[i] : f[i];
		}
		else {
			throw new IllegalArgumentException("unsupported image type: " +
				ip.getClass().getSimpleName());
		}
		return new GelImage(w, h, v, sat);
	}

	/** Sum, mean and saturated-pixel count of a region inside the image. */
	public RegionStats measure(final Box b) {
		if (!b.fitsIn(width, height)) {
			throw new IllegalArgumentException(b + " extends past the image edge");
		}
		double sum = 0;
		int sat = 0;
		for (int y = b.y; y < b.y + b.height; y++) {
			for (int x = b.x; x < b.x + b.width; x++) {
				sum += values[y * width + x];
				if (saturated[y * width + x]) sat++;
			}
		}
		return new RegionStats(sum, b.width * b.height, sat);
	}

	/**
	 * Moves a box center to the band's brightness-weighted center. Each pass
	 * takes the mean of the box's border pixels as the local background,
	 * weights each pixel by how far it is above that, and re-centers the box on
	 * the weighted mean position. Stops after {@code maxPasses} or when the
	 * center moves less than 0.5 px.
	 *
	 * @return the refined center {x, y}, or the starting center if the box
	 *         holds no signal above its border
	 */
	public double[] refineCenter(final double cx, final double cy,
		final int boxWidth, final int boxHeight, final int maxPasses)
	{
		double x0 = cx, y0 = cy;
		for (int pass = 0; pass < maxPasses; pass++) {
			final Box b = Box.centeredAt(x0, y0, boxWidth, boxHeight);
			final int xa = Math.max(0, b.x), ya = Math.max(0, b.y);
			final int xb = Math.min(width, b.x + b.width);
			final int yb = Math.min(height, b.y + b.height);
			if (xb - xa < 3 || yb - ya < 3) break;
			double border = 0;
			int nBorder = 0;
			for (int y = ya; y < yb; y++) {
				for (int x = xa; x < xb; x++) {
					if (y == ya || y == yb - 1 || x == xa || x == xb - 1) {
						border += values[y * width + x];
						nBorder++;
					}
				}
			}
			border /= nBorder;
			double sw = 0, sx = 0, sy = 0;
			for (int y = ya; y < yb; y++) {
				for (int x = xa; x < xb; x++) {
					final double wgt = values[y * width + x] - border;
					if (wgt <= 0) continue;
					sw += wgt;
					sx += wgt * (x + 0.5);
					sy += wgt * (y + 0.5);
				}
			}
			if (sw <= 0) break;
			final double nx = sx / sw, ny = sy / sw;
			final boolean converged = Math.hypot(nx - x0, ny - y0) < 0.5;
			x0 = nx;
			y0 = ny;
			if (converged) break;
		}
		return new double[] { x0, y0 };
	}

	/** Sum, pixel count and saturated-pixel count of one region. */
	public static final class RegionStats {

		public final double sum;
		public final int pixels;
		public final int saturatedPixels;

		public RegionStats(final double sum, final int pixels,
			final int saturatedPixels)
		{
			this.sum = sum;
			this.pixels = pixels;
			this.saturatedPixels = saturatedPixels;
		}

		public double mean() {
			return sum / pixels;
		}
	}
}
