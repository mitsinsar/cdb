# cdb

An adb-like tool for Compose Desktop apps. Inspect and drive any running Compose Desktop app from the command line, a script, or an AI agent: read its UI tree, tap, type, scroll, wait for things, take screenshots and read its logs.

cdb has three parts:

- **Agent:** a Java agent loaded into your app's process. It reads the windows' accessibility trees and sends input into them, so your real mouse and keyboard are never touched.
- **CLI:** the `cdb` command, which talks to the agent over a localhost socket.
- **MCP server:** `cdb mcp`, which offers the same commands as tools to Claude Code and other AI agents.

> **macOS first.** cdb is tested on macOS. Linux and Windows are experimental: the test suite passes on Linux without a desktop, but cdb has not been tried on a Linux desktop, and Windows is untested. Expect rough edges, and please open an issue with what you find. See [Status](#status).

## Quick start

cdb is not released yet. Once it is, install the CLI with Homebrew from its tap (Homebrew core's `cdb` is a different tool):

```bash
brew install mitsinsar/tap/cdb
```

Until then, build the CLI (needs JDK 21) and put it on your `PATH`:

```bash
./gradlew :cli:installDist
export PATH="$PWD/cli/build/install/cdb/bin:$PATH"
```

Start your app through cdb, which loads the agent. Your app's code doesn't change:

```bash
cdb launch --gradle                                  # your project's run task, through its gradlew
cdb launch --jar build/compose/jars/MyApp-1.0.jar    # or a jar
```

Then drive it:

```bash
cdb dump --compact                    # what is on screen
cdb tap "Settings"                    # click by text
cdb type "hello" --into "Search"      # type into a field
cdb key enter
cdb wait "Results"                    # wait for the app to react
cdb screenshot -o shot.png
cdb logcat --tail 20
```

Or hand it to an AI agent:

```bash
claude mcp add cdb -- cdb mcp
```

Other ways to load the agent: the Gradle plugin `com.mitsinsar.cdb` for `./gradlew run`, `cdb attach` for an app that is already running, or `-javaagent` by hand. See [Getting started](docs/getting-started.md).

## What it can do

| Area | Commands |
| --- | --- |
| Apps | `devices`, `info` (memory, threads, CPU, Java, and a thread dump), `launch`, `attach`, `quit`, `kill`, `restart`; launch in another locale, time zone or scale |
| Windows | `windows`, `window focus`, `move`, `resize`, `minimise`, `restore`, `close`, `dialog choose`, `dialog cancel` (answer a native file dialog) |
| Reading | `dump` (full or compact tree, filtered), `find` (also what is under a point), `screenshot` (also with numbered elements, of one element or of every window, or compared with a baseline for CI), `record` (GIF or PNG frames); popups, menus, tooltips and in-window dialogs included, each marked as its own layer |
| Input | `tap`, `double-tap`, `right-click`, `long-press`, `hover`, `scroll` (also until an element shows), `drag` (also along a path), `type` (also clearing a field), `key`, `menu` (list the menu bar or choose an item), `paste`, `clipboard` |
| Checking | `wait` (appears, gone, changes, a value or state, idle), `assert` |
| Logs | `logcat`: output, `java.util.logging` and uncaught exceptions, filtered and followed; `--expect` and `--expect-none` to check the log |
| Scripting | `run`: a file of cdb commands, checked up front and stopped at the first failure, with a JSON report for CI, and `${NAME}` variables from `--var` or the environment, with `--secret` values never printed; `shell`: a prompt against one app |
| App state | `state` reads the state an app registers with the small `cdb-hooks` library, as JSON; `open` opens its registered pages and deep links |
| Inspecting | `inspect`: a live inspector in your browser, the UI tree beside a picture of the window, with picking, live refresh and an accessibility panel; `accessibility`: the controls and elements a screen reader cannot name, with an exit code for CI |
| Tests | A Kotlin client library (`Cdb.connect("MyApp").tap(...)`), usable from Java, to drive an app from a test in another JVM |
| AI agents | `cdb mcp`: 34 tools matching the commands, including comparing a screenshot and recording; numbered screenshots let a model say "tap 12" |

Every command has `--help` with an example, `--json` for scripts, and the same [exit codes](docs/concepts.md#exit-codes). Elements are found by text, test tag, role or regex, or by their number in a numbered screenshot, and a miss names the closest matches.

The agent is a careful guest: it listens only on `127.0.0.1` with a per-app token, does nothing until asked, never blocks the UI thread, and brings no dependency that could clash with your app's.

## Status

cdb is early and unreleased: nothing is published yet, so build it from source.

- Tested on **macOS**, with Compose Desktop **1.5.12 to 1.12.2**, on **JDK 21**.
- Linux is experimental: the full test suite passes on Ubuntu under Xvfb, without a desktop.
- Windows is experimental and untested.
- The app needs a full JDK with `java.instrument`. Packaged apps usually ship without it, so `cdb launch MyApp.app` runs the app's own jars on your JDK.

## Documentation

| Page | What it covers |
| --- | --- |
| [Docs index](docs/README.md) | Everything, with one line per page |
| [Getting started](docs/getting-started.md) | Build, load the agent, first commands |
| [Concepts](docs/concepts.md) | How apps are found, selectors, windows, output, exit codes |
| [Command reference](docs/commands/README.md) | Every command, its flags, output and errors |
| [Scripting](docs/commands/scripting.md) | `cdb run` scripts and `cdb shell` |
| [Inspecting](docs/commands/inspecting.md) | `cdb inspect` in the browser and the `cdb accessibility` report |
| [State and routes](docs/commands/state-and-routes.md) | `cdb state` and `cdb open` |
| [App hooks](docs/hooks.md) | Expose state, routes and deep links with `cdb-hooks` |
| [Client library](docs/client-library.md) | Drive an app from a Kotlin or Java test |
| [MCP server](docs/mcp.md) | Set up `cdb mcp` and every tool |
| [Usage tips for AI agents](docs/agents.md) | A block to paste into an agent's instructions |
| [Gradle plugin](docs/gradle-plugin.md) | Apply `com.mitsinsar.cdb` and configure it |
| [Troubleshooting](docs/troubleshooting.md) | Common failures and what to do |
| [Architecture](docs/architecture.md) | Modules, protocol, safety, history |
| [Contributing](docs/contributing.md) | Build, test, commit |
| [Releasing](docs/releasing.md) | The owner's release steps |
| [Security](SECURITY.md) | How to report a vulnerability, and what cdb promises |

## License

[Apache License 2.0](LICENSE). See [NOTICE](NOTICE) for the copyright notice.
