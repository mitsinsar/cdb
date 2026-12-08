[Docs](README.md) › MCP server

# MCP server

`cdb mcp` offers cdb's commands as tools to AI agents over the [Model Context Protocol](https://modelcontextprotocol.io), so Claude Code or any other MCP client can see and drive a Compose Desktop app.

## Set it up

The `cdb` command must be on the `PATH` the client uses (see [Getting started](getting-started.md#build-and-install-the-cli)), or give its full path.

**Claude Code:**

```bash
claude mcp add cdb -- cdb mcp
```

**Any MCP client** with a JSON config:

```json
{
  "mcpServers": {
    "cdb": { "command": "cdb", "args": ["mcp"] }
  }
}
```

To use a cdb home other than `~/.cdb`, set `CDB_HOME` in the server's environment, as the client allows.

Then load the agent into your app (or let the model call `launch` or `attach`), and the model can call `devices`, `dump`, `tap` and the rest.

## How it behaves

- **Usage tips:** the `initialize` result carries `instructions`, a short list of habits for driving cdb. [Usage tips for AI agents](agents.md) has the same text to paste into other agents.
- **Transport:** stdio, one JSON-RPC 2.0 message per line, UTF-8. stdout carries only MCP messages; anything else goes to stderr. The server exits when stdin closes.
- **Protocol:** MCP `2025-06-18`. It handles `initialize`, `notifications/initialized`, `ping`, `tools/list` and `tools/call`. It offers tools only, no resources or prompts.
- **One call at a time.** Long calls such as `wait` and `launch` block until they finish. The one exception is `record`, which records in the background between its `start` and `stop` calls (see [Recording](#recording)).
- **Same behaviour as the CLI.** Each tool runs the same code as the CLI command of the same name, with the same defaults, limits and messages. Parameters are the CLI flags in camelCase. Durations are in milliseconds (`timeoutMs`).
- **Results.** A tool's text is what the CLI prints on stdout, plus any warning that matters to the caller (a partial tree, the screen-capture fallback). Most tools also return `structuredContent`, which is the CLI's `--json` output. `devices` wraps its list as `{"apps": [...]}` and `kill` as `{"results": [...]}`, since MCP needs an object.
- **Failures.** Anything the CLI would report with exit codes 1 to 4 comes back as a tool result with `isError: true` and the CLI's message, so the model can read it and act:

  ```json
  {"content":[{"type":"text","text":"No element \"Incremnt\" in SampleAppKt (pid 62039). Closest: \"Increment\", \"Animate\", \"Line 1\""}],"isError":true}
  ```

  Invalid arguments (a wrong type, two parameters that exclude each other, an unknown tool) are JSON-RPC errors, code `-32602`, naming the parameters:

  ```json
  {"jsonrpc":"2.0","id":7,"error":{"code":-32602,"message":"Give exactly one of \"text\", \"tag\", \"at\" or \"mark\"."}}
  ```

## Tools

34 tools. There is no tool for `cdb run`, `cdb shell` or `cdb inspect`. A model drives the app one tool call at a time; to replay a flow of steps, write them as a [`cdb run` script](commands/scripting.md).

Every tool that acts on an app takes an optional `app` (name or pid), like `-a`; it can be left out when one app is running. Tools that act on elements take an optional `window` (title as a string, or index as an integer).

### Shared element parameters

The tools marked *selector* below take these, as the CLI's selector does:

| Parameter | Type | Meaning |
| --- | --- | --- |
| `text` | string | Text of the element: an exact match on its name, unless `contains`. When no name matches exactly, the one element whose name starts with the text and `, ` matches |
| `contains` | boolean | Match the text anywhere in the name |
| `regex` | boolean | Read the text as a regular expression that may match anywhere in the name |
| `tag` | string | Test tag of the element |
| `role` | string | Role as `dump` prints it. With a text or tag it narrows that match |
| `index` | integer ≥ 0 | Which match when several match |
| `at` | `{x, y}` | Window coordinates (pointer tools, and `find`, which lists every showing element under the point, topmost first: an open popup's or dialog's elements before what is beneath) |
| `mark` | integer ≥ 1 | Number of the element in the last `screenshot` with `marks` (pointer tools, `find`, `assert`, `wait` and `screenshot`). Not with any other of these |

A selector matches only elements that are showing, so a row scrolled out of its list is not found by `find` or `assert` ([Concepts](concepts.md#elements-and-the-tree)). A `find` whose exact `text` matches only elements scrolled out of a scroll pane says how many and adds `bring one in with the scroll tool with "to" "Save"`. The tools that act on an element scroll it into view first, as the next section says.

### Scrolling the target into view

`tap`, `double-tap`, `right-click`, `hover`, `long-press`, `drag` (both ends), and `type`, `key` and `paste` with a target scroll a scrolled-out element's nearest scroll pane first, then act on it in the same call, as the CLI does ([Scrolling the target into view](commands/input.md#scrolling-the-target-into-view)). The text ends with `after scrolling 6 steps` and the JSON gains `scrolledSteps` (only when above 0). Pass `noScroll: true` to act where the element is, which for an element that is not showing is a miss. An element that stays scrolled out fails with `"Save" is scrolled out and 50 steps did not bring it into view`, and nothing is pressed. A numbered element (`mark`) is never scrolled for.

### Waiting for the element

The tools that act on an element (`tap`, `double-tap`, `right-click`, `hover`, `long-press`, `drag`, `scroll`, `type`, `key` and `paste`) take `waitMs`, an integer from 0 to 60000, like the CLI's `--wait`. When the element or the window is missing, the tool waits up to `waitMs` (default 2000) for it to show, then acts in the same call. `waitMs: 0` fails at once. A numbered element (`mark`) is not waited for. A call that still finds nothing says how long it waited, for example `after waiting 2s`.

`waitMs` above 0 needs an element to wait for: `type`, `key` and `paste` need `into`, `intoTag` or `intoMark` (`on`, `onTag` or `onMark` for `key`), and `scroll` needs `in`, `inTag`, `inMark`, `to`, `toTag` or `toMark`, and does not go with `until`, which has its own `timeoutMs`. Otherwise the call is invalid params. For `drag`, `waitMs` waits until both ends are there; a drag with a numbered (`mark` or `toMark`) end does not wait. `waitMs: 0` is always accepted. If the app's agent is too old to wait, the tool runs without waiting and the result ends with a note to update cdb in the app.

### Apps and lifecycle

| Tool | Parameters | Like |
| --- | --- | --- |
| `devices` | none | [`cdb devices`](commands/apps-and-lifecycle.md#cdb-devices) |
| `info` | `app`, `threads` | [`cdb info`](commands/apps-and-lifecycle.md#cdb-info) |
| `launch` | `jar`, or `classpath` and `main`, or `command` (array of words), or `bundle` (a packaged app), or `gradle` (boolean); `task`, `gradleArgs` (array), `args` (array), `jvmArgs` (array), `env` (object of strings), `cwd`, `name`, `dataDir`, `until` (`agent` or `window`), `timeoutMs`, `keepOnFailure`, `ownRuntime` and `copy` (booleans, with `bundle`), `locale`, `timeZone`, `scale` (number, or `"system"`) | [`cdb launch`](commands/apps-and-lifecycle.md#cdb-launch) |
| `attach` | `app` (required), `name`, `timeoutMs` | [`cdb attach`](commands/apps-and-lifecycle.md#cdb-attach) |
| `quit` | `app`, `timeoutMs`, `force` | [`cdb quit`](commands/apps-and-lifecycle.md#cdb-quit) |
| `kill` | `app`, `all`, `timeoutMs`, `force`, `noForce` | [`cdb kill`](commands/apps-and-lifecycle.md#cdb-kill) |
| `restart` | `app`, `env` (object of strings), `stopTimeoutMs`, `timeoutMs`, `locale`, `timeZone`, `scale` (number, or `"system"`) | [`cdb restart`](commands/apps-and-lifecycle.md#cdb-restart) |

`launch` always runs detached. With `gradle: true`, `launch` runs the project's Gradle task as [`cdb launch --gradle`](commands/apps-and-lifecycle.md#launching-through-gradle) does: `cwd` is the project folder (the app runs in the task's own working directory, and a relative `dataDir` is still read from the server's current one), `task` and `gradleArgs` are `--task` and `--gradle-arg`, and `timeoutMs` defaults to 5 minutes. `gradle` is refused together with `jar`, `classpath`, `main` or `command`, and `task` and `gradleArgs` need `gradle`. `restart` runs Gradle again, and its `timeoutMs` also defaults to 5 minutes for a Gradle launch.

With `bundle`, `launch` starts a packaged app as [`cdb launch MyApp.app`](commands/apps-and-lifecycle.md#launching-a-packaged-app) does: `ownRuntime` is `--own-runtime`, `copy` is `--copy`, and `args` go to the app. `bundle` is refused together with `command`, `jar`, `classpath`, `main` and `gradle`, and when it is not a packaged app. The JDK that runs the app comes from `JAVA_HOME` in the app's environment (the server's, or `env`), else `java` on the `PATH`; a JDK older than the app's runtime is refused with `Pass JAVA_HOME of a newer JDK in "env".` Refusals name the MCP parameters, such as `"copy" cannot be combined with "ownRuntime"`; a `command` naming a packaged app that does not exist is refused with `No app at <path>. …`. `restart` runs the bundle again from its current `.cfg`, and its refusals name the MCP parameters too.

Unlike the CLI, `attach` without an `app` does not list the JVMs on the machine; it is an invalid-arguments error.

`locale`, `timeZone` and `scale` follow the rules of the [CLI flags](commands/windows-and-environment.md#simulating-the-environment), and their messages name the parameters: `"locale" needs a language tag such as de-DE or pt-BR, not "german".` A `locale`, `timeZone` or `scale` of `"system"` on `restart` drops the recorded value. `scale` takes a number, such as `2`, or the string `"system"`.

### Windows

| Tool | Parameters | Like |
| --- | --- | --- |
| `windows` | `app` | [`cdb windows`](commands/windows-and-environment.md#cdb-windows) |
| `window` | `app`, `window`, `action` (required: `focus`, `move`, `resize`, `minimise`, `restore`, `close`), `x` and `y` (both, `move` only), `width` and `height` (both, 1 to 16384, `resize` only), `timeoutMs` (0 to 60000, `close` only, default 5000) | [`cdb window`](commands/windows-and-environment.md#cdb-window) |
| `dialog-choose` | `app`, `window`, `paths` (required: absolute paths) | [`cdb dialog choose`](commands/windows-and-environment.md#cdb-dialog) |
| `dialog-cancel` | `app`, `window` | [`cdb dialog cancel`](commands/windows-and-environment.md#cdb-dialog) |

- A parameter that does not go with the action, or one the action needs, is an invalid-arguments error: `"x" and "y" go with "action": "move" only.`, `"action": "resize" needs "width" and "height".`
- A change that did not happen as asked, a refused change (such as minimising a dialog), several showing windows without `window`, and a window still open after `timeoutMs` are tool results with `isError: true` and the CLI's message. With several windows the message says `name one with "window"`.
- `focus`, `dialog-choose` and `dialog-cancel` are the only tools that take keyboard focus from other apps: answering a file dialog focuses the window that owns it.
- `dialog-choose` and `dialog-cancel` answer the native file dialog an app has open. A relative path in `paths` is an invalid-arguments error: `"paths" must hold absolute paths; got notes.txt`. The answer names the dialog and the paths, with the panel note on its own line; the JSON is the CLI's. Messages that point at the dialog name these two tools, such as the refusal to close a file dialog and the hint `dump` adds to its text.

### Reading

| Tool | Parameters | Like |
| --- | --- | --- |
| `dump` | `app`, `window`, `filter`, `maxDepth` (≥ 1) | [`cdb dump --compact`](commands/reading.md#cdb-dump) |
| `find` | selector (`at` lists what is under a point, as `find --at`), `valuesOnly` | [`cdb find`](commands/reading.md#cdb-find) |
| `screenshot` | `app`, `window`, `marks`; for one element `text`, `tag`, `contains`, `regex`, `role`, `index`, `mark`; `allWindows`; `output`; to compare `compare`, `diff`, `threshold` (0 to 255), `tolerance` (percent, 0 to 100), `masks` (array of `"x,y,width,height"`), `maskTags` (array) | [`cdb screenshot`](commands/reading.md#cdb-screenshot) |
| `record` | `action` (required: `start` or `stop`); with `start`: `app`, `window`, `output` (GIF file) or `frames` (folder of PNG frames), `fps` (1 to 30, default 10), `timeoutMs` (1 to 600000, default 30000) | [`cdb record`](commands/reading.md#cdb-record) |
| `accessibility` | `app`, `window` | [`cdb accessibility`](commands/inspecting.md#cdb-accessibility) |

- `dump` answers the compact text tree, which fits a model's context, and the full tree (after `filter`) as `structuredContent`. `maxDepth` shortens only the text.
- `dump` and `find` show an element inside a popup or in-window dialog with its [layer](concepts.md#layers), `label "Rename" [popup layer 1] 770,56 112x48 enabled showing`, and the nodes in `structuredContent` carry `layer`. No tool or parameter changed for this.
- `accessibility` answers the CLI's text report and, as `structuredContent`, its `--json`. It answers as a success also when a control has no label: the report is the answer, not an error. Failing to reach the app or the window is an error, as for `dump`. With no window showing, its text is the note `No window of … is showing.`
- `screenshot` answers an `image` item (`image/png`, base64) and a text line such as `Captured 1800x800 pixels at scale 2.` It writes no file unless `output` is given; then the text adds `Saved to /…/shot.png.` and the JSON a `path`. With `marks: true` the image is the numbered picture and the text lists the numbers; see [Numbered screenshots](#numbered-screenshots).
- **One element:** with a selector, the image is the element's crop, the text reads `Captured push button "Increment": 224x72 pixels at scale 2.`, and the JSON is the CLI's element JSON. The rules and failures are those of [`cdb screenshot` of one element](commands/reading.md#one-element).
- **Every window:** with `allWindows: true`, the answer has one `image` item per showing window, one text line per window (`Window 0 "cdb sample": 1800x800 pixels at scale 2.`), and the CLI's JSON (`{"windows":[…]}`, each with a `path` only when `output` was given; the files are then named as by [`--all-windows`](commands/reading.md#every-window---all-windows)).
- **Comparing:** `compare` takes a baseline PNG and needs `output`, the file to save the new picture to (`compare needs output: the file to save this screenshot to, as cdb screenshot -o does.`); the CLI's comparison, its same-file checks and its difference image are used unchanged. The answer is a success whenever the comparison ran, matched or not: read `compare.matches` in `structuredContent`. When they differ, a second `image` item is the difference image. A missing or unreadable baseline, a mask tag that matches nothing, or no app is an error with the CLI's message, naming the parameters where the CLI names its flags: `The baseline /tmp/base.png does not exist. Save one first with a screenshot whose "output" is /tmp/base.png.`, `… Write it to another file with "output", such as "output": "current.png".` Out-of-range values name the parameter: `"threshold" needs a number from 0 to 255, not 300.`, `"tolerance" needs a number of percent from 0 to 100, such as 0.5 for 0.5%.`
- `marks`, a selector and `allWindows` exclude each other, and `compare` goes with none of them; the refusals are invalid-arguments errors naming the parameters, as the CLI's name its flags.
- How a client shows several images in one answer is up to the client, and has not been checked.

### App state and routes

| Tool | Parameters | Like |
| --- | --- | --- |
| `state` | `app`, `name` | [`cdb state`](commands/state-and-routes.md#cdb-state) |
| `open` | `app`; `route` with `parameters` (object of string values), or `link` | [`cdb open`](commands/state-and-routes.md#cdb-open) |

- Both need the app to register its state and routes with [`cdb-hooks`](hooks.md).
- `state` answers the CLI's text (every state with its JSON value, or one state's value alone) and, as `structuredContent`, its `--json`. A reader that failed is reported with its error in the text and the JSON, and the answer is still a success: the other states are the answer. An app that registers nothing answers the note `… registers no state.`
- `open` without `route` or `link` lists the routes and whether the app handles links, as `cdb open` does. With one, it opens it and answers `Opened … in MyApp (pid 4812).`
- `route` and `link` together, or `parameters` without `route` (even `{}`), are invalid-arguments errors: `Give "route" or "link", not both.`, `"parameters" goes with "route" only.` A parameter value that is not a string, or a parameter with an empty name: `"parameters" must be an object of string values with non-empty names.` An empty `name` or `route`: `"route" must be a non-empty string.` A `link` without a scheme, which `cdb open` would read as a route: `"link" must be a link with a scheme, such as myapp://settings.`
- An unknown state or route, no link handler, and a handler that threw are tool results with `isError: true` and the CLI's message.
- A state read right after `tap` can be stale until the app recomposes. Wait for the visible change first (`wait` for its text), then read the state.

### Input

| Tool | Parameters | Like |
| --- | --- | --- |
| `tap`, `double-tap`, `right-click`, `hover` | selector, `waitMs`, `noScroll` | [`cdb tap`](commands/input.md#cdb-tap) and [friends](commands/input.md#cdb-double-tap-cdb-right-click-cdb-hover) |
| `long-press` | selector, `holdMs` (600 to 30000), `waitMs`, `noScroll` | [`cdb long-press`](commands/input.md#cdb-long-press) |
| `scroll` | `app`, `window`, `direction` (`up`, `down`, `left`, `right`), `in`, `inContains`, `inRegex`, `inTag`, `inRole`, `inIndex`, `inMark`, `at` (a `{x, y}` window point to scroll at; does not go with `in…`, `to…` or `until…`), `steps` (1 to 100), `until`, `untilTag`, `to`, `toTag`, `toIndex`, `toMark`, `contains`, `regex`, `role` (for `until` or `to`), `maxSteps` (1 to 500), `timeoutMs`, `waitMs` | [`cdb scroll`](commands/input.md#cdb-scroll) |
| `drag` | selector for the start; `to`, `toContains`, `toRegex`, `toTag`, `toRole`, `toIndex`, `toAt`, `toMark` for the end; `via` (array of up to 20 `{x, y}` window points to pass through); `steps` (1 to 200), `durationMs` (0 to 30000), `waitMs`, `noScroll` | [`cdb drag`](commands/input.md#cdb-drag) |
| `type` | `app`, `window`, `text` (required; empty with `clear: true` only clears the field), `into`, `intoTag`, `intoMark`, `contains`, `regex`, `role`, `index`, `clear`, `waitMs`, `noScroll` | [`cdb type`](commands/input.md#cdb-type) |
| `key` | `app`, `window`, `keys` (required, array of key specs such as `"cmd+a"`), `on`, `onTag`, `onMark`, `contains`, `regex`, `role`, `index`, `waitMs`, `noScroll` | [`cdb key`](commands/input.md#cdb-key) |
| `paste` | `app`, `window`, `text` (required), `into`, `intoTag`, `intoMark`, `contains`, `regex`, `role`, `index`, `noRestore`, `waitMs`, `noScroll` | [`cdb paste`](commands/input.md#cdb-paste) |
| `menu` | `app`, `window`, `path` (array of menu names; empty or left out lists the menu bar) | [`cdb menu`](commands/input.md#cdb-menu) |
| `clipboard-get` | `app` | [`cdb clipboard get`](commands/input.md#cdb-clipboard) |
| `clipboard-set` | `app`, `text` (required) | [`cdb clipboard set`](commands/input.md#cdb-clipboard) |

`scroll` with `to` scrolls the nearest scroll pane around that element until the element is fully inside it, as [`cdb scroll --to`](commands/input.md#cdb-scroll) does. The text is `Scrolled "Save" into view (6 steps)`, or `"Save" was already in view`. `to`, `toTag` and `toMark` pick the element; `contains`, `regex` and `role` narrow it (the same parameters narrow `until`), `toIndex` picks among several matches, `maxSteps` limits the wheel steps (default 50), and `waitMs` waits for the element. `to` does not go with `direction`, `until`, `untilTag`, `steps`, `timeoutMs` or any `in` parameter; the call is invalid params naming the parameter as given. When no element matches, the result is the usual not-found text with `If it is in a lazy list, try the scroll tool with "until" "Save"`. A `toMark` whose element is not fully in view is refused with `Marked element <n> is not fully in view, and a mark can't be followed while scrolling. Use its text instead: "<name>"`.

`menu` lists the menu bar when `path` is empty or left out, and chooses the item at `path` otherwise, as [`cdb menu`](commands/input.md#cdb-menu) does. A `path` with an empty name is an invalid-arguments error: `"path" must not hold an empty name.` A missing menu bar, menu or item (with the closest names), a disabled item, a path that ends on a menu, a path that goes on past an item, a menu cdb cannot read (one the app fills only when opened), and several windows with a menu bar without `window` are tool results with `isError: true` and the CLI's message. The success text is the CLI's; the JSON is the CLI's `--json`.

### Waiting and checking

| Tool | Parameters | Like |
| --- | --- | --- |
| `wait` | selector (no `at`); one of `gone`, `changes`, `idle`, `value`, `valueContains`, `valueRegex`, `enabled`, `disabled`, `focused`, `checked`, `unchecked`, `selected`; `timeoutMs`, `pollMs` (≥ 1), `quietForMs` | [`cdb wait`](commands/checking.md#cdb-wait) |
| `assert` | selector (no `at`); one of `gone`, `value`, `valueContains`, `valueRegex`, `enabled`, `disabled`, `focused`, `checked`, `unchecked`, `selected` | [`cdb assert`](commands/checking.md#cdb-assert) |

A failed `assert`, a `wait` that times out, and a `find` with no match are tool results with `isError: true`. A `mark` on `find`, `assert` and `wait` keeps its meaning as in the CLI: "this role, name and test tag, at this place" ([Waiting and checking](commands/checking.md#a-number-in-a-check---mark)).

### Logs

| Tool | Parameters | Like |
| --- | --- | --- |
| `logs` | `app`, `level` (`trace` to `error`), `grep`, `regex`, `uncaught`, `limit` (1 to 1000, default 200), `after` (≥ 0) | [`cdb logcat`](commands/logs.md#cdb-logcat) without `--follow` |

## Numbered screenshots

A model that sees a picture can name what it sees by number instead of guessing a text or coordinates. Call `screenshot` with `marks: true`:

```json
{"name":"screenshot","arguments":{"marks":true}}
```

The answer has the numbered picture as an `image` item, the CLI's list as text, and the CLI's `--json` (without `path`) as `structuredContent`:

```
Captured 1800x800 pixels at scale 2. Numbered 47 elements; pass a number as mark to tap, type and the other input tools.
 1  push button "Increment" [tag=increment] 0,6 112x36 enabled focused showing
 2  label "Count: 8" 0,48 57x17 enabled showing
 3  text "Search" value="hello" 0,65 280x56 enabled showing
 …
```

The notes the CLI prints on stderr (nothing to number, more than 150, a partial tree) are added to the text.

Numbers follow the CLI's order: the topmost [layer](concepts.md#layers) first, then tree order. While a menu or dialog is open its elements come first, elements it covers wholly or at their centre get no number, and an open in-window dialog leaves only its own elements numbered ([Numbered screenshots](commands/reading.md#numbered-screenshots)).

Then pass a number to an input tool: `mark` for `tap`, `double-tap`, `right-click`, `hover`, `long-press` and the start of `drag`; `toMark` for the end of `drag`; `inMark` and `toMark` for `scroll`; `intoMark` for `type` and `paste`; `onMark` for `key`. `find`, `assert`, `wait` and `screenshot` take `mark` too. A mark replaces the rest of that selector.

```json
{"name":"tap","arguments":{"mark":1}}
```

The numbers follow the [validity rule](commands/reading.md#numbered-screenshots), with one difference: each `cdb mcp` session keeps its own numbers in memory, from its own last `screenshot` with `marks`. A `cdb screenshot --marks` in a terminal does not renumber the model's picture, and the model's numbers cannot be used from a terminal.

A changed element, or a number from no screenshot, is a tool result with `isError: true`, and the hint names the tool:

```
Element 2 (label "Count: 8") is no longer where the numbered screenshot showed it in SampleAppKt (pid 19487): the screen changed. Now there: "Count: 9", "groupbox", "unknown". Take a new numbered screenshot: call screenshot with marks: true
```

A mark with another parameter of the same selector is an invalid-arguments error: `Give exactly one of "text", "tag", "at" or "mark".`

A `window` index other than the window the number came from is refused the same way as a number from no screenshot: `Element 2 (label "Count: 8") is in window 0 of the numbered screenshot, but "window" names window 1. Leave out "window": the number already names its window.`

## Recording

`record` records a window while the model uses the other tools. The server answers one call at a time, so the recording runs on a thread the session owns, between two calls:

```json
{"name":"record","arguments":{"action":"start","output":"/tmp/flow.gif"}}
{"name":"tap","arguments":{"text":"Increment"}}
{"name":"record","arguments":{"action":"stop"}}
```

- **`start`** checks the parameters as `cdb record` checks its flags (exactly one of `output` and `frames`), waits for the first frame, and answers `Recording MyApp (pid 4812) to /tmp/flow.gif at 10 frames a second, for at most 30s. Call record with action stop to finish.` with `{"state":"recording","path":"/tmp/flow.gif","format":"gif","fps":10,"timeoutMs":30000}`. A first frame that fails (no app, no window, an agent too old) is an error with the CLI's message, and nothing keeps running.
- **`stop`** ends the recording, waits for the file to be finished, and answers the CLI's summary and `--json`, with its notes (the window closed, the app stopped, frames that failed). A recording that reached `timeoutMs` stopped by itself; `stop` still answers its summary. A `start` after it, without a `stop`, adds that summary to its answer (`An earlier recording had already stopped: /tmp/flow.gif: 9 frames over 3s (3 a second).`, and its `--json` as `earlier`), and a `start` that fails keeps it for `stop`.
- **One recording at a time.** A second `start` while one runs is an error: `Already recording to /tmp/flow.gif. Stop it first: record with action stop.` A `stop` with nothing recording: `Nothing is being recorded. Start with record action start.` `app`, `window`, `output`, `frames`, `fps` and `timeoutMs` go with `start` only. Refusals name the parameters, with examples in the same terms: `/tmp/out is a folder. Give a GIF file with "output", for example "output": "demo.gif".`
- **When the session ends** (stdin closes, or `cdb mcp` gets SIGTERM), a running recording is stopped and its file finished before the server exits. If the file cannot be finished within the wait after a stop, what was written is removed and the answer says so, and the recording thread left behind cannot keep `cdb mcp` from exiting. A recording that breaks on an unexpected error removes its unfinished file too.

## Polling logs

The `logs` tool never follows. It returns the last `limit` matching lines that are kept, and a `lastSeq`:

```json
{"source":"launchLog","notes":[],"lines":[{"seq":1,"time":null,"level":"info","source":"log","thread":null,"logger":null,"message":"cdb-sample: ready","stackTrace":null,"uncaught":false}],"lastSeq":1}
```

To read only what is new, call it again with `after` set to the `lastSeq` you got. `lastSeq` is the highest sequence number read, before filtering, so polling never repeats a line. Lines are skipped only when more than `limit` match between two calls, or the app's agent dropped them. When the source restarted its numbering (the agent's capture expired and started again), the answer ignores `after`, returns what is kept, and adds a note.

`source` is `agent` or `launchLog`, as described under [Where the lines come from](commands/logs.md#where-the-lines-come-from). `notes` holds what the CLI prints on stderr, such as the "Recording … from now on" note on the first call to an app read from its agent.

## Safety

The tools act only on apps cdb can see through their port files. `kill` keeps its check that a pid still belongs to the app. `launch` runs exactly the command the model gives, so treat a model's `launch` call like any command you would run yourself. Text given to `type` and `paste` never appears in results or logs.

Next: [Gradle plugin](gradle-plugin.md) · [Troubleshooting](troubleshooting.md)
