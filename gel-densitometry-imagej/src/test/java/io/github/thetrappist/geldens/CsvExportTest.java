package io.github.thetrappist.geldens;

import static org.junit.Assert.assertEquals;

import ij.process.ByteProcessor;

import java.io.IOException;
import java.io.StringWriter;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import org.junit.Test;

public class CsvExportTest {

	@Test
	public void headerAndRowsInColumnOrder() throws IOException {
		final ByteProcessor ip = new ByteProcessor(30, 30);
		ip.setValue(3);
		ip.fill();
		ip.setValue(13);
		ip.fill(new ij.gui.Roi(4, 5, 3, 2));
		final GelImage gel = GelImage.fromProcessor(ip, false);
		final Box band = new Box(4, 5, 3, 2);
		final List<BandResult> results = BandResult.measureAll(gel, BandGeometry
			.layout(band, band.translate(0, 10), Arrays.asList(new double[] { 20.5,
				6.5 })));

		final StringWriter out = new StringWriter();
		CsvExport.write(out, results);
		final String[] lines = out.toString().split("\r\n");
		assertEquals(3, lines.length);
		assertEquals(String.join(",", CsvExport.COLUMNS), lines[0]);
		// band 1: 6 px at 13 = 78; background 6 px at 3 = 18; net 60
		assertEquals("1,4,5,3,2,4,15,3,2,78,18,60,13,3,0,0", lines[1]);
		// band 2 centered on (20.5, 6.5): top-left (19, round(5.5) = 6); all background
		assertEquals("2,19,6,3,2,19,16,3,2,18,18,0,3,3,0,0", lines[2]);
	}

	@Test
	public void numbersUseDotWhateverTheLocale() {
		final Locale saved = Locale.getDefault();
		try {
			Locale.setDefault(Locale.GERMANY);
			assertEquals("1234.5", CsvExport.number(1234.5));
			assertEquals("3.333333", CsvExport.number(10 / 3.0));
			assertEquals("12345678", CsvExport.number(12345678.0));
			assertEquals("0", CsvExport.number(0.0));
			assertEquals("-2.25", CsvExport.number(-2.25));
		}
		finally {
			Locale.setDefault(saved);
		}
	}
}
