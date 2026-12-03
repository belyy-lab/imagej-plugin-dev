package io.github.thetrappist.geldens;

import java.util.ArrayList;
import java.util.List;

/** Measured intensities of one band and its background region. */
public final class BandResult {

	/** Band number, from 1; band 1 is the reference band. */
	public final int number;
	public final BandPair regions;
	public final GelImage.RegionStats band;
	public final GelImage.RegionStats background;

	public BandResult(final int number, final BandPair regions,
		final GelImage.RegionStats band, final GelImage.RegionStats background)
	{
		this.number = number;
		this.regions = regions;
		this.band = band;
		this.background = background;
	}

	/** Band minus background integrated intensity (regions have equal size). */
	public double net() {
		return band.sum - background.sum;
	}

	/** Measures every band/background pair. */
	public static List<BandResult> measureAll(final GelImage gel,
		final List<BandPair> pairs)
	{
		final List<BandResult> out = new ArrayList<>();
		for (int i = 0; i < pairs.size(); i++) {
			final BandPair p = pairs.get(i);
			out.add(new BandResult(i + 1, p, gel.measure(p.band), gel.measure(
				p.background)));
		}
		return out;
	}
}
