[Docs](README.md) › Concepts

# Concepts

The ideas every command relies on: the three parts of cdb, how it finds apps, how it picks elements and windows, and what its output and exit codes promise.

## Agent, CLI and MCP server

```
 your terminal / script / AI agent
        │
        ▼
   cdb (CLI) ──── cdb mcp (MCP server over stdio)
        │
        │  newline-delimited JSON over 127.0.0.1, with a token
        ▼
 ┌──────────── your app's JVM ────────────┐
 │  cdb agent ──► accessibility tree       │
 │            ──► AWT events (mouse, keys) │
 └─────────────────────────────────────────┘
```

- **The agent** is a Java agent inside your app's process. It reads the windows' accessibility trees, which Compose fills from its semantics, and posts mouse and key events into the windows. Your real mouse and keyboard focus are never touched.
- **The CLI** is the `cdb` command. It finds apps, sends each command to the agent, and prints the answer as text or JSON.
- **The MCP server**, `cdb mcp`, is part of the CLI. It offers the same commands as tools to AI agents. See [MCP server](mcp.md).

The agent does nothing until asked. Loading it opens one socket and writes one file. It touches no AWT class until your app has started its own UI, so `cdb devices` and the other commands are safe against an app that is still starting: they answer as if it had no window yet.

## How cdb finds apps

### The cdb home

cdb keeps its files in one folder, the cdb home:

| | Default | Override |
| --- | --- | --- |
| For the CLI | `~/.cdb` | The environment variable `CDB_HOME` |
| For the agent | `~/.cdb` | The system property `cdb.home` |

`cdb launch`, `cdb attach` and the Gradle plugin pass the CLI's cdb home to the agent for you. Only when you add `-javaagent` by hand and also set `CDB_HOME` do you need `-Dcdb.home` yourself.

```
~/.cdb/
├── apps/<pid>.json          # one port file per running app with the agent
├── logs/<launch id>.log     # the output of each app started by cdb launch
└── launches/<launch id>.json  # how cdb launch started each app, for cdb restart
```

All three kinds of file are created readable and writable by you only.

### Port files

When the agent starts, it opens a socket on `127.0.0.1` with a random port, makes a random token, and writes both to `apps/<pid>.json`:

```json
{"pid":59267,"port":54735,"token":"bdc641d0…","name":"SampleAppKt","agentVersion":"0.1.0-SNAPSHOT","protocolVersion":1,"startedAt":"2026-12-01T12:10:24.630602Z","launchId":"f4cd9472-3f91-4fea-9986-219fd92a3035"}
```

| Field | Meaning |
| --- | --- |
| `pid` | The app's process id |
| `port`, `token` | Where the agent listens, and the secret every request must carry |
| `name` | The app's name: `cdb.name` if set, else the jar's name without `.jar`, else the main class's simple name |
| `agentVersion`, `protocolVersion` | Which agent wrote the file, and which protocol it speaks |
| `startedAt` | When the agent started |
| `launchId` | Present when `cdb launch` started the app |
| `attached` | `true` when `cdb attach` loaded the agent; absent otherwise |

The agent deletes its port file when the app exits. A file can still be left behind if the app is killed hard. The CLI handles that for you:

- A port file whose process no longer exists is ignored and deleted.
- `cdb devices` also deletes one whose port refuses connections.
- A file the CLI cannot read (for example, one written by a newer agent) is skipped with a warning on stderr, and never deleted.

### Choosing an app

Every command that acts on an app takes `-a <name or pid>`. When exactly one app is running, `-a` can be left out. Otherwise the command exits 3 and lists what is running:

```
Several apps are running: SampleAppKt (pid 59267), MyApp (pid 60291). Pick one with -a <name or pid>.
```

`-a` and `--json` can go before or after the command name: `cdb --json devices` and `cdb devices --json` are the same.

### Security

The agent listens on `127.0.0.1` only, so nothing on the network can reach it. A request without the app's token is refused and the connection closed. The token lives only in the port file, which only you can read.

## Elements and the tree

`cdb dump` prints each window's accessibility tree. One line per element:

```
<role> "<name>" desc="<description>" value="<value>" [tag=<test tag>] [<kind> layer <n>] <x>,<y> <width>x<height> <states>
```

- **role:** the accessibility role, such as `push button`, `label`, `text`, `check box`, `scroll pane`, or `unknown` for an element without one.
- **name:** what Compose exposes as the element's label. A button's text, a `TextField`'s label, or an icon's `contentDescription`. cdb builds names with the rule Compose itself uses from 1.11 (content descriptions first, then texts, joined with `, `), so names are the same on every supported Compose version.
- **desc:** shown only when the description differs from the name.
- **value:** a field's text, a check box's state, a slider's value. The value of a password field is always `***`.
- **tag:** the element's `Modifier.testTag`.
- **layer:** shown only for an element inside a popup or a dialog, such as `[popup layer 1]` (see [Layers](#layers)).
- **bounds:** in logical points, relative to the window's top-left corner (on macOS that includes the title bar). `tap --at` takes the same coordinates, so numbers copied from `dump` work as they are. The accessibility API gives whole logical points, so at a display scale of 2 or 3 an element placed at a fraction of a point, such as 96.5, reads as 96 or 97: marks and inspector outlines can sit one physical pixel off the element.
- **states:** any of `enabled`, `focused`, `selected`, `checked`, `unchecked`, `mixed`, `showing`, `scrolled_out`. A Compose check box, switch, tri-state box and radio button shows exactly one of `checked`, `unchecked` and `mixed`. Compose nodes that accessibility leaves unknown take Compose's role: `check box`, `switch`, `radio button`, `page tab`, `push button` or `combo box`.

**Commands see only what shows.** An element that is not showing stays in the tree without `showing`. That includes an element inside a scroll pane that the pane does not show at all, such as a row scrolled out of a list; it is marked `scrolled_out` instead. Every command that looks for an element skips it: input commands, `find`, `assert`, `wait` (so `--gone` passes once a row is scrolled out), `scroll --until` and numbered screenshots. Input commands that name an element [scroll it into view first](commands/input.md#scrolling-the-target-into-view); `scroll --until` brings in rows that are not in the tree at all. Only [`cdb accessibility`](commands/inspecting.md#cdb-accessibility) still checks elements scrolled out of view.

### Layers

Compose draws a popup (a dropdown menu, a context menu, a tooltip, any `Popup`) and an in-window dialog (`Dialog`, `AlertDialog`) on top of the window's content. cdb calls each one a layer:

- **Kinds:** `popup` or `dialog`, as Compose marks it. A kind a newer agent sends that this CLI does not know is shown as `[layer <n>]`.
- **Numbers:** counted per window from 1, in the order Compose draws them, so the highest number is on top. The window's content has no layer.
- **Every element inside a layer carries it,** not only the layer's root, so `find`, the mark list and the ambiguous refusal say where an element is. In `--json` it is the field `"layer":{"index":1,"kind":"popup"}`, left out outside any layer.
- **What changes when a layer is open:** popups and in-window dialogs are in the tree and in the picture. `find --at`, the inspector's click and numbered screenshots put the topmost layer first, and numbered screenshots leave out elements a layer covers wholly or at their centre ([Numbered screenshots](commands/reading.md#numbered-screenshots)).
- **`compose.layers.type=WINDOW`:** an app started with this Compose property shows each popup in a window of its own. Such a popup is listed by `cdb windows` as a window with an owner; read and act on it with `-w <index>`. Its elements carry popup layer 1 of that window.

## Selectors

Every command that acts on an element finds it with the same selector:

| You give | It matches | Example |
| --- | --- | --- |
| A text | Elements whose name is exactly that text. When none is, the one element whose name starts with that text and `, ` (a merged row such as `From a link, GitHub, …`); the CLI then says `Matched "From a link" to "…"` on stderr | `cdb tap "Settings"` |
| A text and `--contains` | Names that contain the text (case-sensitive) | `cdb tap "Sett" --contains` |
| A text and `--regex` | Names in which the pattern occurs anywhere | `cdb tap "^Save" --regex` |
| `--tag <tag>` | Elements with that test tag | `cdb tap --tag increment` |
| `--role <role>` | Alone: elements with that role. With a text or tag: narrows that match | `cdb find --role "check box"` |
| `--at x,y` | A point in window coordinates (pointer commands, and `find`, which lists every showing element under the point, topmost first) | `cdb tap --at 50,20`, `cdb find --at 56,24` |
| `--index n` | The n-th match when several match, counting from 0 | `cdb tap "Row" --contains --index 2` |
| `--mark n` | The element numbered n in the last numbered screenshot, while it is still there (input commands, `find`, `assert`, `wait` and an element `screenshot`; see [the validity rule](commands/reading.md#numbered-screenshots)) | `cdb tap --mark 12` |

- A role is compared without regard to case with the role `dump` prints.
- A toggle without a name of its own is named after the label on its row. When a text matches both the toggle and that label, the toggle is the one chosen, so `cdb tap "Remember me"` toggles the check box. `cdb find` still lists both.
- A regular expression finds a match anywhere in the name, as `grep` does. Anchor it with `^` and `$` to match the whole name. A pattern is at most 1,000 characters, and one lookup may read at most 10,000,000 characters while matching; a pattern that needs more is refused as too expensive, so a bad pattern cannot freeze the app.
- Some commands have a second selector with its own flag names: `type --into`, `key --on`, `paste --into`, `scroll --in` and `--until`, and `drag --to`. They work the same way. The command pages list them. The mark flag of each is `--into-mark`, `--on-mark`, `--in-mark` and `--to-mark`.
- A mark replaces the whole selector: it does not go with a text, `--tag`, `--role`, `--at`, `--contains`, `--regex` or `--index`. Numbers count from 1, unlike `--index`.
- A number means the same everywhere, checks included: "this role, name and test tag, in this window, at this place". `assert --mark 3` fails, and `wait --mark 3` keeps waiting, once that element has moved or changed; neither ever looks at another element. See [Waiting and checking](commands/checking.md#a-number-in-a-check---mark).

### When nothing matches, or too much does

No match is an answer, not a crash. cdb exits 1 and names up to three closest matches, ranked by edit distance without regard to case:

```
No element "Incremnt" in SampleAppKt (pid 59267). Closest: "Increment", "Animate", "Line 1"
```

For `--tag`, the closest tags are listed instead. A command that needs one element and finds several exits 1 and lists them with their indexes:

```
10 elements match in SampleAppKt (pid 59267); use --index to pick one:
  0  label "Row 1" at 459.5,56.5
  1  label "Row 2" at 460.5,73.5
  …
```

## Windows

Commands look at all of the app's showing windows by default. `-w <title or index>` (`--window`) picks one. A number is read as an index; the indexes are the ones `dump` prints (`window 0 "cdb sample"`). `screenshot` captures the first showing window by default.

A window that does not exist is a miss like any other:

```
No window "Foo" in SampleAppKt (pid 59267). Closest: "cdb sample"
```

`cdb windows` lists the showing windows with their indexes, position, size, scale and state, and `cdb window` focuses, moves, resizes, minimises, restores or closes one ([Windows and environment](commands/windows-and-environment.md)). Indexes count showing windows only: a window the app hides drops out, and the windows after it move up. A window command without `-w` acts on the only showing window, and lists them (exit 1) when there are several.

## Durations

Flags that take a time accept `500ms`, `30s` or `2m`. A bare number means seconds. Decimals such as `1.5s` are refused: write `1500ms`.

## Output

- **stdout** carries only the result. Warnings, notes and progress go to **stderr**.
- **Text output** is for people: short lines, aligned columns.
- **`--json`** output is for scripts, and is a contract: fields may be added, but are never renamed or removed. Every command has it, except `mcp`, which speaks JSON-RPC anyway.

A few commands print text only in some modes and refuse `--json` there, for example `dump --compact` and `launch --attach`. Each says so when asked.

## Exit codes

The same five codes for every command:

| Code | Meaning |
| --- | --- |
| 0 | Done |
| 1 | The check failed: no match, several matches, a timeout, or an app hook that failed |
| 2 | Bad usage, or the app rejected the request |
| 3 | No app found, or the app could not be reached |
| 4 | The cdb agent in the app, or cdb inside `run` or `shell`, hit an internal error |

Inside [`cdb run` and `cdb shell`](commands/scripting.md), exit code 4 also covers cdb's own internal error: a step that crashes cdb is reported with its stack trace and exit 4, instead of ending the run or the shell without a word.

A usage error prints the command's usage line and the reason:

```
Usage: cdb tap [<options>] [<text>]

Error: Give exactly one of a text, --tag, --at or --mark.
```

## Older agents

An app keeps the agent it was started with. When a newer CLI asks an older agent for something it cannot do, the CLI refuses before sending and exits 3:

```
The agent in MyApp (pid 4812) is older and doesn't support logs; relaunch it with cdb launch
```

Next: [Command reference](commands/README.md) · [Troubleshooting](troubleshooting.md)
