<div align="center">

# cdb

**adb for Compose Desktop apps**<br/>
Drive any Compose Desktop app from your terminal, your tests, or an AI agent.

[![License: Apache 2.0](https://img.shields.io/badge/license-Apache%202.0-blue.svg)](LICENSE)
![JDK 17+ for the CLI](https://img.shields.io/badge/CLI-JDK%2017%2B-e76f00)
![Compose 1.5.12+](https://img.shields.io/badge/Compose-1.5.12%2B-4285f4)
![Platform: macOS; Linux and Windows experimental](https://img.shields.io/badge/platform-macOS%20%C2%B7%20Linux%2C%20Windows%20experimental-lightgrey)

<img src="docs/images/hero.gif" alt="A terminal runs cdb tap, type, key, wait and state while a small Tasks app ticks off a task and adds a new one" width="100%"/>

<sub><code>cdb tap "Water the plants"</code>, <code>cdb type "Buy oat milk" --into Task</code>, <code>cdb key enter</code>, <code>cdb wait "Buy oat milk"</code> and <code>cdb state</code>, against a small <a href="sample-apps/demo">demo app</a> made for these pictures.</sub>

</div>

---

cdb reads a running Compose Desktop app's UI tree and sends input into it: tap, type, scroll, wait for things, take screenshots and read its logs. It works from the command line, from a script in CI, from a Kotlin or Java test, and from an AI agent over MCP.

It has three parts: a **Java agent** loaded into your app's process, which reads the windows' accessibility trees and sends input into them, so your real mouse and keyboard are never touched; the **`cdb` CLI**, which talks to the agent over a localhost socket; and **`cdb mcp`**, which offers the same commands as tools to Claude Code and other AI agents.

> **macOS first.** cdb is tested on macOS. Linux and Windows are experimental: the test suite passes on both in CI, but cdb has not been tried by hand on a Linux or Windows desktop. Expect rough edges, and please open an issue with what you find. See [Status](#status).

## Why

Testing a desktop app by hand means clicking through the same screens after every change. cdb lets a script, a test or an agent do it, without changing your app's code:

1. **Launch.** `cdb launch --gradle` starts your app with the agent loaded.
2. **Drive.** `cdb tap`, `cdb type` and `cdb key` find elements by their text, the way a user does, and act on them inside the app.
3. **Check.** `cdb wait`, `cdb assert` and `cdb screenshot --compare` tell you whether the app did what it should, with an exit code for CI.

[Quick start](#quick-start) covers installing cdb and the first commands.

## See it work

<table>
<tr>
<td width="50%"><img src="docs/images/dump.png" alt="cdb dump --compact listing the Tasks window's elements"/><br/><sub><b>Read the screen</b>: <code>cdb dump --compact</code> lists every element with its role, text, place and state</sub></td>
<td width="50%"><img src="docs/images/run-report.png" alt="cdb run checkout.cdb reporting seven steps"/><br/><sub><b>Script it</b>: <code>cdb run</code> plays a file of cdb commands and stops at the first failure; <code>--json</code> gives a report for CI</sub></td>
</tr>
<tr>
<td width="50%"><img src="docs/images/inspector.png" alt="The cdb inspector in a browser: the window's picture beside its tree"/><br/><sub><b>Inspect it</b>: <code>cdb inspect</code> shows the window beside its tree in your browser</sub></td>
<td width="50%"><img src="docs/images/dark-mode.png" alt="The Tasks app in dark mode"/><br/><sub><b>Use the app like a user</b>: for this picture, cdb opened Settings and turned on Dark mode</sub></td>
</tr>
</table>

## For AI agents

<table>
<tr>
<td width="60%">

`cdb mcp` gives a model 34 tools matching cdb's commands. A numbered screenshot lets the model name what it sees instead of guessing a text or coordinates. For example:

```text
You:    Tick off "Water the plants".
Model:  screenshot {"marks": true}  ->  the picture beside this, 16 elements numbered
Model:  tap {"mark": 10}            ->  Tapped check box "Water the plants" at 240,372
```

Add it to Claude Code with one line:

```bash
claude mcp add cdb -- cdb mcp
```

See [MCP server](docs/mcp.md) for every tool, and [Usage tips for AI agents](docs/agents.md) for a block to paste into an agent's instructions.

</td>
<td width="40%"><img src="docs/images/marks.png" alt="The Tasks app with sixteen elements boxed and numbered"/></td>
</tr>
</table>

## Features

| Area | Commands |
| --- | --- |
| **Apps** | `devices`, `info` (memory, threads, CPU, Java, and a thread dump), `launch`, `attach`, `quit`, `kill`, `restart`; launch in another locale, time zone or scale |
| **Windows** | `windows`, `window focus`, `move`, `resize`, `minimise`, `restore`, `close`; `dialog choose` and `dialog cancel` answer a native file dialog |
| **Reading** | `dump` (full or compact tree, filtered), `find` (also what is under a point), `screenshot` (with numbered elements, of one element or of every window, or compared with a baseline for CI), `record` (GIF or PNG frames). Popups, menus, tooltips and in-window dialogs are included, each marked as its own layer |
| **Input** | `tap`, `double-tap`, `right-click`, `long-press`, `hover`, `scroll` (also until an element shows), `drag` (also along a path), `type` (also clearing a field), `key`, `menu` (list the menu bar or choose an item), `paste`, `clipboard` |
| **Checking** | `wait` (appears, gone, changes, a value or state, idle) and `assert` |
| **Logs** | `logcat`: output, `java.util.logging` and uncaught exceptions, filtered and followed; `--expect` and `--expect-none` check the log |
| **Scripting** | `run`: a file of cdb commands, checked up front, stopped at the first failure, with a JSON report and `${NAME}` variables from `--var` or the environment (`--secret` values are never printed); `shell`: a prompt against one app |
| **App state** | `state` reads, as JSON, the state an app registers with the small `cdb-hooks` library; `open` opens its registered pages and deep links |
| **Inspecting** | `inspect`: a live inspector in your browser, with picking, live refresh and an accessibility panel; `accessibility`: the controls a screen reader cannot name, with an exit code for CI |
| **Tests** | A Kotlin client library (`Cdb.connect("MyApp").tap(...)`), usable from Java, to drive an app from a test in another JVM |
| **AI agents** | `cdb mcp`: 34 tools matching the commands, including comparing a screenshot and recording; numbered screenshots let a model say "tap 12" |

Every command has `--help` with an example, `--json` for scripts, and the same [exit codes](docs/concepts.md#exit-codes). Elements are found by text, test tag, role or regex, or by their number in a numbered screenshot, and a miss names the closest matches.

The agent is a careful guest: it listens only on `127.0.0.1` with a per-app token, does nothing until asked, never blocks the UI thread, and brings no dependency that could clash with your app's.

## How it works

```
 your Compose app                                outside
┌──────────────────────────────┐
│  your UI                     │
│    ▲ reads tree  ▲ input     │
│  cdb agent (-javaagent)      │◄── localhost + token ── cdb CLI / cdb mcp
└──────────────────────────────┘
```

1. **The agent joins your app** as a `-javaagent`, added by the Gradle plugin or `cdb launch`. It opens a localhost socket and writes its port and token to `~/.cdb/apps/`, where the CLI finds it.
2. **It reads the screen** from the accessibility tree Compose builds for screen readers, with each node's text, test tag, role and state.
3. **It acts like a user** by posting real mouse and key events into the window. Your own mouse never moves, so it works in the background and on CI.
4. **It waits for the UI to settle** after each action, so scripts don't need `sleep`.

## Quick start

Install the CLI with Homebrew, from cdb's tap (Homebrew core's `cdb` is a different tool):

```bash
brew install mitsinsar/tap/cdb
```

Not on a Mac with Homebrew? Download `cdb-<version>.tar.gz` or `.zip` from the [latest release](https://github.com/mitsinsar/cdb/releases/latest), unpack it, and put its `bin` folder on your `PATH`. It needs JDK 17 or newer.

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

Other ways to load the agent: the Gradle plugin `com.mitsinsar.cdb` for `./gradlew run`, `cdb attach` for an app that is already running, or `-javaagent` by hand. See [Getting started](docs/getting-started.md).

## Status

cdb is early. Version 0.1.0 is out: the CLI installs with Homebrew or from the [GitHub release](https://github.com/mitsinsar/cdb/releases/latest). The libraries (`cdb-hooks`, `cdb-client`, `cdb-agent`, `cdb-protocol`) are on Maven Central as `0.1.0`. The Gradle plugin is waiting for the Gradle Plugin Portal's review; until it is approved, include this repository's build, as [Gradle plugin](docs/gradle-plugin.md) shows.

- Tested on **macOS**, with Compose Desktop **1.5.12 to 1.12.2**, on **JDK 21**.
- Linux is experimental: the full test suite passes on Ubuntu under Xvfb, without a desktop.
- Windows is experimental: the full test suite passes on Windows in CI, but cdb has not been tried by hand on a Windows desktop. Tests that open a popup in its own window are skipped there, because Compose's renderer crashes on the CI machine when one opens.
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

## Contributing

Issues and pull requests are welcome. [Contributing](docs/contributing.md) covers building, testing and the commit style; report a vulnerability as [SECURITY.md](SECURITY.md) describes, not in a public issue.

## License

[Apache License 2.0](LICENSE). See [NOTICE](NOTICE) for the copyright notice.
