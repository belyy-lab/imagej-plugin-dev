package io.github.thetrappist.astigsim;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

import net.imagej.Dataset;
import net.imagej.DatasetService;
import net.imagej.axis.Axes;
import net.imagej.axis.CalibratedAxis;
import net.imagej.axis.LinearAxis;
import net.imglib2.type.numeric.integer.UnsignedShortType;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.scijava.Context;
import org.scijava.table.GenericTable;

/**
 * Runs the ImageJ2 command headlessly. The command is created and injected
 * directly (not through CommandService) so no parameter values are saved to
 * the user's preferences.
 */
public class SimulateBeadStackTest {

	private Context context;

	@Before
	public void setUp() {
		context = new Context(DatasetService.class);
	}

	@After
	public void tearDown() {
		context.dispose();
	}

	private SimulateBeadStack command() {
		final SimulateBeadStack cmd = new SimulateBeadStack();
		context.inject(cmd);
		cmd.widthPx = cmd.heightPx = 40;
		cmd.pixelSize = 100;
		cmd.nBeads = 2;
		cmd.minSeparation = 1000; // default 2000 nm barely fits in 40 px
		cmd.zStep = 400; // -800..800 -> 5 planes
		return cmd;
	}

	@Test
	public void outputsCalibratedStackAndTable() {
		final SimulateBeadStack cmd = command();
		cmd.run();

		final Dataset ds = cmd.stack;
		assertNotNull(ds);
		assertEquals(3, ds.numDimensions());
		assertEquals(40, ds.dimension(0));
		assertEquals(40, ds.dimension(1));
		assertEquals(5, ds.dimension(2));
		assertEquals(Axes.Z, ds.axis(2).type());
		assertEquals(16, ds.getValidBits());
		assertEquals(UnsignedShortType.class, ds.getType().getClass());

		final CalibratedAxis x = ds.axis(0), z = ds.axis(2);
		assertEquals("µm", x.unit());
		assertEquals(cmd.pixelSize / 1000, x.calibratedValue(1) - x.calibratedValue(0),
			1e-12);
		assertEquals(-0.8, ((LinearAxis) z).origin(), 1e-12);
		assertEquals(0.4, ((LinearAxis) z).scale(), 1e-12);

		final GenericTable t = cmd.groundTruth;
		assertEquals(BeadStackSimulator.TRUTH_COLUMNS.size(), t.getColumnCount());
		assertEquals(5 * 2, t.getRowCount());
		assertEquals("z_rel_nm", t.getColumnHeader(10));
		assertEquals(800.0, (Double) t.get("z_rel_nm", 0), 1e-9);
	}

	@Test
	public void repeatsGoOnTimeAxis() {
		final SimulateBeadStack cmd = command();
		cmd.framesPerStep = 3;
		cmd.run();
		final Dataset ds = cmd.stack;
		assertEquals(4, ds.numDimensions());
		assertEquals(Axes.TIME, ds.axis(2).type());
		assertEquals(3, ds.dimension(2));
		assertEquals(Axes.Z, ds.axis(3).type());
		assertEquals(5, ds.dimension(3));
	}

	@Test
	public void pixelsMatchSimulatorForSameSeed() {
		final SimulateBeadStack cmd = command();
		cmd.run();
		final BeadStackSimulator.Result r = BeadStackSimulator.simulate(cmd
			.toParameters());
		final net.imglib2.Cursor<?> c = cmd.stack.getImgPlus().getImg().cursor();
		int k = 0;
		while (c.hasNext()) {
			final int v = ((UnsignedShortType) c.next()).get();
			assertEquals(r.pixels[k++] & 0xffff, v);
		}
		assertEquals(r.pixels.length, k);
	}
}
