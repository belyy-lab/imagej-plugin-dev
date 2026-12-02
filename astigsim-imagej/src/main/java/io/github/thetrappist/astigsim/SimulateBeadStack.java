package io.github.thetrappist.astigsim;

import java.util.List;

import net.imagej.Dataset;
import net.imagej.DatasetService;
import net.imagej.ImageJ;
import net.imagej.ImgPlus;
import net.imagej.axis.Axes;
import net.imagej.axis.CalibratedAxis;
import net.imagej.axis.DefaultLinearAxis;
import net.imglib2.img.array.ArrayImg;
import net.imglib2.img.array.ArrayImgs;
import net.imglib2.img.basictypeaccess.array.ShortArray;
import net.imglib2.type.numeric.integer.UnsignedShortType;

import org.scijava.ItemIO;
import org.scijava.ItemVisibility;
import org.scijava.command.Command;
import org.scijava.log.LogService;
import org.scijava.plugin.Parameter;
import org.scijava.plugin.Plugin;
import org.scijava.table.DefaultGenericTable;
import org.scijava.table.DoubleColumn;
import org.scijava.table.GenericTable;

/**
 * ImageJ2 command: simulate a Z-stack of surface-bound beads imaged with an
 * astigmatic PSF on an sCMOS camera.
 * <p>
 * Outputs a calibrated 16-bit image (axes X, Y, Z; or X, Y, Time, Z when
 * several frames are taken per z step) and a ground-truth table with one row
 * per bead per frame. Sign convention: {@code z_rel = z_bead - z_focus}.
 */
@Plugin(type = Command.class,
	menuPath = "Plugins>Astigmatic Beads>Simulate Bead Z-Stack...")
public class SimulateBeadStack implements Command {

	@Parameter
	private DatasetService datasetService;

	@Parameter
	private LogService log;

	// Fields are package-private so tests can set them without the UI.

	@Parameter(visibility = ItemVisibility.MESSAGE, persist = false)
	String psfHeader = "<html><b>Astigmatic PSF</b> (nm)";
	@Parameter(label = "σ0 x (min width)", min = "1")
	double sigma0X = 120;
	@Parameter(label = "σ0 y (min width)", min = "1")
	double sigma0Y = 120;
	@Parameter(label = "Focal offset c_x")
	double cX = 250;
	@Parameter(label = "Focal offset c_y")
	double cY = -250;
	@Parameter(label = "Depth of focus d", min = "1")
	double d = 400;
	@Parameter(label = "A_x (3rd order)")
	double aX = 0;
	@Parameter(label = "B_x (4th order)")
	double bX = 0;
	@Parameter(label = "A_y (3rd order)")
	double aY = 0;
	@Parameter(label = "B_y (4th order)")
	double bY = 0;

	@Parameter(visibility = ItemVisibility.MESSAGE, persist = false)
	String cameraHeader = "<html><b>sCMOS camera</b>";
	@Parameter(label = "Width (px)", min = "4")
	int widthPx = 128;
	@Parameter(label = "Height (px)", min = "4")
	int heightPx = 128;
	@Parameter(label = "Pixel size (nm)", min = "1")
	double pixelSize = 100;
	@Parameter(label = "Quantum efficiency", min = "0.01", max = "1",
		stepSize = "0.05")
	double quantumEfficiency = 0.8;
	@Parameter(label = "Read noise (e- rms)", min = "0")
	double readNoiseE = 1.5;
	@Parameter(label = "Gain (e-/ADU)", min = "0.001")
	double gainEPerAdu = 0.5;
	@Parameter(label = "Offset (ADU)", min = "0")
	double offsetAdu = 100;
	@Parameter(label = "Bit depth", min = "8", max = "16")
	int bitDepth = 16;

	@Parameter(visibility = ItemVisibility.MESSAGE, persist = false)
	String sampleHeader = "<html><b>Beads</b> (nm)";
	@Parameter(label = "Number of beads", min = "0")
	int nBeads = 20;
	@Parameter(label = "Surface z")
	double surfaceZ = 0;
	@Parameter(label = "Min. separation", min = "0")
	double minSeparation = 2000;
	@Parameter(label = "Edge margin", min = "0")
	double edgeMargin = 1000;
	@Parameter(label = "Mean photons / frame", min = "0")
	double photonsMean = 20000;
	@Parameter(label = "Brightness CV", min = "0")
	double photonsCv = 0.3;
	@Parameter(label = "Background (photons/px)", min = "0")
	double backgroundPhotons = 20;
	@Parameter(label = "Bleaching τ (frames, 0 = off)", min = "0")
	double bleachTauFrames = 300;
	@Parameter(label = "Bleaching τ CV", min = "0")
	double bleachTauCv = 0;

	@Parameter(visibility = ItemVisibility.MESSAGE, persist = false)
	String acqHeader = "<html><b>Z-stack</b> (nm)";
	@Parameter(label = "Focus start")
	double zStart = -800;
	@Parameter(label = "Focus stop")
	double zStop = 800;
	@Parameter(label = "Focus step", min = "0.1")
	double zStep = 20;
	@Parameter(label = "Frames per step", min = "1")
	int framesPerStep = 1;
	@Parameter(label = "Exposure (s)", min = "0")
	double exposureS = 0.05;
	@Parameter(label = "Random seed")
	long seed = 0;

	@Parameter(type = ItemIO.OUTPUT, label = "Bead Z-stack")
	Dataset stack;

	@Parameter(type = ItemIO.OUTPUT, label = "Ground truth")
	GenericTable groundTruth;

	@Override
	public void run() {
		final SimulationParameters p = toParameters();
		final long t0 = System.currentTimeMillis();
		final BeadStackSimulator.Result r;
		try {
			r = BeadStackSimulator.simulate(p);
		}
		catch (final IllegalArgumentException e) {
			// Shown to the user in Fiji; nothing is output.
			throw new IllegalArgumentException("Bead simulation: " + e.getMessage(), e);
		}
		stack = toDataset(r, p);
		groundTruth = toTable(r.truth);
		if (log != null) {
			log.info(String.format("Simulated %d beads x %d frames in %d ms",
				r.beads.size(), r.frameCount(), System.currentTimeMillis() - t0));
		}
	}

	SimulationParameters toParameters() {
		final SimulationParameters p = new SimulationParameters();
		p.sigma0X = sigma0X; p.sigma0Y = sigma0Y; p.cX = cX; p.cY = cY; p.d = d;
		p.aX = aX; p.bX = bX; p.aY = aY; p.bY = bY;
		p.widthPx = widthPx; p.heightPx = heightPx; p.pixelSize = pixelSize;
		p.quantumEfficiency = quantumEfficiency; p.readNoiseE = readNoiseE;
		p.gainEPerAdu = gainEPerAdu; p.offsetAdu = offsetAdu; p.bitDepth = bitDepth;
		p.nBeads = nBeads; p.surfaceZ = surfaceZ; p.minSeparation = minSeparation;
		p.edgeMargin = edgeMargin; p.photonsMean = photonsMean;
		p.photonsCv = photonsCv; p.backgroundPhotons = backgroundPhotons;
		p.bleachTauFrames = bleachTauFrames; p.bleachTauCv = bleachTauCv;
		p.zStart = zStart; p.zStop = zStop; p.zStep = zStep;
		p.framesPerStep = framesPerStep; p.exposureS = exposureS; p.seed = seed;
		return p;
	}

	private Dataset toDataset(final BeadStackSimulator.Result r,
		final SimulationParameters p)
	{
		final double pxUm = p.pixelSize / 1000;
		final CalibratedAxis x = new DefaultLinearAxis(Axes.X, "µm", pxUm);
		final CalibratedAxis y = new DefaultLinearAxis(Axes.Y, "µm", pxUm);
		final CalibratedAxis z = new DefaultLinearAxis(Axes.Z, "µm", p.zStep / 1000,
			p.zStart / 1000);
		final ArrayImg<UnsignedShortType, ShortArray> img;
		final CalibratedAxis[] axes;
		if (r.nRepeats == 1) {
			img = ArrayImgs.unsignedShorts(r.pixels, r.width, r.height, r.nZ);
			axes = new CalibratedAxis[] { x, y, z };
		}
		else {
			// Pixel order is z-major with repeats inner, i.e. dims (x, y, t, z).
			img = ArrayImgs.unsignedShorts(r.pixels, r.width, r.height, r.nRepeats,
				r.nZ);
			final CalibratedAxis t = new DefaultLinearAxis(Axes.TIME, "s",
				p.exposureS);
			axes = new CalibratedAxis[] { x, y, t, z };
		}
		final ImgPlus<UnsignedShortType> imgPlus = new ImgPlus<>(img,
			"Simulated astigmatic beads", axes);
		imgPlus.setValidBits(p.bitDepth);
		return datasetService.create(imgPlus);
	}

	static GenericTable toTable(final List<double[]> rows) {
		final List<String> names = BeadStackSimulator.TRUTH_COLUMNS;
		final DefaultGenericTable table = new DefaultGenericTable();
		for (int c = 0; c < names.size(); c++) {
			final double[] values = new double[rows.size()];
			for (int i = 0; i < values.length; i++) values[i] = rows.get(i)[c];
			final DoubleColumn col = new DoubleColumn(names.get(c));
			col.fill(values);
			table.add(col);
		}
		return table;
	}

	/** Development entry point: launch ImageJ and open this command's dialog. */
	public static void main(final String... args) {
		final ImageJ ij = new ImageJ();
		ij.ui().showUI();
		ij.command().run(SimulateBeadStack.class, true);
	}
}
