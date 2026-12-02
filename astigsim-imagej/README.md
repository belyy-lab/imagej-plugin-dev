# astigsim-imagej

An ImageJ2 / Fiji command that simulates Z-stacks of fluorescent beads on a
coverslip, imaged with an astigmatic PSF. Use it to develop and test 3D SMLM
calibration. It is a Java port of the Python
[`astigsim`](../../Claude-tests) package and uses the same model, parameter
names, defaults and coordinate conventions. Fitting of the 2D Gaussians will
be added later.

## Build

Set up the `imagej-dev` environment first, as described in the
[repository README](../README.md). Then build from this folder:

```bash
conda activate imagej-dev
mvn clean package        # compiles, runs the tests, writes target/astigsim-imagej-<version>.jar
```

The parent POM is `pom-scijava` 40.0.0. It pins the same library versions
as Fiji with ImageJ 2.16.0 and compiles to Java 8 bytecode, so the jar runs
in Fiji on Java 8 or Java 21.

## Install in Fiji

1. Quit Fiji.
2. Copy `target/astigsim-imagej-<version>.jar` into `Fiji.app/plugins/`.
   Remove any older copy first.
3. Start Fiji and run **Plugins › Astigmatic Beads › Simulate Bead Z-Stack...**

The jar needs nothing besides what Fiji already ships, including commons-math3.

For development you can also run `SimulateBeadStack.main()` from an IDE.
It launches ImageJ and opens the dialog.

## Outputs

- **Bead Z-stack:** a 16-bit image. Its axes are X, Y, Z, or X, Y, Time, Z
  when *Frames per step* > 1. X and Y are calibrated in µm, and Z is
  calibrated to the focus position (µm).
- **Ground truth:** a table with one row per bead per frame. The columns
  match the Python truth CSV (`x_px`, `y_px`, `z_focus_nm`, `z_rel_nm`,
  `sigma_x_nm`, `sigma_y_nm`, `photons`, ...).

Save the stack with *File › Save As › OME-TIFF...* (Bio-Formats) if needed.

## Model

- **PSF:** a pixel-integrated elliptical Gaussian.
  σ(z) = σ0·sqrt(1 + u² + A·u³ + B·u⁴), with u = (z_rel − c)/d, for x and y separately.
- **z_rel:** `z_rel = z_bead − z_focus`. With the defaults, x is narrowest at
  +250 nm and y at −250 nm. Pixel centres are at integer coordinates, and x is
  the column.
- **Beads:** placed at random with a minimum separation. Brightness is
  log-normal per bead, on a uniform background. Bleaching is exponential in
  acquisition order: z-major, with repeats inner.
- **Camera (sCMOS):** `ADU = (Poisson(QE·photons) + N(0, read noise)) / gain + offset`,
  rounded and clipped to the bit depth.

Random numbers come from commons-math3. For the same seed, the Java and
Python versions do **not** produce identical pixels. They agree statistically.

## Layout

| Class | Role |
|---|---|
| `SimulationParameters` | All parameters and defaults |
| `PsfModel`, `SpotRenderer`, `ScmosCamera`, `Beads` | Model pieces (no ImageJ dependency) |
| `BeadStackSimulator` | Runs a simulation and returns pixels and ground truth |
| `SimulateBeadStack` | The ImageJ2 `Command`: dialog, calibrated `Dataset` and table outputs |
