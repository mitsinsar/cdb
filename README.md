# cdb

An adb-like tool for Compose Desktop apps. It lets you inspect and drive a running app from the command line, a script, or an AI agent.

cdb has three parts:

- **Agent:** a Java agent loaded into the app's process. It reads the windows' accessibility trees and posts input events into them, so your real mouse and keyboard focus are never touched.
- **CLI:** `cdb`, which talks to the agent over a localhost socket.
- **MCP server:** `cdb mcp`, which offers the same commands as tools for AI agents.

```bash
cdb launch --jar build/compose/jars/MyApp-1.0.jar
cdb dump --compact
cdb type "hello" --into "Search"
cdb key enter
cdb wait "Results"
cdb screenshot -o shot.png
```

## Status

cdb is early and unreleased. It is tested on macOS with Compose Desktop 1.5.12 and 1.12.2, on JDK 21. Linux and Windows aren't tested yet.

## Build

```bash
./gradlew :cli:installDist
```

This puts the CLI, with the agent bundled, in `cli/build/install/cdb/bin/cdb`. Add that folder to your `PATH`.

## Use

Start your app through cdb, which loads the agent. Your app's code doesn't change:

```bash
cdb launch --jar app.jar                         # or: --classpath "lib/*" --main com.example.MainKt
cdb launch -- ./build/install/MyApp/bin/MyApp    # any java command line or start script
```

Or load the agent into an app that is already running:

```bash
cdb attach MyApp                                 # by name or pid; `cdb attach` alone lists the JVMs it can reach
```

Or let Gradle do it. The plugin is built in this repo and not published yet, so include this repo's build in your app's `settings.gradle.kts`:

```kotlin
pluginManagement { includeBuild("/path/to/cdb") }
```

Then add the plugin to your app's build:

```kotlin
plugins { id("dev.cdb") }

cdb {
    enabled = false      // default true, or the Gradle property cdb.enabled
    appName = "MyApp"    // default: the app's main class
}
```

`enabled = false` as written needs Gradle 8.2 or newer; on older Gradle write `enabled.set(false)`. Then `./gradlew run` loads the agent. Only the task named `run` gets it: packaged and release tasks never do. `-Pcdb.enabled=false` turns it off for one run.

On JDK 21 and newer, an attached agent makes the app print a warning about a dynamically loaded agent. That is expected. Starting the app with `-XX:+EnableDynamicAgentLoading` hides it.

Then:

| Command | What it does |
| --- | --- |
| `cdb devices` | List running apps that have the agent |
| `cdb attach MyApp` | Load the agent into a running app, by name or pid |
| `cdb dump` | Print the UI tree. `--compact` and `--filter` shorten it |
| `cdb tap "Settings"` | Tap an element by text, `--tag`, or `--at x,y` |
| `cdb double-tap`, `right-click`, `long-press`, `hover` | The other pointer gestures, with the same selector |
| `cdb scroll down --in-tag results` | Scroll by wheel steps, or `--until "Item 80"` shows |
| `cdb drag "Card" --to "Done"` | Drag from one element or point to another |
| `cdb type "text" --into "Search"` | Type into the focused element, or into one you name |
| `cdb key cmd+a backspace` | Press keys and chords |
| `cdb wait "Saved"` | Wait for an element to appear, be `--gone` or `--changes`, or for the app to be `--idle` |
| `cdb screenshot -o shot.png` | Save the window as a PNG |
| `cdb logcat` | Print the app's output, logging records and uncaught exceptions. `--level`, `--grep`, `--uncaught`, `--tail` and `--follow` narrow and stream it |
| `cdb quit` | Close the app's windows as a user would, and wait for it to exit. Never forces it |
| `cdb restart` | Stop an app that `cdb launch` started and start it again the same way |
| `cdb kill` | Ask the app to quit, then force it after a timeout |

### Logs

`cdb logcat` reads from one of two places:

- An app started with `cdb launch` is read from its launch log, which holds everything it printed from the first byte and survives a crash. After the app has died, `cdb logcat -a MyApp` still shows its last launch, with a note that it is not running. Levels are read from the text (Logback, Log4j and slf4j-simple output get real levels); `stdout` lines are info and `stderr` lines are warnings. An app started with `cdb launch --attach` and no `--log` printed to its terminal, so it has no launch log: while it runs it is read from the agent, and after it has died there is nothing to read.
- Any other app (attached, or started by the Gradle plugin) is read from the agent, which records standard output, standard error, `java.util.logging` records and uncaught exceptions. The agent records nothing until the first `cdb logcat`, and says so: `Recording MyApp's output from now on: the agent keeps nothing from before the first logcat.` It keeps the last 2000 lines, and stops recording five minutes after the last `cdb logcat`.

Passwords are safe: the agent records only what the app itself writes, and cdb never logs the text it types.

### Quit, kill and restart

`cdb quit` is what the window's close button does: it asks every open window to close and waits for the app to exit, so the app's own close logic runs, including a "Save changes?" question. It never forces, so an app that hides on close, or has no window, is left running, and the message points at `cdb kill`. `cdb kill` stops the process: it asks politely, then forces it after a timeout.

`cdb restart` stops the app the way `kill` does and starts it again the way `cdb launch` did. `cdb launch` stores how it started each app, in `~/.cdb/launches/<launch id>.json`, readable only by you: the arguments as given and the working directory. Environment values given with `--env` are never stored: `cdb restart --env KEY=VALUE` asks for them again, and accepts only the variables the launch had. Apps that cdb did not launch, such as attached ones, cannot be restarted. An app that is not running is started again from its record.

Each command has:

- `--help`, with an example.
- `--json`, for scripts.
- `-a <name or pid>`, to pick an app when several are running.

Exit codes are 0 done, 1 check or wait failed, 2 bad usage, 3 no app found, and 4 agent error.

## For AI agents

```bash
claude mcp add cdb -- cdb mcp
```

Any MCP client can run `cdb mcp` over stdio. Its tools match the CLI commands, including `logs`, `quit` and `restart`. The `logs` tool never follows: it returns the last `limit` lines and a `lastSeq`, and a model polls by passing `after` set to the `lastSeq` it got.

## Safety

The agent runs as a guest inside your app:

- It listens only on `127.0.0.1` and refuses any request without the app's random token. It writes the port and token to `~/.cdb/apps/<pid>.json`.
- It does nothing until asked: no polling, and it never starts AWT on its own.
- It never blocks the UI thread.
- It has no runtime dependencies that could clash with the app's own.

## Development

```bash
./gradlew check
```

This runs ktlint, detekt, unit tests, and integration tests against real sample apps on both Compose versions. The modules are `agent`, `protocol`, `cli`, `mcp`, `gradle-plugin`, `integration-tests` and `sample-apps`.

## License

[MIT](LICENSE)
