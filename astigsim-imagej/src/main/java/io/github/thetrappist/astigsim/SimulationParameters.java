package io.github.thetrappist.astigsim;

/**
 * All simulation parameters, with the same names, units and defaults as the
 * Python {@code astigsim} package. Lengths are in nanometres unless the name
 * says otherwise.
 */
public class SimulationParameters {

	// ----- PSF: sigma(z) = sigma0 * sqrt(1 + u^2 + A u^3 + B u^4), u = (z - c) / d
	public double sigma0X = 120;
	public double sigma0Y = 120;
	public double cX = 250;
	public double cY = -250;
	public double d = 400;
	public double aX = 0;
	public double bX = 0;
	public double aY = 0;
	public double bY = 0;

	// ----- sCMOS camera
	public int widthPx = 128;
	public int heightPx = 128;
	public double pixelSize = 100; // nm, back-projected into the sample
	public double quantumEfficiency = 0.8;
	public double readNoiseE = 1.5; // rms electrons
	public double gainEPerAdu = 0.5; // electrons per ADU
	public double offsetAdu = 100;
	public int bitDepth = 16;

	// ----- Sample (beads on the coverslip surface)
	public int nBeads = 20;
	public double surfaceZ = 0;
	public double minSeparation = 2000;
	public double edgeMargin = 1000;
	public double photonsMean = 20000;
	public double photonsCv = 0.3;
	public double backgroundPhotons = 20; // per pixel per frame
	/** Photobleaching time constant in frames; <= 0 disables bleaching. */
	public double bleachTauFrames = 300;
	public double bleachTauCv = 0;

	// ----- Acquisition
	public double zStart = -800;
	public double zStop = 800;
	public double zStep = 20;
	public int framesPerStep = 1;
	public double exposureS = 0.05;

	public long seed = 0;

	/** Focal-plane positions, nm, from zStart to zStop inclusive. */
	public double[] focusPositions() {
		final int n = (int) Math.round((zStop - zStart) / zStep) + 1;
		final double[] z = new double[n];
		for (int i = 0; i < n; i++) z[i] = zStart + zStep * i;
		return z;
	}

	/** @throws IllegalArgumentException if any parameter is out of range. */
	public void validate() {
		require(widthPx >= 4 && heightPx >= 4, "image must be at least 4x4 pixels");
		require(pixelSize > 0, "pixelSize must be > 0");
		require(sigma0X > 0 && sigma0Y > 0 && d > 0, "sigma0 and d must be > 0");
		require(quantumEfficiency > 0 && quantumEfficiency <= 1, "quantum efficiency must be in (0, 1]");
		require(gainEPerAdu > 0, "gain must be > 0");
		require(readNoiseE >= 0, "read noise must be >= 0");
		require(bitDepth >= 8 && bitDepth <= 16, "bit depth must be 8-16");
		require(nBeads >= 0, "nBeads must be >= 0");
		require(photonsMean >= 0 && photonsCv >= 0, "photon mean and CV must be >= 0");
		require(backgroundPhotons >= 0, "background must be >= 0");
		require(zStep > 0, "zStep must be > 0");
		require(zStop >= zStart, "zStop must be >= zStart");
		require(framesPerStep >= 1, "framesPerStep must be >= 1");
	}

	private static void require(final boolean ok, final String msg) {
		if (!ok) throw new IllegalArgumentException(msg);
	}
}
