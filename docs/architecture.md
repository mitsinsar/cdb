[Docs](README.md) › Architecture

# Architecture

How cdb is put together: the modules, what goes over the socket, how the agent stays out of the app's way, and how the project was built up.

## Modules

| Module | What it is | Depends on | Language, bytecode |
| --- | --- | --- | --- |
| `protocol` | What the agent and the CLI send each other: requests, results, errors, the port file, the agent's attach arguments, and a small JSON codec | nothing | Kotlin, Java 11 |
| `agent` | The Java agent that runs inside the app | `protocol`, shaded in | Kotlin, Java 11 |
| `client` | The client side of the agent's socket: connection, finding apps, choosing one; and the [client library](client-library.md) (`Cdb.connect`) | `protocol` | Kotlin, Java 11 |
| `cli` | The `cdb` command, and the implementation of the MCP tools | `protocol`, `client`, `inspector`, `mcp`, Clikt | Kotlin, Java 17 |
| `inspector` | The label audit behind `cdb accessibility`, and the inspector behind `cdb inspect`: its view of a capture, its web server on `127.0.0.1` (the JDK's `com.sun.net.httpserver`) and its page (plain HTML, CSS and JavaScript modules, served from the jar) | `protocol` | Kotlin, Java 17 |
| `mcp` | The MCP server: JSON-RPC over stdio, tool schemas, and the `CdbTools` interface it calls | `protocol` | Kotlin, Java 17 |
| `hooks` | `cdb-hooks`, the library an app adds to expose state, routes and deep links ([App hooks](hooks.md)) | nothing; nothing in cdb depends on it in production | Java, Java 11 |
| `gradle-plugin` | The Gradle plugin `com.mitsinsar.cdb` | `protocol` at compile time only | Java, Java 11 |
| `integration-tests` | End-to-end tests against real sample apps | `cli`, `client`, `protocol`, and the test fixtures of `client` and `mcp` | Kotlin, with one Java test |
| `sample-apps/floor`, `sample-apps/newest` | One test window (`sample-apps/shared-src`) built on Compose 1.5.12 and 1.12.2, registering hooks. Separate Gradle builds, never shipped | Compose Desktop, the `cdb-hooks` jar as a file | Kotlin |
| `sample-apps/demo` | The Tasks app the README pictures are made from (`docs/images/make-images.sh`). A separate Gradle build, not built by `check`, never shipped | Compose Desktop, the `cdb-hooks` jar as a file | Kotlin |
| `build-logic` | An included build with the `cdb.published` and `cdb.release` Gradle plugins: POMs, signing, the staging repository, the release archives, the Homebrew formula and the Central bundle ([Releasing](releasing.md)) | Gradle's own plugins | Java, Java 17 |

```
                  protocol
          ↗    ↑     ↑     ↑     ↖
     agent    mcp  client inspector  gradle-plugin (compile only)
               ↖     ↑     ↗
                    cli
```

- `cli` never imports from `agent`. The CLI's distribution bundles the agent jar (`agent/cdb-agent.jar`), but that is packaging, not a code dependency. The Gradle plugin bundles the same jar as a resource.
- `client` is the second shared module, after `protocol`. The CLI's connection to agents (`AgentClient`, `sendOnce`, read timeouts), app discovery (`AppDirectory`, `CdbHome`, `RunningApps`) and app selection (`selectApp`) moved into it from `cli` in slice 9, with their texts unchanged, so the CLI and the library share one implementation. What `cli` and `integration-tests` need from it but test authors should not rely on is public behind `@InternalCdbApi`, an opt-in annotation at error level; `cli` opts in through its compiler options, and `integration-tests` file by file (`@file:OptIn`), so the library's own tests there compile against its public API only. The library's own API (`Cdb`, `ConnectOptions`, `CdbApp` and its extension functions, `Select`, `CdbException`) needs no opt-in.
- `inspector` knows nothing about apps, sockets to agents or exit codes. The CLI hands it a source of captures (which reaches the app through the CLI's own runner) and the way a node is written as a `dump` line, so a tree row on the page reads exactly like `cdb dump`. The server computes every row, text, area and the order in which a click picks elements; the page's script only renders. Two pieces of tree knowledge moved from the CLI's numbered screenshots into `protocol/.../tree/` in slice 10 so both can use them: the element roles (`TreeRoles.kt`: window-level, actionable and scroll-pane roles) and `Bounds.intersection`. Two more moved in slice 11: the walk that gives each node its visible part and the topmost-first order (`protocol/.../tree/VisibleParts.kt`, `PlacedNode.kt`, moved from the inspector, now clipping with the same scroll-pane rule the agent and the marks use), used by the inspector and `find --at`; and the rule that a node is a numbered element (`protocol/.../request/MarkedElement.kt`, moved from the agent), used by the agent and the element `screenshot`. Slice 13 added popup and dialog layers: `NodeLayer.kt` in `protocol/.../tree/` (a node's `layer`, its kind, and `layerIndexOf`), `LayerArea.kt` (the area each layer covers: a dialog the whole window, a popup the visible parts of its elements other than its root), and `topmostFirst` in `VisibleParts.kt` now ranks a layer's elements first where they lie inside that area, then by depth; a popup's root, which spans the window, ranks beneath the content. The marks drop what that same area covers, so the inspector's click, `find --at` and the marks agree on what is on top. The agent reads Compose's `IsPopup` and `IsDialog` semantics in `ComposeSemantics.kt` (the one file that reaches Compose), and `LayerOrder.kt` numbers each window's layers in drawing order.
- `hooks` and the agent share no code. The agent must not link a class of the app's, so it reads `com.mitsinsar.cdb.hooks.AgentBridge` by reflection, by name, from the app's system class loader or, when that holds no registrations, from its Compose windows' loader. `AgentBridge`'s three methods (`states`, `routes`, `links`) return only JDK types and are a contract that is only ever added to; the names are written once in each module (`AgentBridge.java`, and `HookBridgeNames` in the agent's one reflection file), and an agent test with `cdb-hooks` on its classpath checks that they match. The agent jar holds no `com/mitsinsar/cdb/hooks/` class.
- `protocol` and `client` are published libraries, so they are compiled at Kotlin language and API version 2.0 (with `kotlin-stdlib` 2.0.21 in their POMs) for Kotlin 1.9 consumers; the other modules use the build's Kotlin. The agent jar relocates `com.mitsinsar.cdb.protocol` to `com.mitsinsar.cdb.agent.shaded.protocol`, so an app that has `cdb-client` or `cdb-protocol` of another version on its classpath does not clash with the agent's copy.
- `mcp` declares the `CdbTools` interface and never sees sockets or processes. `cli` implements it with the code its commands already use, so a tool and its command cannot drift apart.
- Inside each module, packages are named after the concept they serve: `tree/`, `input/`, `wait/`, `logs/`, `screenshot/`, `attach/`, `launch/`.

## The protocol

Newline-delimited JSON over a TCP socket on `127.0.0.1`: one request and one response per line, many per connection.

```json
{"id":1,"token":"…","protocolVersion":1,"command":"tap","target":{"kind":"text","text":"Increment","match":"exact"}}
{"id":1,"result":{"kind":"tapped","node":{…}}}
{"id":2,"error":{"code":"not_found","message":"…","closest":["Increment"]}}
```

- **Checks, in order:** the envelope (`id`, `token`, `protocolVersion`), then the token (compared in constant time, never logged; a wrong one closes the connection), then the version, then the command. Requests are validated before any work runs.
- **Error codes:** `unauthorized`, `unsupported_version`, `bad_request`, `not_found`, `ambiguous`, `timeout`, `check_failed`, `internal`, and `busy` (the agent holds as many connections as it can and did not read the request; it answers with id 0 and closes). The CLI maps them to [exit codes](concepts.md#exit-codes).
- **Versioning.** The protocol is at version 1, and every change since the first release has been additive: new commands, new optional fields. Responses tolerate values a later agent adds; requests are strict. The agent's `info` answer lists its `commands` and `features`, and the CLI refuses a request an older agent cannot serve, rather than letting it be misread. For example, a `drag` along a path sends a `via` array of points, which only an agent listing the `dragVia` feature reads; a drag without one encodes exactly as before.
- **`info` and `process`.** The wire `info` is the handshake: the CLI sends it before every command that needs a feature check, so it stays cheap and answers before the app's UI has started. What `cdb info` shows comes from a separate wire command, `process`, which the CLI sends and whose answer lists memory, threads, CPU and Java facts, and with `withThreads` a thread dump. The agent reads it from `java.lang.management` on a background thread, loads no AWT class, and measures CPU over 0.5 s, so the CLI computes the percent from raw numbers. An older agent that does not list `process` gets the usual "older" refusal.
- **Golden tests** pin the exact wire text of every message, so a rename fails the build. Names that are stored or sent (protocol fields, port-file fields, `--json` fields, CLI flags, MCP tool names) are never renamed.
- **No serialization library.** The agent cannot bring one without risking a clash with the app's own, so `protocol` has a small hand-written JSON reader and writer, shared by every module.

## The agent is a guest

The agent runs in an app someone else wrote. It must never be the reason that app breaks. These rules shape all of its code:

- **It never crashes the host.** Every entry point catches what it throws and reports it to the CLI as an error. A failure to start prints one `cdb:` line to stderr and leaves the app running.
- **It never blocks the UI thread.** Trees are read and input is sent on the event dispatch thread in short, bounded steps: at most 500 ms per tree walk, 20,000 nodes and 200 levels. Waiting, socket serving and encoding happen on background threads. A wait keeps the UI thread busy at most about a fifth of the time. A step that times out is skipped when its turn comes, so a late tap never clicks.
- **It does nothing until asked.** Loading it opens one socket and writes one port file. No polling, no work per frame, no listeners left on windows. It touches no AWT class until the app has started its own UI, so it cannot change how the app sets up AWT. Log capture starts at the first `logcat` and removes itself five minutes after the last.
- **It brings nothing the app might also have.** The agent jar has no dependency outside the JDK. The Kotlin standard library it is written with is shaded and relocated under `com.mitsinsar.cdb.shaded.kotlin`, and the protocol under `com.mitsinsar.cdb.agent.shaded.protocol`; a test fails the build if the jar holds any class outside `com/mitsinsar/cdb/`, an unrelocated protocol class or a `cdb-hooks` class.
- **Localhost only, with a token.** The socket binds to `127.0.0.1`. A request without the app's token is refused. A small worker pool and a connection cap keep a local process from piling up threads; idle connections close after 30 s and requests over 1 MiB are refused.
- **It leaves things as they were.** No mouse button or key is left held after a failure. `paste` puts the clipboard back. Log capture puts back the streams and handlers it installed, unless the app has replaced them since. The port file is removed when the app exits, and a second load into the same process is refused.
- **Public APIs first.** Where no public API exists (test tags, the in-process screenshot, recomposer state, focus announcements), the internal one is isolated in a single file that names what it relies on, and any failure falls back instead of throwing.

## How things are read and sent

- **The tree** comes from `javax.accessibility`, which Compose fills from its semantics. Test tags and names are read from Compose's semantics by reflection, so they are the same on every supported version.
- **Pointer input** is AWT mouse events posted to the system event queue, addressed to the component under the point. They reach Compose even when the app is not the active application.
- **Key input** is AWT key events dispatched straight to the window's focus owner, since posted key events are dropped while the app is in the background.
- **Screenshots** come from Skiko's snapshot of the window's Skia layer, with screen capture as the last fallback.
- **Waits** run in the agent, as one request. The agent reads Compose's recomposition count to skip tree walks when nothing changed.

## Not built yet

Trying cdb by hand on a Linux and a Windows desktop. The first release: the build stages everything for Maven Central, the Gradle Plugin Portal, a GitHub release and the Homebrew tap, but nothing has been uploaded yet ([Releasing](releasing.md)).

Next: [Contributing](contributing.md)
