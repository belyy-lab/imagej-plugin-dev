package io.github.thetrappist.geldens;

import java.util.ArrayList;
import java.util.List;

/** Places band and background regions. No ImageJ dependency. */
public final class BandGeometry {

	private BandGeometry() {}

	/**
	 * Center of the pixel that contains {@code c}. Point clicks are stored as
	 * pixel indices (or sub-pixel positions); either way the box is centered on
	 * the clicked pixel.
	 */
	public static double pixelCenter(final double c) {
		return Math.floor(c) + 0.5;
	}

	/**
	 * Background box with the band's size, centered where the user put the
	 * background box (in case the user resized it).
	 */
	public static Box sameSizeAs(final Box band, final Box drawnBackground) {
		return Box.centeredAt(drawnBackground.centerX(), drawnBackground.centerY(),
			band.width, band.height);
	}

	/**
	 * Initial position for the background box: directly below the band with a
	 * small gap, or above it if there is no room below. The user moves it to
	 * the right place.
	 */
	public static Box defaultBackground(final Box band, final int imageWidth,
		final int imageHeight)
	{
		final int gap = Math.max(2, band.height / 2);
		final Box below = band.translate(0, band.height + gap);
		if (below.fitsIn(imageWidth, imageHeight)) return below;
		final Box above = band.translate(0, -(band.height + gap));
		if (above.fitsIn(imageWidth, imageHeight)) return above;
		return band;
	}

	/**
	 * All band/background pairs: the reference pair first, then one pair per
	 * center. Every band box has the reference band's size and every background
	 * box sits at the same offset from its band as the reference background.
	 *
	 * @param centers band centers as {x, y}, in ImageJ coordinates
	 */
	public static List<BandPair> layout(final Box referenceBand,
		final Box referenceBackground, final List<double[]> centers)
	{
		final int dx = referenceBackground.x - referenceBand.x;
		final int dy = referenceBackground.y - referenceBand.y;
		final List<BandPair> pairs = new ArrayList<>();
		pairs.add(new BandPair(referenceBand, referenceBackground));
		for (final double[] c : centers) {
			final Box band = Box.centeredAt(c[0], c[1], referenceBand.width,
				referenceBand.height);
			pairs.add(new BandPair(band, band.translate(dx, dy)));
		}
		return pairs;
	}

	/**
	 * Problems that prevent measuring, e.g. regions that extend past the image
	 * edge. Bands are numbered from 1. Empty if all is well.
	 */
	public static List<String> problems(final List<BandPair> pairs,
		final int imageWidth, final int imageHeight)
	{
		final List<String> out = new ArrayList<>();
		for (int i = 0; i < pairs.size(); i++) {
			final BandPair p = pairs.get(i);
			if (!p.band.fitsIn(imageWidth, imageHeight)) {
				out.add("Band " + (i + 1) + " extends past the image edge.");
			}
			if (!p.background.fitsIn(imageWidth, imageHeight)) {
				out.add("Background of band " + (i + 1) +
					" extends past the image edge.");
			}
		}
		return out;
	}
}
