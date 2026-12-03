package io.github.thetrappist.geldens;

import ij.IJ;
import ij.ImagePlus;
import ij.gui.GenericDialog;
import ij.gui.Overlay;
import ij.gui.PointRoi;
import ij.gui.Roi;
import ij.gui.Toolbar;
import ij.gui.WaitForUserDialog;
import ij.io.FileInfo;
import ij.io.SaveDialog;
import ij.measure.ResultsTable;
import ij.process.FloatPolygon;

import java.awt.Color;
import java.awt.Rectangle;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * The interactive steps, using ImageJ 1.x dialogs and ROIs:
 * <ol>
 * <li>draw a rectangle around the reference band;</li>
 * <li>drag a same-size box to a background spot in the same lane;</li>
 * <li>click the other bands (multi-point tool);</li>
 * <li>review the overlay of all regions and confirm (or redo the clicks);</li>
 * <li>results are shown in a table and saved as CSV.</li>
 * </ol>
 * Must not run on the event dispatch thread: the "wait for user" dialogs
 * block the calling thread until the user clicks OK.
 */
public final class DensitometryWorkflow {

	private static final String TITLE = "Gel Densitometry";
	private static final Color BAND_COLOR = Color.YELLOW;
	private static final Color BACKGROUND_COLOR = Color.CYAN;
	private static final Color PROBLEM_COLOR = Color.RED;
	private static final int SNAP_PASSES = 5;

	private final ImagePlus imp;
	private final boolean darkBands;
	private final boolean snapToCenter;

	public DensitometryWorkflow(final ImagePlus imp, final boolean darkBands,
		final boolean snapToCenter)
	{
		this.imp = imp;
		this.darkBands = darkBands;
		this.snapToCenter = snapToCenter;
	}

	/** Runs all steps. Returns false if the user cancelled. */
	public boolean run() {
		final GelImage gel = GelImage.fromProcessor(imp.getProcessor(), darkBands);
		final Overlay previousOverlay = imp.getOverlay();

		final Box band = askForReferenceBand();
		if (band == null) return cancelled(previousOverlay);
		final Box background = askForBackground(band);
		if (background == null) return cancelled(previousOverlay);

		PointRoi clicks = null;
		List<BandResult> results;
		while (true) {
			final Clicks answer = askForOtherBands(band, background, clicks);
			if (answer.cancelled) return cancelled(previousOverlay);
			clicks = answer.points;

			final List<double[]> centers = centersOf(clicks, gel, band);
			final List<BandPair> pairs = BandGeometry.layout(band, background,
				centers);
			final List<String> problems = BandGeometry.problems(pairs, gel.width,
				gel.height);
			showRegions(pairs);
			if (!problems.isEmpty()) {
				IJ.showMessage(TITLE, String.join("\n", problems) +
					"\n \nRegions in red don't fit in the image. Please redo the clicks.");
				continue;
			}
			results = BandResult.measureAll(gel, pairs);
			final Decision d = confirm(results);
			if (d == Decision.CANCEL) return cancelled(previousOverlay);
			if (d == Decision.SAVE) break;
		}

		imp.deleteRoi();
		showTable(results);
		saveCsv(results);
		return true;
	}

	// ------------------------------------------------------------ steps

	private Box askForReferenceBand() {
		IJ.setTool(Toolbar.RECTANGLE);
		while (true) {
			final WaitForUserDialog dlg = new WaitForUserDialog(TITLE +
				" - step 1 of 3",
				"Draw a rectangle that fully surrounds the reference band\n" +
					"(rectangle tool), then click OK.\n \n" +
					"All band and background regions will have this size.");
			dlg.show();
			if (dlg.escPressed()) return null;
			final Roi roi = imp.getRoi();
			if (roi == null || roi.getType() != Roi.RECTANGLE) {
				IJ.showMessage(TITLE, "Please draw a rectangle around the band first.");
				continue;
			}
			final Box b = toBox(roi.getBounds());
			if (!b.fitsIn(imp.getWidth(), imp.getHeight())) {
				IJ.showMessage(TITLE, "The rectangle must lie inside the image.");
				continue;
			}
			return b;
		}
	}

	private Box askForBackground(final Box band) {
		final Overlay ov = new Overlay();
		ov.add(roiFor(band, BAND_COLOR, "1"));
		imp.setOverlay(ov);
		final Box start = BandGeometry.defaultBackground(band, imp.getWidth(), imp
			.getHeight());
		imp.setRoi(new Roi(start.x, start.y, start.width, start.height));
		IJ.setTool(Toolbar.RECTANGLE);
		while (true) {
			final WaitForUserDialog dlg = new WaitForUserDialog(TITLE +
				" - step 2 of 3",
				"Drag the selected box to a background spot in the SAME lane,\n" +
					"then click OK. (Drag it by its inside; its size stays the\n" +
					"same as the band's.)\n \n" +
					"Every band will use a background region at this same\n" +
					"position relative to the band.");
			dlg.show();
			if (dlg.escPressed()) return null;
			final Roi roi = imp.getRoi();
			if (roi == null || !roi.isArea()) {
				IJ.showMessage(TITLE, "Please place a box on the background first.");
				imp.setRoi(new Roi(start.x, start.y, start.width, start.height));
				continue;
			}
			final Box bg = BandGeometry.sameSizeAs(band, toBox(roi.getBounds()));
			if (!bg.fitsIn(imp.getWidth(), imp.getHeight())) {
				IJ.showMessage(TITLE, "The background box must lie inside the image.");
				imp.setRoi(new Roi(bg.x, bg.y, bg.width, bg.height));
				continue;
			}
			return bg;
		}
	}

	/** Answer to step 3: the clicked points (null if none), or cancelled. */
	private static final class Clicks {

		final boolean cancelled;
		final PointRoi points;

		Clicks(final boolean cancelled, final PointRoi points) {
			this.cancelled = cancelled;
			this.points = points;
		}
	}

	private Clicks askForOtherBands(final Box band, final Box background,
		final PointRoi previous)
	{
		showRegions(BandGeometry.layout(band, background,
			new ArrayList<double[]>()));
		imp.deleteRoi();
		if (previous != null) imp.setRoi(previous);
		IJ.setTool("multipoint");
		final WaitForUserDialog dlg = new WaitForUserDialog(TITLE +
			" - step 3 of 3",
			"Click the center of every OTHER band to measure\n" +
				"(multi-point tool). Band 1 is already placed.\n \n" +
				"To remove a point: Alt+click it. To move one: drag it.\n" +
				"Click OK when done (no clicks = measure band 1 only).");
		dlg.show();
		if (dlg.escPressed()) return new Clicks(true, null);
		final Roi roi = imp.getRoi();
		return new Clicks(false, roi instanceof PointRoi ? (PointRoi) roi : null);
	}

	private List<double[]> centersOf(final PointRoi clicks, final GelImage gel,
		final Box band)
	{
		final List<double[]> centers = new ArrayList<>();
		if (clicks == null) return centers;
		final FloatPolygon fp = clicks.getFloatPolygon();
		for (int i = 0; i < fp.npoints; i++) {
			double cx = BandGeometry.pixelCenter(fp.xpoints[i]);
			double cy = BandGeometry.pixelCenter(fp.ypoints[i]);
			if (snapToCenter) {
				final double[] c = gel.refineCenter(cx, cy, band.width, band.height,
					SNAP_PASSES);
				cx = c[0];
				cy = c[1];
			}
			centers.add(new double[] { cx, cy });
		}
		return centers;
	}

	private enum Decision { SAVE, REDO, CANCEL }

	private Decision confirm(final List<BandResult> results) {
		final StringBuilder msg = new StringBuilder();
		msg.append(results.size()).append(results.size() == 1 ? " band" : " bands")
			.append(" ready to measure.\n")
			.append("Yellow boxes = bands (numbered), cyan boxes = their background.\n")
			.append("Check the regions on the image before saving.");
		final List<String> saturated = new ArrayList<>();
		for (final BandResult r : results) {
			if (r.band.saturatedPixels > 0) {
				saturated.add(r.number + " (" + r.band.saturatedPixels + " px)");
			}
		}
		if (!saturated.isEmpty()) {
			msg.append("\n \nWARNING: saturated pixels in band ")
				.append(String.join(", ", saturated))
				.append(".\nTheir intensities are underestimated; consider a shorter exposure.");
		}
		final GenericDialog gd = new GenericDialog(TITLE + " - confirm");
		gd.addMessage(msg.toString());
		gd.enableYesNoCancel("Save results", "Redo band clicks");
		gd.showDialog();
		if (gd.wasCanceled()) return Decision.CANCEL;
		return gd.wasOKed() ? Decision.SAVE : Decision.REDO;
	}

	// ------------------------------------------------------------ output

	private void showTable(final List<BandResult> results) {
		final ResultsTable rt = new ResultsTable();
		for (final BandResult r : results) {
			final Box b = r.regions.band, g = r.regions.background;
			rt.incrementCounter();
			rt.addValue("band", r.number);
			rt.addValue("band_x", b.x);
			rt.addValue("band_y", b.y);
			rt.addValue("band_width", b.width);
			rt.addValue("band_height", b.height);
			rt.addValue("bg_x", g.x);
			rt.addValue("bg_y", g.y);
			rt.addValue("band_intden", r.band.sum);
			rt.addValue("bg_intden", r.background.sum);
			rt.addValue("net_intden", r.net());
			rt.addValue("band_saturated_px", r.band.saturatedPixels);
		}
		rt.show(TITLE + " - " + imp.getTitle());
	}

	private void saveCsv(final List<BandResult> results) {
		final FileInfo fi = imp.getOriginalFileInfo();
		final String dir = fi != null && fi.directory != null && !fi.directory
			.isEmpty() ? fi.directory : null;
		final SaveDialog sd = new SaveDialog("Save band intensities as CSV", dir,
			baseName(imp.getTitle()) + "_densitometry", ".csv");
		if (sd.getFileName() == null) {
			IJ.log(TITLE + ": results not saved (save dialog cancelled). " +
				"They are still in the results table.");
			return;
		}
		final File file = new File(sd.getDirectory(), sd.getFileName());
		try (Writer w = new OutputStreamWriter(new FileOutputStream(file),
			StandardCharsets.UTF_8))
		{
			CsvExport.write(w, results);
			IJ.log(TITLE + ": saved " + results.size() + " bands to " + file);
		}
		catch (final IOException e) {
			IJ.error(TITLE, "Could not save " + file + ":\n" + e.getMessage());
		}
	}

	// ------------------------------------------------------------ helpers

	private void showRegions(final List<BandPair> pairs) {
		final Overlay ov = new Overlay();
		for (int i = 0; i < pairs.size(); i++) {
			final BandPair p = pairs.get(i);
			final boolean bandOk = p.band.fitsIn(imp.getWidth(), imp.getHeight());
			final boolean bgOk = p.background.fitsIn(imp.getWidth(), imp.getHeight());
			ov.add(roiFor(p.band, bandOk ? BAND_COLOR : PROBLEM_COLOR, String
				.valueOf(i + 1)));
			ov.add(roiFor(p.background, bgOk ? BACKGROUND_COLOR : PROBLEM_COLOR,
				"bg" + (i + 1)));
		}
		ov.drawLabels(true);
		ov.drawNames(true);
		imp.setOverlay(ov);
	}

	private static Roi roiFor(final Box b, final Color color, final String name) {
		final Roi r = new Roi(b.x, b.y, b.width, b.height);
		r.setStrokeColor(color);
		r.setName(name);
		return r;
	}

	private static Box toBox(final Rectangle r) {
		return new Box(r.x, r.y, r.width, r.height);
	}

	private boolean cancelled(final Overlay previousOverlay) {
		imp.deleteRoi();
		imp.setOverlay(previousOverlay);
		IJ.log(TITLE + ": cancelled.");
		return false;
	}

	static String baseName(final String title) {
		final int dot = title.lastIndexOf('.');
		return dot > 0 ? title.substring(0, dot) : title;
	}
}
