package io.github.thetrappist.geldens;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.Test;

public class BandGeometryTest {

	@Test
	public void oddBoxIsCenteredOnClickedPixel() {
		// click in pixel 10 -> center 10.5; a 5-wide box covers pixels 8..12
		final Box b = Box.centeredAt(BandGeometry.pixelCenter(10.0),
			BandGeometry.pixelCenter(20.7), 5, 3);
		assertEquals(new Box(8, 19, 5, 3), b);
		assertEquals(10.5, b.centerX(), 1e-12);
		assertEquals(20.5, b.centerY(), 1e-12);
	}

	@Test
	public void evenBoxIsWithinHalfAPixel() {
		final Box b = Box.centeredAt(10.5, 10.5, 4, 4);
		assertEquals(0.5, Math.abs(b.centerX() - 10.5), 1e-12);
	}

	@Test
	public void layoutKeepsSizeAndBackgroundOffset() {
		final Box band = new Box(100, 50, 40, 12);
		final Box bg = new Box(100, 80, 40, 12); // 30 px below the band
		final List<double[]> clicks = Arrays.asList(new double[] { 200.5, 60.5 },
			new double[] { 300.5, 52.5 });
		final List<BandPair> pairs = BandGeometry.layout(band, bg, clicks);

		assertEquals(3, pairs.size());
		assertEquals(band, pairs.get(0).band); // reference band is band 1
		assertEquals(bg, pairs.get(0).background);
		for (final BandPair p : pairs) {
			assertEquals(40, p.band.width);
			assertEquals(12, p.band.height);
			assertEquals(0, p.background.x - p.band.x);
			assertEquals(30, p.background.y - p.band.y);
		}
		assertEquals(200.5, pairs.get(1).band.centerX(), 0.5);
		assertEquals(60.5, pairs.get(1).band.centerY(), 0.5);
	}

	@Test
	public void noClicksMeansReferenceBandOnly() {
		final Box band = new Box(1, 1, 3, 3);
		final List<BandPair> pairs = BandGeometry.layout(band, band.translate(0,
			5), Collections.<double[]> emptyList());
		assertEquals(1, pairs.size());
	}

	@Test
	public void resizedBackgroundIsRestoredToBandSize() {
		final Box band = new Box(0, 0, 10, 4);
		final Box drawn = new Box(50, 50, 20, 8); // user enlarged it; center (60, 54)
		final Box bg = BandGeometry.sameSizeAs(band, drawn);
		assertEquals(10, bg.width);
		assertEquals(4, bg.height);
		assertEquals(60, bg.centerX(), 1e-12);
		assertEquals(54, bg.centerY(), 1e-12);
	}

	@Test
	public void defaultBackgroundGoesBelowOrAbove() {
		final Box band = new Box(10, 10, 20, 10);
		final Box below = BandGeometry.defaultBackground(band, 100, 100);
		assertTrue(below.y > band.y + band.height - 1);
		final Box nearBottom = new Box(10, 85, 20, 10);
		final Box above = BandGeometry.defaultBackground(nearBottom, 100, 100);
		assertTrue(above.y + above.height <= nearBottom.y);
		assertTrue(above.fitsIn(100, 100));
	}

	@Test
	public void problemsReportBoxesPastTheEdge() {
		final Box band = new Box(0, 0, 10, 10);
		final List<BandPair> pairs = BandGeometry.layout(band, band.translate(0, 20),
			// band 2 spans x 92..101 (past a 100 px image); band 3's background y 95..104
			Arrays.asList(new double[] { 97, 5 }, new double[] { 50, 80 }));
		final List<String> problems = BandGeometry.problems(pairs, 100, 100);
		assertEquals(Arrays.asList("Band 2 extends past the image edge.",
			"Background of band 2 extends past the image edge.",
			"Background of band 3 extends past the image edge."), problems);
		assertFalse(new Box(-1, 0, 2, 2).fitsIn(10, 10));
		assertTrue(new Box(8, 8, 2, 2).fitsIn(10, 10));
	}

	@Test(expected = IllegalArgumentException.class)
	public void pairsMustHaveEqualSizes() {
		new BandPair(new Box(0, 0, 4, 4), new Box(0, 0, 5, 4));
	}
}
