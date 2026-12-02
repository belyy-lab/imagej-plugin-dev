package io.github.thetrappist.astigsim;

import org.apache.commons.math3.special.Erf;

/**
 * Renders pixel-integrated elliptical Gaussians.
 * <p>
 * Coordinate convention (same as the Python package and most SMLM fitters):
 * pixel (row j, column i) covers [i-0.5, i+0.5) x [j-0.5, j+0.5), so a spot
 * at x = 3.0 is centred on column 3. x is the column index.
 */
public final class SpotRenderer {

	private static final double SQRT2 = Math.sqrt(2);

	/** Spots are rendered over +/- this many sigma (flux outside is < 1e-8). */
	public static final double WINDOW_SIGMAS = 6;

	private SpotRenderer() {}

	/**
	 * Adds the expected photon counts of one spot to {@code img}.
	 *
	 * @param img row-major image (index = y * width + x), photons per pixel
	 * @param x column position, px
	 * @param y row position, px
	 * @param sx sigma along x, px
	 * @param sy sigma along y, px
	 * @param photons total photons in the spot
	 */
	public static void addSpot(final double[] img, final int width,
		final int height, final double x, final double y, final double sx,
		final double sy, final double photons)
	{
		if (photons <= 0) return;
		final int i0 = Math.max((int) Math.floor(x - WINDOW_SIGMAS * sx), 0);
		final int i1 = Math.min((int) Math.ceil(x + WINDOW_SIGMAS * sx) + 1, width);
		final int j0 = Math.max((int) Math.floor(y - WINDOW_SIGMAS * sy), 0);
		final int j1 = Math.min((int) Math.ceil(y + WINDOW_SIGMAS * sy) + 1, height);
		if (i0 >= i1 || j0 >= j1) return;

		final double[] px = pixelFractions(i0, i1, x, sx);
		final double[] py = pixelFractions(j0, j1, y, sy);
		for (int j = j0; j < j1; j++) {
			final double wy = photons * py[j - j0];
			final int row = j * width;
			for (int i = i0; i < i1; i++) {
				img[row + i] += wy * px[i - i0];
			}
		}
	}

	/** Fraction of a 1D Gaussian (mu, sigma) falling in each pixel lo..hi-1. */
	static double[] pixelFractions(final int lo, final int hi, final double mu,
		final double sigma)
	{
		final double[] f = new double[hi - lo];
		final double s = SQRT2 * sigma;
		for (int k = lo; k < hi; k++) {
			f[k - lo] = 0.5 * Erf.erf((k - 0.5 - mu) / s, (k + 0.5 - mu) / s);
		}
		return f;
	}
}
