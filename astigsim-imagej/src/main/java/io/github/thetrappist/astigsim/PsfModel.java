package io.github.thetrappist.astigsim;

/**
 * Astigmatic elliptical-Gaussian PSF widths (Huang et al., Science 2008).
 * {@code z} is the bead position relative to the focal plane:
 * {@code zRel = zBead - zFocus}.
 */
public final class PsfModel {

	private PsfModel() {}

	static double width(final double z, final double sigma0, final double c,
		final double d, final double a, final double b)
	{
		final double u = (z - c) / d;
		final double arg = 1 + u * u + a * u * u * u + b * u * u * u * u;
		if (arg <= 0) {
			throw new IllegalArgumentException(
				"Defocus polynomial is non-positive at z = " + z +
					" nm; check the A/B coefficients.");
		}
		return sigma0 * Math.sqrt(arg);
	}

	/** sigma_x in nm at axial position zRel (nm). */
	public static double sigmaX(final double zRel, final SimulationParameters p) {
		return width(zRel, p.sigma0X, p.cX, p.d, p.aX, p.bX);
	}

	/** sigma_y in nm at axial position zRel (nm). */
	public static double sigmaY(final double zRel, final SimulationParameters p) {
		return width(zRel, p.sigma0Y, p.cY, p.d, p.aY, p.bY);
	}
}
