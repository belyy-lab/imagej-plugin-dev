package io.github.thetrappist.geldens;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assume.assumeTrue;

import ij.IJ;
import ij.ImagePlus;

import java.io.File;

import org.junit.Test;

/**
 * Sanity check on the real test gel. test_data/ is not in git, so this test is
 * skipped where the file is missing.
 */
public class TestGelFileTest {

	private static final File GEL = new File("../test_data/Test-gel-1.tif");

	@Test
	public void readsTheTestGel() {
		assumeTrue("test gel not present", GEL.isFile());
		final ImagePlus imp = IJ.openImage(GEL.getPath());
		assertNotNull(imp);
		assertEquals(ImagePlus.COLOR_RGB, imp.getType());
		final GelImage gel = GelImage.fromProcessor(imp.getProcessor(), false);
		assertEquals(1122, gel.width);
		assertEquals(897, gel.height);
		final GelImage.RegionStats all = gel.measure(new Box(0, 0, gel.width,
			gel.height));
		// Dark fluorescent gel (mean ~14) with some saturated bands.
		assertEquals(14.3, all.mean(), 0.5);
		assertTrue(all.saturatedPixels >= 1101);
	}
}
