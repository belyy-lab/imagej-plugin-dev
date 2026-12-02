package io.github.thetrappist.astigsim;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.List;

import org.apache.commons.math3.random.RandomDataGenerator;
import org.apache.commons.math3.random.Well19937c;
import org.junit.Test;

/** Tests of the ImageJ-independent simulation code. */
public class SimulatorTest {

	private static SimulationParameters small() {
		final SimulationParameters p = new SimulationParameters();
		p.widthPx = p.heightPx = 48;
		p.pixelSize = 100;
		p.nBeads = 3;
		p.minSeparation = 1200;
		p.edgeMargin = 800;
		p.zStart = -200;
		p.zStop = 200;
		p.zStep = 100;
		return p;
	}

	private static int col(final String name) {
		return BeadStackSimulator.TRUTH_COLUMNS.indexOf(name);
	}

	@Test
	public void sigmaCurvesMinimumAndCrossing() {
		final SimulationParameters p = new SimulationParameters();
		assertEquals(p.sigma0X, PsfModel.sigmaX(p.cX, p), 1e-9);
		assertEquals(p.sigma0Y, PsfModel.sigmaY(p.cY, p), 1e-9);
		assertEquals(PsfModel.sigmaX(0, p), PsfModel.sigmaY(0, p), 1e-9);
		// above focus x is narrower; below focus y is narrower
		assertTrue(PsfModel.sigmaX(300, p) < PsfModel.sigmaY(300, p));
		assertTrue(PsfModel.sigmaY(-300, p) < PsfModel.sigmaX(-300, p));
	}

	@Test
	public void renderConservesFluxAndMoments() {
		final int w = 64, h = 64;
		final double[] img = new double[w * h];
		SpotRenderer.addSpot(img, w, h, 31.3, 30.7, 2.0, 3.5, 1e4);
		double sum = 0, mx = 0, my = 0;
		for (int j = 0; j < h; j++) for (int i = 0; i < w; i++) {
			final double v = img[j * w + i];
			sum += v; mx += v * i; my += v * j;
		}
		assertEquals(1e4, sum, 1e-2);
		mx /= sum; my /= sum;
		assertEquals(31.3, mx, 1e-6);
		assertEquals(30.7, my, 1e-6);
		double vx = 0, vy = 0;
		for (int j = 0; j < h; j++) for (int i = 0; i < w; i++) {
			final double v = img[j * w + i] / sum;
			vx += v * (i - mx) * (i - mx);
			vy += v * (j - my) * (j - my);
		}
		// pixel integration adds 1/12 px^2 to the variance
		assertEquals(4.0 + 1.0 / 12, vx, 1e-3 * vx);
		assertEquals(12.25 + 1.0 / 12, vy, 1e-3 * vy);
	}

	@Test
	public void cameraMeanAndVariance() {
		final SimulationParameters p = new SimulationParameters();
		p.readNoiseE = 2.0;
		final ScmosCamera cam = new ScmosCamera(p);
		final double[] photons = new double[200 * 200];
		java.util.Arrays.fill(photons, 50);
		final short[] frame = cam.acquire(photons, new RandomDataGenerator(
			new Well19937c(1)));
		double m = 0, m2 = 0;
		for (final short s : frame) {
			final int v = s & 0xffff;
			m += v; m2 += (double) v * v;
		}
		m /= frame.length;
		final double var = m2 / frame.length - m * m;
		final double eMean = p.quantumEfficiency * 50;
		assertEquals(eMean / p.gainEPerAdu + p.offsetAdu, m, 0.01 * m);
		final double eVar = eMean + p.readNoiseE * p.readNoiseE;
		final double expVar = eVar / (p.gainEPerAdu * p.gainEPerAdu) + 1.0 / 12;
		assertEquals(expVar, var, 0.05 * expVar);
	}

	@Test
	public void beadPlacementConstraints() {
		final SimulationParameters p = new SimulationParameters();
		p.widthPx = p.heightPx = 64;
		p.pixelSize = 100;
		p.nBeads = 10;
		p.minSeparation = 1000;
		p.edgeMargin = 500;
		final Beads b = Beads.place(p, new RandomDataGenerator(new Well19937c(0)));
		final double lo = -0.5 * p.pixelSize + p.edgeMargin;
		final double hi = (p.widthPx - 0.5) * p.pixelSize - p.edgeMargin;
		for (int i = 0; i < b.size(); i++) {
			assertTrue(b.x[i] >= lo && b.x[i] <= hi);
			for (int k = i + 1; k < b.size(); k++) {
				assertTrue(Math.hypot(b.x[i] - b.x[k], b.y[i] - b.y[k]) >= 1000);
			}
		}
	}

	@Test(expected = IllegalArgumentException.class)
	public void impossiblePlacementThrows() {
		final SimulationParameters p = new SimulationParameters();
		p.widthPx = p.heightPx = 16;
		p.nBeads = 50;
		p.minSeparation = 1000;
		p.edgeMargin = 100;
		Beads.place(p, new RandomDataGenerator(new Well19937c(0)), 500);
	}

	@Test
	public void stackMatchesTruth() {
		final SimulationParameters p = small();
		final BeadStackSimulator.Result r = BeadStackSimulator.simulate(p);
		assertEquals(5, r.nZ);
		assertEquals(5 * 48 * 48, r.pixels.length);
		assertEquals(5 * 3, r.truth.size());
		final List<double[]> t = r.truth;
		for (final double[] row : t) {
			assertEquals(row[col("z_bead_nm")] - row[col("z_focus_nm")],
				row[col("z_rel_nm")], 1e-9);
		}
		// brightest pixel of every frame sits on a bead
		final int plane = 48 * 48;
		for (int iz = 0; iz < r.nZ; iz++) {
			int best = 0;
			for (int k = 1; k < plane; k++) {
				if ((r.pixels[iz * plane + k] & 0xffff) > (r.pixels[iz * plane + best] &
					0xffff)) best = k;
			}
			final int bi = best % 48, bj = best / 48;
			double dmin = Double.MAX_VALUE;
			for (int b = 0; b < r.beads.size(); b++) {
				dmin = Math.min(dmin, Math.hypot(r.beads.x[b] / p.pixelSize - bi,
					r.beads.y[b] / p.pixelSize - bj));
			}
			assertTrue("max pixel " + dmin + " px from nearest bead", dmin < 1.5);
		}
	}

	@Test
	public void repeatsAndBleaching() {
		final SimulationParameters p = small();
		p.framesPerStep = 3;
		p.bleachTauFrames = 10;
		final BeadStackSimulator.Result r = BeadStackSimulator.simulate(p);
		assertEquals(15, r.frameCount());
		int expectedFrame = 0;
		double prev = Double.NaN;
		for (final double[] row : r.truth) {
			if (row[col("bead_id")] != 0) continue;
			assertEquals(expectedFrame++, row[col("frame")], 0);
			if (!Double.isNaN(prev)) {
				assertEquals(Math.exp(-0.1), row[col("photons")] / prev, 1e-9);
			}
			prev = row[col("photons")];
		}
		assertEquals(15, expectedFrame);
	}

	@Test
	public void reproducibleWithSeed() {
		final SimulationParameters p = small();
		assertArrayEquals(BeadStackSimulator.simulate(p).pixels, BeadStackSimulator
			.simulate(p).pixels);
	}
}
