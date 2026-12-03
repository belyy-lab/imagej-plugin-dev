package io.github.thetrappist.geldens;

/** One band region and its background region; both have the same size. */
public final class BandPair {

	public final Box band;
	public final Box background;

	public BandPair(final Box band, final Box background) {
		if (band.width != background.width || band.height != background.height) {
			throw new IllegalArgumentException(
				"band and background regions must have the same size");
		}
		this.band = band;
		this.background = background;
	}
}
