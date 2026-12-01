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

- **Transport:** stdio, one JSON-RPC 2.0 message per line, UTF-8. stdout carries only MCP messages; anything else goes to stderr. The server exits when stdin closes.
- **Protocol:** MCP `2025-06-18`. It handles `initialize`, `notifications/initialized`, `ping`, `tools/list` and `tools/call`. It offers tools only, no resources or prompts.
- **One call at a time.** Long calls such as `wait` and `launch` block until they finish.
- **Same behaviour as the CLI.** Each tool runs the same code as the CLI command of the same name, with the same defaults, limits and messages. Parameters are the CLI flags in camelCase. Durations are in milliseconds (`timeoutMs`).
- **Results.** A tool's text is what the CLI prints on stdout, plus any warning that matters to the caller (a partial tree, the screen-capture fallback). Most tools also return `structuredContent`, which is the CLI's `--json` output. `devices` wraps its list as `{"apps": [...]}` and `kill` as `{"results": [...]}`, since MCP needs an object.
- **Failures.** Anything the CLI would report with exit codes 1 to 4 comes back as a tool result with `isError: true` and the CLI's message, so the model can read it and act:

  ```json
  {"content":[{"type":"text","text":"No element \"Incremnt\" in SampleAppKt (pid 62039). Closest: \"Increment\", \"Animate\", \"Line 1\""}],"isError":true}
  ```

  Invalid arguments (a wrong type, two parameters that exclude each other, an unknown tool) are JSON-RPC errors, code `-32602`, naming the parameters:

  ```json
  {"jsonrpc":"2.0","id":7,"error":{"code":-32602,"message":"Give exactly one of \"text\", \"tag\" or \"at\"."}}
  ```

## Tools

24 tools. Every tool that acts on an app takes an optional `app` (name or pid), like `-a`; it can be left out when one app is running. Tools that act on elements take an optional `window` (title as a string, or index as an integer).

### Shared element parameters

The tools marked *selector* below take these, as the CLI's selector does:

| Parameter | Type | Meaning |
| --- | --- | --- |
| `text` | string | Text of the element: an exact match on its name, unless `contains` |
| `contains` | boolean | Match the text anywhere in the name |
| `regex` | boolean | Read the text as a regular expression that may match anywhere in the name |
| `tag` | string | Test tag of the element |
| `role` | string | Role as `dump` prints it. With a text or tag it narrows that match |
| `index` | integer ≥ 0 | Which match when several match |
| `at` | `{x, y}` | Window coordinates (pointer tools only) |

### Apps and lifecycle

| Tool | Parameters | Like |
| --- | --- | --- |
| `devices` | none | [`cdb devices`](commands/apps-and-lifecycle.md#cdb-devices) |
| `launch` | `jar`, or `classpath` and `main`, or `command` (array of words); `args` (array), `jvmArgs` (array), `env` (object of strings), `cwd`, `name`, `dataDir`, `until` (`agent` or `window`), `timeoutMs`, `keepOnFailure` | [`cdb launch`](commands/apps-and-lifecycle.md#cdb-launch) |
| `attach` | `app` (required), `name`, `timeoutMs` | [`cdb attach`](commands/apps-and-lifecycle.md#cdb-attach) |
| `quit` | `app`, `timeoutMs` | [`cdb quit`](commands/apps-and-lifecycle.md#cdb-quit) |
| `kill` | `app`, `all`, `timeoutMs`, `force`, `noForce` | [`cdb kill`](commands/apps-and-lifecycle.md#cdb-kill) |
| `restart` | `app`, `env` (object of strings), `stopTimeoutMs`, `timeoutMs` | [`cdb restart`](commands/apps-and-lifecycle.md#cdb-restart) |

`launch` always runs detached. Unlike the CLI, `attach` without an `app` does not list the JVMs on the machine; it is an invalid-arguments error.

### Reading

| Tool | Parameters | Like |
| --- | --- | --- |
| `dump` | `app`, `window`, `filter`, `maxDepth` (≥ 1) | [`cdb dump --compact`](commands/reading.md#cdb-dump) |
| `find` | selector (no `at`), `valuesOnly` | [`cdb find`](commands/reading.md#cdb-find) |
| `screenshot` | `app`, `window` | [`cdb screenshot`](commands/reading.md#cdb-screenshot) |

- `dump` answers the compact text tree, which fits a model's context, and the full tree (after `filter`) as `structuredContent`. `maxDepth` shortens only the text.
- `screenshot` answers an `image` item (`image/png`, base64) and a text line such as `Captured 1800x800 pixels at scale 2.` It writes no file.

### Input

| Tool | Parameters | Like |
| --- | --- | --- |
| `tap`, `double-tap`, `right-click`, `hover` | selector | [`cdb tap`](commands/input.md#cdb-tap) and [friends](commands/input.md#cdb-double-tap-cdb-right-click-cdb-hover) |
| `long-press` | selector, `holdMs` (600 to 30000) | [`cdb long-press`](commands/input.md#cdb-long-press) |
| `scroll` | `app`, `window`, `direction` (`up`, `down`, `left`, `right`), `in`, `inContains`, `inRegex`, `inTag`, `inRole`, `inIndex`, `steps` (1 to 100), `until`, `untilTag`, `contains`, `regex`, `role`, `maxSteps` (1 to 500), `timeoutMs` | [`cdb scroll`](commands/input.md#cdb-scroll) |
| `drag` | selector for the start; `to`, `toContains`, `toRegex`, `toTag`, `toRole`, `toIndex`, `toAt` for the end; `steps` (1 to 200), `durationMs` (0 to 30000) | [`cdb drag`](commands/input.md#cdb-drag) |
| `type` | `app`, `window`, `text` (required), `into`, `intoTag`, `contains`, `regex`, `role`, `index`, `clear` | [`cdb type`](commands/input.md#cdb-type) |
| `key` | `app`, `window`, `keys` (required, array of key specs such as `"cmd+a"`), `on`, `onTag`, `contains`, `regex`, `role`, `index` | [`cdb key`](commands/input.md#cdb-key) |
| `paste` | `app`, `window`, `text` (required), `into`, `intoTag`, `contains`, `regex`, `role`, `index`, `noRestore` | [`cdb paste`](commands/input.md#cdb-paste) |
| `clipboard-get` | `app` | [`cdb clipboard get`](commands/input.md#cdb-clipboard) |
| `clipboard-set` | `app`, `text` (required) | [`cdb clipboard set`](commands/input.md#cdb-clipboard) |

### Waiting and checking

| Tool | Parameters | Like |
| --- | --- | --- |
| `wait` | selector (no `at`); one of `gone`, `changes`, `idle`, `value`, `valueContains`, `valueRegex`, `enabled`, `disabled`, `focused`, `checked`, `unchecked`, `selected`; `timeoutMs`, `pollMs` (≥ 1), `quietForMs` | [`cdb wait`](commands/checking.md#cdb-wait) |
| `assert` | selector (no `at`); one of `gone`, `value`, `valueContains`, `valueRegex`, `enabled`, `disabled`, `focused`, `checked`, `unchecked`, `selected` | [`cdb assert`](commands/checking.md#cdb-assert) |

A failed `assert`, a `wait` that times out, and a `find` with no match are tool results with `isError: true`.

### Logs

| Tool | Parameters | Like |
| --- | --- | --- |
| `logs` | `app`, `level` (`trace` to `error`), `grep`, `regex`, `uncaught`, `limit` (1 to 1000, default 200), `after` (≥ 0) | [`cdb logcat`](commands/logs.md#cdb-logcat) without `--follow` |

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
