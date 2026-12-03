# imagej-plugin-dev

A workspace for developing and building ImageJ2 / Fiji plugins. Each plugin
is a self-contained Maven project in its own folder.

| Plugin | Description |
|---|---|
| [astigsim-imagej](astigsim-imagej/) | Simulates astigmatic bead Z-stacks for 3D SMLM calibration |
| [gel-densitometry-imagej](gel-densitometry-imagej/) | Measures gel band intensities with same-lane background subtraction |

## Install a released plugin

For plugins that have been released, check the "releases" tab, pick the release you want, and download a corresponding .jar file. Put it into the "plugins" subdirectory of your local Fiji installation. Restart Fiji and the plugin should be ready to use.


## Set up the build environment (once)

[environment.yml](environment.yml) creates a conda environment with JDK 8 and Maven:

```bash
conda env create -f environment.yml
conda activate imagej-dev
```

JDK 8 matches the Java that the target Fiji runs on. Maven downloads the
ImageJ libraries into `~/.m2` on the first build.

## Build

```bash
mvn clean package                      # all plugins, from the repository root
mvn clean package -pl astigsim-imagej  # one plugin, from the root
cd astigsim-imagej && mvn clean package   # or from inside the plugin's folder
```

Each plugin's jar is written to `<plugin>/target/`. To install one, quit Fiji,
copy the jar into `Fiji.app/plugins/`, and restart Fiji.

## Add a new plugin

1. Copy an existing plugin folder, or start from the official
   [example-imagej2-command](https://github.com/imagej/example-imagej2-command)
   template.
2. In its `pom.xml`, set a new `artifactId`, `name`, `description`,
   `package-name` and `main-class`. Keep `pom-scijava` as the parent, and pick
   the version that matches your Fiji (40.0.0 matches ImageJ 2.16.0).
3. Rename the Java package and the classes.
4. Add the folder to `<modules>` in the root [pom.xml](pom.xml), and add a
   row to the table above.

The root `pom.xml` only builds the plugins together; it is not their parent.
Plugins can therefore target different `pom-scijava` and Fiji versions
independently.
