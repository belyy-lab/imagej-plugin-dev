package io.github.thetrappist.geldens;

import static org.junit.Assert.assertEquals;

import ij.process.ByteProcessor;
import ij.process.ColorProcessor;
import ij.process.FloatProcessor;
import ij.process.ShortProcessor;

import java.util.Arrays;
import java.util.List;

import org.junit.Test;

public class GelImageTest {

	@Test
	public void sumMeanAndSaturationOn8Bit() {
		final ByteProcessor ip = new ByteProcessor(10, 10);
		ip.setValue(10);
		ip.fill();
		ip.set(2, 3, 255); // saturated pixel inside the box
		ip.set(9, 9, 255); // saturated pixel outside the box
		final GelImage gel = GelImage.fromProcessor(ip, false);
		final GelImage.RegionStats s = gel.measure(new Box(1, 2, 4, 3));
		assertEquals(12, s.pixels);
		assertEquals(11 * 10 + 255, s.sum, 1e-9);
		assertEquals((11 * 10 + 255) / 12.0, s.mean(), 1e-9);
		assertEquals(1, s.saturatedPixels);
	}

	@Test
	public void darkBandsAreInvertedAndSaturateAtZero() {
		final ByteProcessor ip = new ByteProcessor(4, 1);
		ip.set(0, 0, 200); // light background
		ip.set(1, 0, 50); // dark band
		ip.set(2, 0, 0); // black: saturated for a dark-band gel
		ip.set(3, 0, 255);
		final GelImage gel = GelImage.fromProcessor(ip, true);
		assertEquals(55, gel.measure(new Box(0, 0, 1, 1)).sum, 1e-9);
		assertEquals(205, gel.measure(new Box(1, 0, 1, 1)).sum, 1e-9);
		final GelImage.RegionStats all = gel.measure(new Box(0, 0, 4, 1));
		assertEquals(1, all.saturatedPixels);
	}

	@Test
	public void rgbUsesChannelMeanAndAnyChannelSaturation() {
		final ColorProcessor ip = new ColorProcessor(2, 1);
		ip.set(0, 0, (30 << 16) | (60 << 8) | 90); // mean 60
		ip.set(1, 0, (255 << 16) | (10 << 8) | 10); // red channel saturated
		final GelImage gel = GelImage.fromProcessor(ip, false);
		assertEquals(60, gel.measure(new Box(0, 0, 1, 1)).sum, 1e-9);
		assertEquals(1, gel.measure(new Box(0, 0, 2, 1)).saturatedPixels);
	}

	@Test
	public void sixteenBitAndFloat() {
		final ShortProcessor sp = new ShortProcessor(2, 1);
		sp.set(0, 0, 1000);
		sp.set(1, 0, 65535);
		final GelImage g16 = GelImage.fromProcessor(sp, false);
		assertEquals(66535, g16.measure(new Box(0, 0, 2, 1)).sum, 1e-9);
		assertEquals(1, g16.measure(new Box(0, 0, 2, 1)).saturatedPixels);

		final FloatProcessor fp = new FloatProcessor(2, 1, new float[] { 1.5f, 4f });
		final GelImage gf = GelImage.fromProcessor(fp, true); // inverted: max - v
		assertEquals(2.5 + 0, gf.measure(new Box(0, 0, 2, 1)).sum, 1e-6);
		assertEquals(0, gf.measure(new Box(0, 0, 2, 1)).saturatedPixels);
	}

	@Test
	public void netIsBandMinusBackground() {
		final ByteProcessor ip = new ByteProcessor(20, 20);
		ip.setValue(5);
		ip.fill();
		ip.setValue(25);
		ip.fill(new ij.gui.Roi(2, 2, 4, 2)); // band region: 8 px at 25
		final GelImage gel = GelImage.fromProcessor(ip, false);
		final Box band = new Box(2, 2, 4, 2);
		final List<BandResult> r = BandResult.measureAll(gel, BandGeometry.layout(
			band, band.translate(0, 10), Arrays.<double[]> asList()));
		assertEquals(8 * 25, r.get(0).band.sum, 1e-9);
		assertEquals(8 * 5, r.get(0).background.sum, 1e-9);
		assertEquals(8 * 20, r.get(0).net(), 1e-9);
	}

	@Test(expected = IllegalArgumentException.class)
	public void measuringPastTheEdgeFails() {
		GelImage.fromProcessor(new ByteProcessor(5, 5), false).measure(new Box(3, 3,
			3, 3));
	}

	@Test
	public void snapFindsBandCenter() {
		// A blurred horizontal band centered at (40.3, 20.7) on a background of 10.
		final int w = 80, h = 40;
		final FloatProcessor fp = new FloatProcessor(w, h);
		for (int y = 0; y < h; y++) {
			for (int x = 0; x < w; x++) {
				final double dx = (x + 0.5 - 40.3) / 6, dy = (y + 0.5 - 20.7) / 2;
				fp.setf(x, y, (float) (10 + 200 * Math.exp(-0.5 * (dx * dx + dy * dy))));
			}
		}
		final GelImage gel = GelImage.fromProcessor(fp, false);
		final double[] c = gel.refineCenter(36.5, 19.5, 31, 11, 5); // click 4 px off
		assertEquals(40.3, c[0], 0.5);
		assertEquals(20.7, c[1], 0.5);
	}

	@Test
	public void snapLeavesFlatRegionAlone() {
		final ByteProcessor ip = new ByteProcessor(30, 30);
		ip.setValue(7);
		ip.fill();
		final double[] c = GelImage.fromProcessor(ip, false).refineCenter(15.5, 15.5,
			9, 5, 5);
		assertEquals(15.5, c[0], 1e-12);
		assertEquals(15.5, c[1], 1e-12);
	}
}
