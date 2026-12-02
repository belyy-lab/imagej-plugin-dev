package io.github.thetrappist.astigsim;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.apache.commons.math3.random.RandomDataGenerator;
import org.apache.commons.math3.random.Well19937c;

/**
 * Simulates a bead Z-stack. Independent of ImageJ, so it can be tested and
 * reused (e.g. by a future fitting command).
 * <p>
 * Frames are acquired z-major: all {@code framesPerStep} repeats at plane 0,
 * then plane 1, and so on. The frame index in that order is the
 * photobleaching clock.
 */
public final class BeadStackSimulator {

	/** Ground-truth columns; same names as the Python truth CSV (minus "fov"). */
	public static final List<String> TRUTH_COLUMNS = Arrays.asList("frame",
		"z_index", "repeat", "bead_id", "x_nm", "y_nm", "x_px", "y_px",
		"z_bead_nm", "z_focus_nm", "z_rel_nm", "sigma_x_nm", "sigma_y_nm",
		"photons", "background_photons");

	/** Simulation output. */
	public static final class Result {

		public final int width, height, nZ, nRepeats;
		public final double[] focus;
		public final Beads beads;
		/**
		 * All frames in acquisition order, row-major, unsigned 16-bit:
		 * index = ((iz * nRepeats + r) * height + y) * width + x.
		 */
		public final short[] pixels;
		/** One row per bead per frame, values in {@link #TRUTH_COLUMNS} order. */
		public final List<double[]> truth;

		Result(final int width, final int height, final int nZ,
			final int nRepeats, final double[] focus, final Beads beads,
			final short[] pixels, final List<double[]> truth)
		{
			this.width = width;
			this.height = height;
			this.nZ = nZ;
			this.nRepeats = nRepeats;
			this.focus = focus;
			this.beads = beads;
			this.pixels = pixels;
			this.truth = truth;
		}

		public int frameCount() {
			return nZ * nRepeats;
		}
	}

	private BeadStackSimulator() {}

	public static Result simulate(final SimulationParameters p) {
		p.validate();
		final RandomDataGenerator rng = new RandomDataGenerator(new Well19937c(
			p.seed));
		final ScmosCamera camera = new ScmosCamera(p);
		final Beads beads = Beads.place(p, rng);
		final double[] focus = p.focusPositions();

		final int w = p.widthPx, h = p.heightPx, nZ = focus.length,
				nR = p.framesPerStep, n = beads.size();
		final int planeSize = w * h;
		final short[] pixels = new short[nZ * nR * planeSize];
		final List<double[]> truth = new ArrayList<>(nZ * nR * n);
		final double px = p.pixelSize;
		final double[] mean = new double[planeSize];

		for (int iz = 0; iz < nZ; iz++) {
			final double[] sx = new double[n], sy = new double[n], zRel = new double[n];
			for (int b = 0; b < n; b++) {
				zRel[b] = beads.z[b] - focus[iz];
				sx[b] = PsfModel.sigmaX(zRel[b], p);
				sy[b] = PsfModel.sigmaY(zRel[b], p);
			}
			for (int r = 0; r < nR; r++) {
				final int frame = iz * nR + r;
				Arrays.fill(mean, p.backgroundPhotons);
				for (int b = 0; b < n; b++) {
					final double photons = beads.photons[b] * Math.exp(-frame /
						beads.bleachTau[b]);
					SpotRenderer.addSpot(mean, w, h, beads.x[b] / px, beads.y[b] / px,
						sx[b] / px, sy[b] / px, photons);
					truth.add(new double[] { frame, iz, r, b, beads.x[b], beads.y[b],
						beads.x[b] / px, beads.y[b] / px, beads.z[b], focus[iz], zRel[b],
						sx[b], sy[b], photons, p.backgroundPhotons });
				}
				System.arraycopy(camera.acquire(mean, rng), 0, pixels, frame *
					planeSize, planeSize);
			}
		}
		return new Result(w, h, nZ, nR, focus, beads, pixels, truth);
	}
}
