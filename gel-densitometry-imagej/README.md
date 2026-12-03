# gel-densitometry-imagej

A Fiji command for gel densitometry. It measures the integrated intensity of
a chosen band across many lanes, with background subtraction from a same-size
region in the same lane. Every band uses a box of identical size, and every
background box sits at the same position relative to its band.

## Installation

Add the "gel-densitometry-imagej-0.1.0-SNAPSHOT.jar" file into the "plugins"
directory of your Fiji installation. Then, restart Fiji.

## Use

Open a gel image, then run *Plugins › Gel Densitometry › Measure Bands...*.

**Options:**
- *Dark bands on light background*: tick this for stained gels (e.g.
  Coomassie). Values are inverted (`max − value`), so stronger bands always
  give larger numbers.
- *Snap boxes to band center*: moves each clicked box to the band's
  brightness-weighted center near the click.

**Steps:**
1. Draw a rectangle that fully surrounds the reference band. All regions get
   this size.
2. A box of the same size appears. Drag it to a background spot in the same
   lane.
3. With the multi-point tool, click the center of every other band. Alt+click
   removes a point, and dragging a point moves it.
4. All regions are drawn on the image: yellow numbered boxes are bands, cyan
   boxes are their backgrounds. Choose *Save results*, *Redo band clicks* or
   *Cancel*. Boxes that would extend past the image edge are drawn in red, and
   you are asked to redo the clicks.
5. The results appear in a table, and you choose where to save the CSV. The
   default is `<image name>_densitometry.csv` next to the image. The region
   overlay stays on the image.

## CSV columns

One row per band; band 1 is the reference band.

| Column | Meaning |
|---|---|
| `band` | Band number |
| `band_x`, `band_y`, `band_width`, `band_height` | Band box: top-left corner and size, in pixels |
| `bg_x`, `bg_y`, `bg_width`, `bg_height` | Background box, same convention |
| `band_intden`, `bg_intden` | Sum of the pixel values in the band and background boxes |
| `net_intden` | `band_intden − bg_intden` (the boxes have equal areas) |
| `band_mean`, `bg_mean` | Mean pixel value in each box |
| `band_saturated_px`, `bg_saturated_px` | Pixels at the detector limit |

## Notes

- **Pixel values** are raw stored values; the image's calibration is not
  applied. RGB images use the mean of the three channels.
- **Saturation**: a saturated pixel is at the top of the range (255, or 65535
  for 16-bit), or at 0 for dark-band gels; for RGB, in any channel.
  Saturated bands are underestimated. The confirm dialog warns about them.
  32-bit images have no saturation check.
- Multi-channel images are not supported; split the channels first. On stacks,
  the current slice is measured.

## Layout

| Class | Role |
|---|---|
| `MeasureGelBands` | The SciJava `Command`: menu entry and options dialog |
| `DensitometryWorkflow` | The interactive steps (ImageJ 1.x dialogs, ROIs, overlay), results table, CSV saving |
| `Box`, `BandPair`, `BandGeometry` | Region geometry: sizes, centring, background offsets, edge checks |
| `GelImage`, `BandResult` | Pixel values, inversion, saturation, sums, center snapping |
| `CsvExport` | CSV format (always `.` as the decimal separator) |

Everything except `MeasureGelBands` and `DensitometryWorkflow` runs without a
display and has unit tests. The interactive steps need a manual test in Fiji.
