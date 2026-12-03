# imagej-plugin-dev: project notes for Claude

Workspace for ImageJ2/Fiji plugins. Each plugin is a self-contained Maven project in its
own folder, listed in the root `pom.xml` `<modules>` (an aggregator, NOT the plugins'
parent: each plugin keeps `pom-scijava` as its parent). See README.md.

## Plugins
- `astigsim-imagej/`: simulates astigmatic bead Z-stacks.
- `gel-densitometry-imagej/`: interactive gel band densitometry. The interactive steps use
  the ImageJ 1.x API (`ij`); measuring, geometry and CSV code is plain Java with unit
  tests. Sample gels live in `test_data/` (gitignored; tests skip if it's missing).
  Released as 0.1.1. Before changing it, bump the version to `0.2.0-SNAPSHOT` (pom.xml
  and the jar name in its README).

## Build
- Conda env `imagej-dev` (JDK 8 + Maven, from environment.yml).
  All plugins: `conda run -n imagej-dev mvn -B -ntp clean package` from the repo root;
  one plugin: add `-pl <folder>`.
- Target Java 8 bytecode (pom-scijava 40.0.0, matching the user's Fiji with Java 8).
- When adding a plugin, add it to the root `<modules>` and the README table.
- Don't install or modify the local Fiji.
- If accessing a local Fiji installation is needed for testing, ask the user
explicitly for its location and for permission to use it.
- Tests must not use CommandService with process=true (that saves parameter values to
  the user's preferences); inject commands directly instead.

## Git
- Only commit when the user explicitly asks for a commit in the current request. Never
  commit automatically, e.g. after finishing a task or when tests pass. Permission to
  commit applies to that request only, not to later work.
- When asked to commit, run the tests first and report the result; don't commit failing
  code without the user's confirmation.
- Work on a feature branch, never commit directly to `main` (the very first commit of
  this new repository excepted, if the user asks for it).
- Never push, open PRs, create remote repositories, or rewrite history unless explicitly asked.
- The user is the author and committer of every commit (git's own user config; don't
  override it with `--author` or `GIT_AUTHOR_*`). End every commit message Claude writes
  with the trailer `Assisted-by: Claude <noreply@anthropic.com>`, instead of a
  `Co-Authored-By` line.
