package io.github.thetrappist.astigsim;

import org.apache.commons.math3.random.RandomDataGenerator;

/**
 * sCMOS camera model:
 * {@code ADU = (Poisson(QE * photons) + N(0, readNoise)) / gain + offset},
 * rounded and clipped to [0, 2^bitDepth - 1].
 */
public final class ScmosCamera {

	private final double qe, readNoise, gain, offset;
	private final int maxAdu;

	public ScmosCamera(final SimulationParameters p) {
		qe = p.quantumEfficiency;
		readNoise = p.readNoiseE;
		gain = p.gainEPerAdu;
		offset = p.offsetAdu;
		maxAdu = (1 << p.bitDepth) - 1;
	}

	/** Noise-free mean ADU for an expected photon count. */
	public double expectedAdu(final double photons) {
		return qe * photons / gain + offset;
	}

	/**
	 * Converts expected photons per pixel to a digitised frame. Values are
	 * unsigned 16-bit stored in Java shorts (read with {@code s & 0xffff}).
	 */
	public short[] acquire(final double[] photons, final RandomDataGenerator rng) {
		final short[] out = new short[photons.length];
		for (int k = 0; k < photons.length; k++) {
			final double mean = qe * photons[k];
			double electrons = mean > 0 ? rng.nextPoisson(mean) : 0;
			if (readNoise > 0) electrons += rng.nextGaussian(0, readNoise);
			final long adu = Math.round(electrons / gain + offset);
			out[k] = (short) Math.max(0, Math.min(maxAdu, adu));
		}
		return out;
	}
}
