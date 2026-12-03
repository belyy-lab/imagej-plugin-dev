package io.github.thetrappist.geldens;

import ij.IJ;
import ij.ImagePlus;
import ij.WindowManager;

import java.awt.GraphicsEnvironment;

import org.scijava.command.Command;
import org.scijava.plugin.Parameter;
import org.scijava.plugin.Plugin;

/**
 * Fiji command: measure gel bands on the current image with same-lane
 * background subtraction. Asks for two options, then runs the interactive
 * {@link DensitometryWorkflow}.
 */
@Plugin(type = Command.class,
	menuPath = "Plugins>Gel Densitometry>Measure Bands...")
public class MeasureGelBands implements Command {

	@Parameter(label = "Dark bands on light background",
		description = "Tick for stained gels (e.g. Coomassie). Values are inverted " +
			"so that stronger bands give larger numbers.")
	boolean darkBands = false;

	@Parameter(label = "Snap boxes to band centre",
		description = "Move each clicked box to the band's brightness-weighted " +
			"centre near the click.")
	boolean snapToCenter = false;

	@Override
	public void run() {
		if (GraphicsEnvironment.isHeadless()) {
			throw new IllegalStateException(
				"Gel Densitometry is interactive and needs a display.");
		}
		final ImagePlus imp = WindowManager.getCurrentImage();
		if (imp == null) {
			IJ.error("Gel Densitometry", "Please open a gel image first.");
			return;
		}
		if (imp.getNChannels() > 1) {
			IJ.error("Gel Densitometry",
				"This image has several channels. Please use a single-channel\n" +
					"(or RGB) image, e.g. split the channels first.");
			return;
		}
		new DensitometryWorkflow(imp, darkBands, snapToCenter).run();
	}

	/**
	 * Development entry point: starts ImageJ 1.x, opens the image given as the
	 * first argument (or asks for one), and runs the workflow.
	 */
	public static void main(final String... args) {
		new ij.ImageJ();
		final ImagePlus imp = args.length > 0 ? IJ.openImage(args[0]) : IJ
			.openImage();
		if (imp == null) return;
		imp.show();
		new MeasureGelBands().run();
	}
}
