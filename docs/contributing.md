[Docs](README.md) › Contributing

# Contributing

How to build cdb, run its checks, and write changes that fit the codebase.

## Build

You need JDK 21. The build uses a Java 21 toolchain and does not download one. Gradle comes with the wrapper (9.9.3).

```bash
./gradlew :cli:installDist        # the CLI, with the agent bundled, in cli/build/install/cdb
./gradlew :agent:shadowJar        # the shaded agent jar alone
./gradlew :gradle-plugin:jar      # the Gradle plugin
./gradlew :hooks:jar              # cdb-hooks, in hooks/build/libs/cdb-hooks.jar
./gradlew stageRelease            # the release dry run, into build/release (see Releasing)
```

Run one Gradle build at a time. Integration tests start real sample apps, and two runs at once fight over them.

## Check

```bash
./gradlew check
```

This runs ktlint, detekt, the unit tests of every module, the `build-logic` checks, and the integration tests, including `PublishedArtifactsTest`, which stages every artifact into `build/release/maven` and checks the POMs and jars. The integration tests build the CLI and both sample apps first (Compose 1.5.12 and 1.12.2, each a separate Gradle build under `sample-apps/`), then run every test against both. The integration tests and the agent's `realAwtTest`, both part of `check` and `:agent:check`, need a display: they do not run on a headless machine.

CI (`.github/workflows/ci.yml`) runs `./gradlew check`, the release dry run and the consumer build tests on macOS for every push to `main` and every pull request. It also runs `check` on Linux (under Xvfb) and Windows, but only for a release tag (`v*`) or when started by hand from the Actions tab; those two jobs are experimental and never fail the run.

The modules are `protocol`, `agent`, `client`, `inspector`, `cli`, `mcp`, `hooks`, `gradle-plugin` and `integration-tests`, and the included build `build-logic` (see [Architecture](architecture.md#modules)); `protocol` and `client` are the two shared ones. While working on one, run only its checks, and the full `./gradlew check` before you finish:

```bash
./gradlew :client:test :client:ktlintCheck :client:detekt
./gradlew :inspector:test :inspector:ktlintCheck :inspector:detekt
./gradlew :cli:test :cli:ktlintCheck :cli:detekt
./gradlew :integration-tests:test --tests 'com.mitsinsar.cdb.integration.CliRunTest'   # one integration test class
./gradlew -p build-logic check                                               # the publishing plugins
```

The consumer builds compile a Kotlin 1.9 and a Kotlin 2.1 project against the staged `cdb-client`, a Java app against `cdb-hooks`, and run an app through the staged Gradle plugin. Each starts a Gradle build of its own, offline, with your Gradle dependency cache offered read-only (`GRADLE_RO_DEP_CACHE`), so they run only when asked, before a release. Before they start, the build compiles a small project with each of those Kotlin versions, online, to put their plugin and compiler in that cache:

```bash
./gradlew :integration-tests:test -PconsumerTests --tests '*ConsumerBuildTest*'
```

A change to `client`, `inspector` or `protocol` touches every module that uses them, so run those modules' checks too.

The inspector's page has no JavaScript test runner. Its files are checked as text by `PageFilesTest` (every id the script looks up exists, no markup is written from app text, nothing is loaded from another host, colours only through tokens), and `PageBehaviourTest` pins the source lines of behaviour a text check can see (the token reload, the window fallback, live announcements); how it behaves in a browser is checked by hand. No test opens a browser: tests of `cdb inspect` pass `--no-open` or a fake opener.

To fix formatting, run `./gradlew ktlintFormat`. The Gradle plugin, `hooks` and `build-logic` are Java, which ktlint and detekt do not check; they compile with `-Xlint:all -Werror`.

## Linux

Gradle needs JDK 21 and does not download a toolchain. On distributions whose package repositories ship a newer JDK (such as Fedora 45 with JDK 25), install a separate JDK 21 (for example Eclipse Temurin 21) and point `JAVA_HOME` at it.

Run local checks under Xvfb so desktop environments such as KWin on Wayland do not pull the off-screen test windows (`-20000,-20000`) back onto the visible display:

```bash
xvfb-run --auto-servernum ./gradlew check
```

## Tests stay invisible

Test runs must not get in the way of the person running them:

- **Hidden sample apps.** Integration tests start the samples with `-Dapple.awt.UIElement=true` (no Dock icon, no focus) and `-Dcdb.sample.offscreen=true` (an undecorated window placed off screen, out of Mission Control). Use the shared `hiddenSampleJvmArguments` in `integration-tests` for any new test that starts a sample.
- **Headless unit tests.** Unit-test JVMs run with `java.awt.headless=true`. Only `integration-tests` and the agent's `realAwtTest` task (tests tagged `real-awt`, which create AWT windows without showing them) get a real AWT, with `-Dapple.awt.UIElement=true`.
- **No real clipboard by default.** Tests that touch the system clipboard are marked `@TouchesClipboard` and run only when asked, because they overwrite your clipboard:

  ```bash
  ./gradlew :integration-tests:test -PclipboardTests
  ```

  Run them once, in the foreground, and never at the same time as another run.
- **No window state changes by default.** Tests that minimise, restore or focus a window are marked `@ChangesWindowState` and run only when asked, because macOS can show a minimised window in the Dock and focusing takes keyboard focus from your own apps:

  ```bash
  ./gradlew :integration-tests:test -PwindowStateTests --tests '*CliWindowStateTest*'
  ```

  Run them when you can leave the machine alone for a minute. Window positions in tests stay off screen (`-19000,-19500`).
- **No native file dialogs by default.** Tests that open a native file dialog are marked `@ShowsNativePanel` and run only when asked, because the dialog cannot be placed off screen and the macOS panel stays on screen until the sample quits:

  ```bash
  ./gradlew :integration-tests:test -PnativePanelTests --tests '*FileDialogTest*'
  ```

  The default run covers a Swing `JFileChooser` instead, which stays off screen.
- **Seeing the windows.** To watch the sample windows while debugging a test, keep them on screen:

  ```bash
  ./gradlew :integration-tests:test -PshowSampleWindows
  ```

Other test rules: no fixed ports (use a free-port helper), no fixed sleeps (wait on a condition with a deadline), no reliance on real time, network or test order. Test names state the behaviour, as `` `reports closest matches when no element has the text` ``.

The sample app reads a few system properties that tests use: `cdb.sample.uiDelayMs` (start the UI late), `cdb.sample.chatter` and `cdb.sample.chatterStartFile` (print and log on a timer), `cdb.sample.slowExitMs` (exit slowly), `cdb.sample.ignoreClose` (ignore a close request), `cdb.sample.keepRunningWithoutWindow` (on a close request, close the window and keep the app running with none), `cdb.sample.lateButtonMs` (show a `Late button` and a `Late field` that many milliseconds after start; tapping the button prints `cdb-sample: late button tapped`), `cdb.sample.printEnvironment` (print `cdb-sample: environment locale=<tag> zone=<id>` once), `cdb.sample.fileDialog` (`open`, `save` or `openMany`: open a native file dialog and print `cdb-sample: file dialog answered directory=<dir> file=<file> files=<path,path>`), `cdb.sample.fileChooser` (open a Swing `JFileChooser`, in the folder `cdb.sample.fileChooserFolder` when set, and print `cdb-sample: file chooser answered <path|cancelled>`), `cdb.sample.menuBar` (add a Compose menu bar: `View` with `Work` (meta+3, prints `cdb-sample: menu work`), `Dark mode` (a check item, prints `cdb-sample: dark mode <true|false>`) and a disabled `Export…`, and `Help` with `About sample` (prints `cdb-sample: menu about`)), `cdb.sample.toggles` (`true`: show Compose toggles at the left of the window: a `Stay signed in` check box, a `Wi-Fi` switch (on), a `Select all` tri-state box (mixed) and `Small` and `Large` radio buttons; each change prints `cdb-sample: toggle <label> <checked|unchecked|mixed>`). `cdb.sample.scrollPanel` (`true`: show two narrow Compose scroll panels at the left of the window: one with 40 rows and a `Deep button` at the bottom, which prints `cdb-sample: deep button tapped`, and a short one with a visible `Near button`). `cdb.sample.mergedRow` (`true`: show a clickable row at the left of the window whose merged name is `From a link, GitHub, GitLab or any git`; tapping it prints `cdb-sample: merged row tapped`).

## Run a sample app by hand

The integration tests build both samples into `sample-apps/<sample>/build/install/sample-app`. To build one yourself, first build the hooks jar the samples use, `./gradlew :hooks:jar`, then run `./gradlew -p sample-apps/newest installDist` (or `floor`). Start it with the installed jar or the start script, and keep it hidden:

```bash
cdb launch --jar sample-apps/newest/build/install/sample-app/lib/sample-app-newest.jar \
  --jvm-arg -Dapple.awt.UIElement=true --jvm-arg -Dcdb.sample.offscreen=true --until window
cdb launch --jvm-arg -Dapple.awt.UIElement=true --jvm-arg -Dcdb.sample.offscreen=true --until window \
  -- sample-apps/newest/build/install/sample-app/bin/sample-app
cdb windows    # the window sits at -20000,-20000
cdb kill
```

The jar in `build/libs` does not run alone: its manifest names the Compose jars by file name, and only the installed `lib` folder has them beside it. Leave out the two `--jvm-arg` flags only when you want to see the window.

## Coding rules, in short

The project follows a strict set of rules. The ones you will meet first:

- **Small functions.** One thing each, about 20 lines, at most three parameters, no boolean flags that switch behaviour, return early, nesting at most two deep.
- **Meaningful files.** One concept per file, named for what is inside, about 150 lines. No `Utils`, `Helpers` or `Common` files. Packages are named after concepts (`tree/`, `input/`), not file kinds.
- **Separation.** Pure logic (matching, formatting, choosing) takes data and returns data; code that touches windows, sockets, files or the clock is kept thin and apart. A command computes a result; a printer turns it into text or JSON.
- **Dependencies point one way.** `cli` and `mcp` depend on `protocol`, never on `agent`. Collaborators are passed in through constructors.
- **No duplication.** One home for each fact: constants, user-facing text and defaults live in one place.
- **Names.** Say what a thing is or does, with no abbreviations and no single-letter names, lambdas included.
- **Comments.** Only when the code cannot say why: a security constraint, a non-obvious ordering, a workaround for a Compose or JDK bug.
- **Outcomes are sealed types,** not nulls with meaning. No `!!`, no `@Suppress`.
- **Errors.** Validate input at the boundary, fail early and specifically, and say what to do. Never swallow an error. A missing element is a result, not an exception.
- **The agent is a guest.** See [Architecture: The agent is a guest](architecture.md#the-agent-is-a-guest). The agent adds no runtime dependency, ever.
- **Output.** Only the result on stdout; `--json` fields are added, never renamed; exit codes keep their meaning.
- **Tests come with the change.** A bug fix starts with a test that fails because of the bug.
- **No new dependency** without discussing it first.

## Commits

One change per commit, in the form `type(scope): description`:

```
feat(cli): add wait command
fix(agent): release the button when a drag is cancelled
docs: explain the launch log
```

- Types: `feat`, `fix`, `refactor`, `test`, `docs`, `chore`, `style`. Scopes: `agent`, `protocol`, `client`, `hooks`, `cli`, `mcp`, `gradle-plugin`, `inspector`, `integration`, `build`.
- The description is lower case, imperative, with no full stop. The body says why, when that is not obvious.
- Checks pass before every commit. Do not mix a refactor with a behaviour change.
- A refactor never renames anything stored or sent: protocol fields, `--json` fields, port-file fields, CLI flags, MCP tool names.

## Remaking the README pictures

`bash docs/images/make-images.sh`, run from the repository root, rebuilds the pictures in `docs/images/`. It works on macOS only and needs `ffmpeg`, `perl` and a JDK. It takes a few minutes and runs two Gradle builds. It opens the demo app's window on your screen while it drives it with cdb, and it overwrites the pictures in `docs/images/`. Without Google Chrome it skips `inspector.png`, and the script removes the old one first, so a skipped picture is missing, not stale.

## Where to start reading

- [Architecture](architecture.md) for the modules and the protocol.
- `agent/src/main/kotlin/com/mitsinsar/cdb/agent/CdbAgent.kt`, the agent's entry point, and `cli/src/main/kotlin/com/mitsinsar/cdb/cli/Main.kt`, the CLI's.

Next: [Docs index](README.md)
