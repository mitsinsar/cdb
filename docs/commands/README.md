[Docs](../README.md) › Commands

# Command reference

Every `cdb` command, grouped by what it is for. Each one has `--help` with an example, and `--json` for scripts.

```
cdb [-a <name or pid>] [--json] <command> [<args>]
```

`-a` picks the app when more than one is running, and `--json` switches to JSON output. Both can also go after the command name. The shared ideas (selectors, windows, durations, exit codes) are in [Concepts](../concepts.md).

## Apps and lifecycle

[apps-and-lifecycle.md](apps-and-lifecycle.md)

| Command | What it does |
| --- | --- |
| [`devices`](apps-and-lifecycle.md#cdb-devices) | List running apps that have the cdb agent |
| [`info`](apps-and-lifecycle.md#cdb-info) | Show the app's memory, threads, CPU, Java and uptime, and optionally every thread's stack |
| [`launch`](apps-and-lifecycle.md#cdb-launch) | Start an app with the agent loaded and wait until it is ready |
| [`attach`](apps-and-lifecycle.md#cdb-attach) | Load the agent into a running app, found by name or pid |
| [`quit`](apps-and-lifecycle.md#cdb-quit) | Close the app's windows as a user would, and wait for it to exit |
| [`kill`](apps-and-lifecycle.md#cdb-kill) | Stop the app: ask it to quit, then force it after a timeout |
| [`restart`](apps-and-lifecycle.md#cdb-restart) | Stop an app that `cdb launch` started and start it again the same way |

## Windows and environment

[windows-and-environment.md](windows-and-environment.md)

| Command | What it does |
| --- | --- |
| [`windows`](windows-and-environment.md#cdb-windows) | List the app's windows and dialogs, with their position, size, scale and state |
| [`window focus`, `move`, `resize`, `minimise`, `restore`, `close`](windows-and-environment.md#cdb-window) | Change one window |
| [`dialog choose`, `dialog cancel`](windows-and-environment.md#cdb-dialog) | Answer a native file dialog with paths, or cancel it |
| [`launch`/`restart` `--locale`, `--time-zone`, `--scale`](windows-and-environment.md#simulating-the-environment) | Start the app in another language, time zone or display scale |

## Reading the screen

[reading.md](reading.md)

| Command | What it does |
| --- | --- |
| [`dump`](reading.md#cdb-dump) | Print the UI tree of the app's windows |
| [`find`](reading.md#cdb-find) | List the elements that match a text, a test tag or a role, or that are under a point |
| [`screenshot`](reading.md#cdb-screenshot) | Save a window, one element or every window as a PNG, with numbered boxes around its elements, or compared with a baseline |
| [`record`](reading.md#cdb-record) | Record a window as an animated GIF or as PNG frames |

## Input

[input.md](input.md)

| Command | What it does |
| --- | --- |
| [`tap`](input.md#cdb-tap) | Tap an element by text, test tag or coordinates |
| [`double-tap`](input.md#cdb-double-tap-cdb-right-click-cdb-hover) | Double-tap an element |
| [`right-click`](input.md#cdb-double-tap-cdb-right-click-cdb-hover) | Right-click an element, for context menus |
| [`hover`](input.md#cdb-double-tap-cdb-right-click-cdb-hover) | Move the pointer over an element, for tooltips |
| [`long-press`](input.md#cdb-long-press) | Press and hold an element |
| [`scroll`](input.md#cdb-scroll) | Scroll by wheel steps, or until an element shows |
| [`drag`](input.md#cdb-drag) | Drag from one element or point to another, optionally along a path |
| [`type`](input.md#cdb-type) | Type text into the focused element, or into one you name |
| [`key`](input.md#cdb-key) | Press keys and shortcuts |
| [`menu`](input.md#cdb-menu) | List the app's menu bar, or choose an item by its menu path |
| [`paste`](input.md#cdb-paste) | Paste text through the clipboard, then put the clipboard back |
| [`clipboard get`, `clipboard set`](input.md#cdb-clipboard) | Read or write the clipboard |

## Waiting and checking

[checking.md](checking.md)

| Command | What it does |
| --- | --- |
| [`wait`](checking.md#cdb-wait) | Wait until an element appears, disappears, changes or has a value or state, or the app is idle |
| [`assert`](checking.md#cdb-assert) | Check once that an element exists, is gone, or has a value or state |

## Logs

[logs.md](logs.md)

| Command | What it does |
| --- | --- |
| [`logcat`](logs.md#cdb-logcat) | Print the app's output, logging records and uncaught exceptions |

## Scripting

[scripting.md](scripting.md)

| Command | What it does |
| --- | --- |
| [`run`](scripting.md#cdb-run) | Run a file of cdb commands, one per line, with variables, and stop at the first that fails |
| [`shell`](scripting.md#cdb-shell) | Type cdb commands at a prompt, run against one app |

## State and routes

[state-and-routes.md](state-and-routes.md)

| Command | What it does |
| --- | --- |
| [`state`](state-and-routes.md#cdb-state) | Read the state an app registers with cdb-hooks, as JSON |
| [`open`](state-and-routes.md#cdb-open) | Open a page or a deep link the app registers with cdb-hooks, or list them |

## Inspecting

[inspecting.md](inspecting.md)

| Command | What it does |
| --- | --- |
| [`inspect`](inspecting.md#cdb-inspect) | Open a live inspector in your browser: the UI tree beside a picture of the window |
| [`accessibility`](inspecting.md#cdb-accessibility) | List the controls and elements a screen reader cannot name |

## For AI agents

| Command | What it does |
| --- | --- |
| `mcp` | Serve the cdb tools to AI agents over MCP, on stdin and stdout. See [MCP server](../mcp.md) |

## Exit codes

| Code | Meaning |
| --- | --- |
| 0 | Done |
| 1 | The check failed: no match, several matches, a timeout, or an app hook that failed |
| 2 | Bad usage, or the app rejected the request |
| 3 | No app found, or the app could not be reached |
| 4 | The cdb agent in the app, or cdb inside `run` or `shell`, hit an internal error |

Next: [Apps and lifecycle](apps-and-lifecycle.md)
