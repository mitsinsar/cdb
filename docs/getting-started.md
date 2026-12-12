[Docs](README.md) › Getting started

# Getting started

This page takes you from a fresh clone to driving your own Compose Desktop app from the terminal.

## What you need

- **To build cdb:** JDK 21. The build uses a Java 21 toolchain and does not download one.
- **To run the CLI:** Java 17 or newer. `cdb attach` also needs a full JDK (one with the `jdk.attach` module), not a slimmed runtime.
- **Your app:** a Compose Desktop app, Compose 1.5.12 or newer, running on a full JDK 11 or newer. The JDK must include the `java.instrument` module, which the agent needs. A packaged app (`MyApp.app`, or the folder from `createDistributable`) usually ships a runtime without it, so `cdb launch MyApp.app` runs the app's own jars on your JDK instead; see [Launching a packaged app](commands/apps-and-lifecycle.md#launching-a-packaged-app).

cdb is tested on macOS with Compose 1.5.12 and 1.12.2 on JDK 21. Its full test suite also passes on Linux (Ubuntu under Xvfb, without a desktop), but it has not been tried on a Linux desktop yet. The suite passes on Windows in CI too, but cdb has not been tried by hand on a Windows desktop.

## Build and install the CLI

Install it with Homebrew from its tap; Homebrew core has an unrelated formula named `cdb`, so name the tap:

```bash
brew install mitsinsar/tap/cdb
```

Without Homebrew, download `cdb-<version>.tar.gz` or `.zip` from the [latest release](https://github.com/mitsinsar/cdb/releases/latest), unpack it, and add its `bin` folder to your `PATH`. The unpacked folder has the same layout as the build below.

To build it from source instead:

```bash
git clone <this repository> cdb
cd cdb
./gradlew :cli:installDist
```

This puts the CLI in `cli/build/install/cdb/`:

```
cli/build/install/cdb/
├── bin/cdb              # the command (cdb.bat on Windows)
├── lib/                 # the CLI's jars
└── agent/cdb-agent.jar  # the agent, bundled with the CLI
```

Add `cli/build/install/cdb/bin` to your `PATH`, then check it:

```bash
cdb --version
cdb --help
```

`cdb --version` prints `cdb` and its version, such as `cdb 0.1.0-SNAPSHOT`.

The CLI finds its bundled agent next to its own `lib` folder, so keep the folder together. Every command that loads the agent also takes `--agent <jar>` to use another one.

## Load the agent into your app

cdb can only see an app that has its agent loaded. There are four ways to load it. Pick the one that fits.

| Way | Best for | Changes to your app |
| --- | --- | --- |
| [`cdb launch --gradle`](#a-cdb-launch) | A Gradle project, scripts, CI, AI agents | None |
| [`cdb launch`](#a-cdb-launch) with a jar or command | Scripts, CI, AI agents | None |
| [The Gradle plugin](#b-the-gradle-plugin) | Daily `./gradlew run` | One line in the build |
| [`cdb attach`](#c-cdb-attach) | An app that is already running | None, no restart |
| [`-javaagent` by hand](#d--javaagent-by-hand) | Custom launchers, IDE run configurations | A JVM flag |

### A. `cdb launch`

cdb starts the app with the agent added and returns once a window is showing:

```bash
cdb launch --gradle                                   # the project's run task, through its gradlew
cdb launch --jar build/compose/jars/MyApp-1.0.jar
cdb launch --classpath "build/install/MyApp/lib/*" --main com.example.MainKt
cdb launch -- ./build/install/MyApp/bin/MyApp          # a start script, or any java command line
```

```
Launched MyApp (pid 4812). Log: /Users/me/.cdb/logs/f4cd9472-3f91-4fea-9986-219fd92a3035.log
```

The app runs detached: it keeps running when the terminal closes, and its output goes to the log file. `cdb launch` remembers how it started the app, so `cdb restart` can start it again the same way. `--gradle` runs your project's `run` task with its own `gradlew`, so the build does not change and needs no plugin line. Give `--task :desktopApp:run` for another task. See [`cdb launch`](commands/apps-and-lifecycle.md#cdb-launch) for every flag.

### B. The Gradle plugin

The plugin `com.mitsinsar.cdb` adds the agent to your app's `run` task. It is built in this repository and not published yet, so include this repository's build in your app's `settings.gradle.kts`:

```kotlin
pluginManagement {
    includeBuild("/path/to/cdb")
}
```

Then apply it in the app's `build.gradle.kts`:

```kotlin
plugins {
    id("com.mitsinsar.cdb")
}
```

Now `./gradlew run` starts the app with the agent. Release and packaging tasks never get it. See [Gradle plugin](gradle-plugin.md) for the `cdb { }` block and what the plugin touches.

### C. `cdb attach`

Load the agent into an app that is already running, by name or pid:

```bash
cdb attach              # lists the JVMs it can attach to
cdb attach MyAppKt      # by name, as cdb devices will show it
cdb attach 4812         # by pid
```

```
Attached to MyAppKt (pid 4812).
```

On JDK 21 and newer, the app prints a warning on its own stderr that an agent was loaded dynamically. That is expected. Starting the app with `-XX:+EnableDynamicAgentLoading` hides it. See [`cdb attach`](commands/apps-and-lifecycle.md#cdb-attach).

### D. `-javaagent` by hand

Add the bundled agent to the app's JVM arguments:

```bash
java -javaagent:/path/to/cdb/cli/build/install/cdb/agent/cdb-agent.jar -jar MyApp.jar
```

The agent reads these optional system properties:

| Property | Effect | Default |
| --- | --- | --- |
| `cdb.name` | The name the app shows in `cdb devices` | The jar's file name without `.jar`, or the main class's simple name |
| `cdb.home` | Where the agent writes its port file | `~/.cdb` |

If you set `CDB_HOME` for the CLI, pass the same folder to the app as `-Dcdb.home=…`: the CLI reads the environment variable, the agent reads the property.

## First commands

With the app running and the agent loaded:

```bash
cdb devices                              # which apps cdb can see
cdb dump --compact                       # the UI tree, short form
cdb tap "Increment"                      # click an element by its text
cdb type "hello" --into "Search"         # focus a field and type
cdb key enter                            # press a key
cdb wait "Searched: hello"               # wait for the result
cdb screenshot -o shot.png               # save the window as a PNG
cdb logcat --tail 20                     # the app's recent output
cdb quit                                 # close it as a user would
```

`cdb devices` prints one line per app:

```
SampleAppKt  pid 59267  1 window  v0.1.0-SNAPSHOT
```

`cdb dump --compact` prints the named elements of each window, with their role, name, test tag, position and size in window points, and their states:

```
window 0 "cdb sample"
  frame "cdb sample" 0,0 900x400 enabled showing
    groupbox 0,0 900x400 enabled showing
      push button "Increment" [tag=increment] 0,6 112x36 enabled showing
      label "Count: 0" 0,48 57x17 enabled showing
      text "Search" 0,65 280x56 enabled showing
      push button "Settings" 12,133 24x24 enabled showing
      password text "Password" value="***" 0,233 280x56 enabled showing
```

When several apps are running, pick one with `-a <name or pid>`. Every command also has `--json` for scripts and `--help` with an example.

## Make your app easy to drive

Nothing is required, but a few habits help:

- Give icon-only buttons a `contentDescription`, or a `Modifier.testTag("…")`, so they can be found by name or tag. Elements with neither show up in `cdb dump` as `unknown` with no name.
- A `TextField`'s `label` becomes its name, so `cdb type "x" --into "Search"` works.
- Test tags are read on every supported Compose version. Select by them with `--tag`.

## macOS permissions

None for reading the tree, tapping, typing or reading logs: everything happens inside your app's own process, and your real mouse and keyboard are never used.

Screenshots are rendered inside the app and need no permission. Only when that fails does cdb fall back to capturing the screen, which needs Screen Recording permission for the app and a visible, uncovered window. cdb warns on stderr when it used that fallback.

Next: [Concepts](concepts.md) · [Command reference](commands/README.md)
