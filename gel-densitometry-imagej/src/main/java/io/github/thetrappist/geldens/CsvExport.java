package io.github.thetrappist.geldens;

import java.io.IOException;
import java.io.Writer;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Arrays;
import java.util.List;

/**
 * Writes band results as CSV: one header row, then one row per band.
 * Coordinates are in pixels (top-left corner, width, height). Numbers always
 * use '.' as the decimal separator, whatever the system locale.
 */
public final class CsvExport {

	public static final List<String> COLUMNS = Arrays.asList("band", "band_x",
		"band_y", "band_width", "band_height", "bg_x", "bg_y", "bg_width",
		"bg_height", "band_intden", "bg_intden", "net_intden", "band_mean",
		"bg_mean", "band_saturated_px", "bg_saturated_px");

	private CsvExport() {}

	public static void write(final Writer out, final List<BandResult> results)
		throws IOException
	{
		out.write(String.join(",", COLUMNS));
		out.write("\r\n");
		for (final BandResult r : results) {
			final Box b = r.regions.band, g = r.regions.background;
			out.write(r.number + "," + b.x + "," + b.y + "," + b.width + "," +
				b.height + "," + g.x + "," + g.y + "," + g.width + "," + g.height +
				"," + number(r.band.sum) + "," + number(r.background.sum) + "," +
				number(r.net()) + "," + number(r.band.mean()) + "," + number(
					r.background.mean()) + "," + r.band.saturatedPixels + "," +
				r.background.saturatedPixels);
			out.write("\r\n");
		}
		out.flush();
	}

	/** Plain decimal, at most 6 decimals, no trailing zeros ("1234", "12.5"). */
	static String number(final double v) {
		if (Double.isNaN(v) || Double.isInfinite(v)) return "";
		if (v == 0) return "0";
		return BigDecimal.valueOf(v).setScale(6, RoundingMode.HALF_UP)
			.stripTrailingZeros().toPlainString();
	}
}
