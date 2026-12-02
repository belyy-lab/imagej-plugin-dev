package io.github.thetrappist.astigsim;

import org.apache.commons.math3.random.RandomDataGenerator;

/** Beads attached to the coverslip surface. Positions in nm. */
public final class Beads {

	public final double[] x, y, z;
	/** Photons per frame before bleaching. */
	public final double[] photons;
	/** Bleaching time constant in frames; infinite if bleaching is off. */
	public final double[] bleachTau;

	private Beads(final int n) {
		x = new double[n];
		y = new double[n];
		z = new double[n];
		photons = new double[n];
		bleachTau = new double[n];
	}

	public int size() {
		return x.length;
	}

	/**
	 * Places beads uniformly at random, at least {@code minSeparation} apart and
	 * {@code edgeMargin} from the image border.
	 *
	 * @throws IllegalArgumentException if the beads cannot be placed
	 */
	public static Beads place(final SimulationParameters p,
		final RandomDataGenerator rng)
	{
		return place(p, rng, 10000);
	}

	static Beads place(final SimulationParameters p,
		final RandomDataGenerator rng, final int maxAttempts)
	{
		final double px = p.pixelSize;
		// Pixel i spans [i-0.5, i+0.5) px, so the image spans [-0.5, N-0.5) px.
		final double xLo = -0.5 * px + p.edgeMargin;
		final double xHi = (p.widthPx - 0.5) * px - p.edgeMargin;
		final double yLo = -0.5 * px + p.edgeMargin;
		final double yHi = (p.heightPx - 0.5) * px - p.edgeMargin;
		if (xHi <= xLo || yHi <= yLo) {
			throw new IllegalArgumentException(
				"edgeMargin leaves no room for beads in the image");
		}

		final Beads b = new Beads(p.nBeads);
		final double minD2 = p.minSeparation * p.minSeparation;
		int placed = 0, attempts = 0;
		while (placed < p.nBeads) {
			if (++attempts > maxAttempts) {
				throw new IllegalArgumentException("Could only place " + placed + "/" +
					p.nBeads + " beads with minSeparation = " + p.minSeparation +
					" nm; reduce the number of beads or the separation, or enlarge the image.");
			}
			final double cx = rng.nextUniform(xLo, xHi);
			final double cy = rng.nextUniform(yLo, yHi);
			boolean ok = true;
			for (int k = 0; k < placed && ok; k++) {
				final double dx = cx - b.x[k], dy = cy - b.y[k];
				ok = dx * dx + dy * dy >= minD2;
			}
			if (ok) {
				b.x[placed] = cx;
				b.y[placed] = cy;
				placed++;
			}
		}

		final boolean bleach = p.bleachTauFrames > 0;
		for (int k = 0; k < p.nBeads; k++) {
			b.z[k] = p.surfaceZ;
			b.photons[k] = logNormal(rng, p.photonsMean, p.photonsCv);
			b.bleachTau[k] = bleach ? logNormal(rng, p.bleachTauFrames,
				p.bleachTauCv) : Double.POSITIVE_INFINITY;
		}
		return b;
	}

	/** Log-normal sample with the given arithmetic mean and coefficient of variation. */
	static double logNormal(final RandomDataGenerator rng, final double mean,
		final double cv)
	{
		if (cv <= 0 || mean <= 0) return mean;
		final double s2 = Math.log1p(cv * cv);
		final double mu = Math.log(mean) - 0.5 * s2;
		return Math.exp(rng.nextGaussian(mu, Math.sqrt(s2)));
	}
}
