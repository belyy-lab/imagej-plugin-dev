# imagej-plugin-dev: project notes for Claude

Workspace for ImageJ2/Fiji plugins. Each plugin is a self-contained Maven project in its
own folder, listed in the root `pom.xml` `<modules>` (an aggregator, NOT the plugins'
parent: each plugin keeps `pom-scijava` as its parent). See README.md.

## Plugins
- `astigsim-imagej/`: simulates astigmatic bead Z-stacks. Java port of the Python
  `astigsim` package in ../Claude-tests; keep the model, parameter names and conventions
  in sync. Keep its artifactId `astigsim-imagej` (the user has that jar installed in Fiji;
  a renamed jar would duplicate the classes).

## Build
- Conda env `imagej-dev` (JDK 8 + Maven, from environment.yml).
  All plugins: `conda run -n imagej-dev mvn -B -ntp clean package` from the repo root;
  one plugin: add `-pl <folder>`.
- Target Java 8 bytecode (pom-scijava 40.0.0, matching the user's Fiji with Java 8).
- When adding a plugin, add it to the root `<modules>` and the README table.
- Fiji is at `C:\Vlad-local\Software\Fiji.app`. Don't install into or modify it without
  asking; headless checks may read its jars.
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
- Commits are authored as "Claude <noreply@anthropic.com>" via `GIT_AUTHOR_*` in
  `.claude/settings.local.json`; the user remains the committer. Before committing,
  confirm `GIT_AUTHOR_NAME` is set; if not, pass `--author="Claude <noreply@anthropic.com>"`.
