[Docs](README.md) › Client library

# Client library

`client` is a small Kotlin library for driving a Compose Desktop app from a test that runs in another JVM, without spawning the `cdb` command for each step. It talks to the same agent, over the same socket, as the CLI; the CLI itself uses it for its connection.

```kotlin
val app = Cdb.connect("Demo", ConnectOptions().withTimeout(Duration.ofSeconds(30)))
app.tap(Select.text("Sign in"))
app.waitFor(Select.text("Welcome, Ada"))
```

**It is not published yet.** Its coordinates will be `com.mitsinsar:cdb-client`; until the first release there is no Maven artifact, so use it from a checkout of cdb, as below. The API may still change before the first release.

## Adding it

Inside the cdb build, depend on the module:

```kotlin
dependencies {
    testImplementation(project(":client"))
}
```

From another Gradle build, include a cdb checkout as a composite build and substitute the module (not tried yet; a published release will replace this with a normal dependency):

```kotlin
// settings.gradle.kts
includeBuild("../cdb") {
    dependencySubstitution {
        substitute(module("com.mitsinsar:cdb-client")).using(project(":client"))
    }
}

// build.gradle.kts
dependencies {
    testImplementation("com.mitsinsar:cdb-client")
}
```

The library compiles to Java 11 bytecode and depends only on cdb's `protocol` module, whose types (`TapTarget`, `UiNode`, `WindowInfo`, `Command`, `AgentError`) are part of its API. It is built with Kotlin 2.4 at language and API version 2.0, and asks for `kotlin-stdlib` 2.0.21, so a test compiled with Kotlin 1.9 or newer can use it (Compose 1.5.12 apps use Kotlin 1.9); a newer Kotlin in your build replaces that standard library version.

## Connecting

The library does not start apps. Start yours first, with `cdb launch`, the Gradle plugin, or `-javaagent` (see [Getting started](getting-started.md)), then connect:

```kotlin
val app = Cdb.connect("Demo", ConnectOptions().withTimeout(Duration.ofSeconds(30)))
```

- `app` is a name or a pid, as `-a` takes. Leave it out (`Cdb.connect()`) to use the only running app.
- `withTimeout` sets how long to wait for the app to appear: the library reads the apps folder every 100 ms until one matches. The default is zero: look once.
- `withHome` sets the cdb folder the agents write their port files to. The default is the CLI's: `CDB_HOME` when it is set, else `~/.cdb`.
- Each returns a new `ConnectOptions` with that one value changed, so they chain: `ConnectOptions().withHome(home).withTimeout(timeout)`.

`connect` then asks the agent for its version once, so an app whose agent does not answer fails here. The `CdbApp` it returns has `name`, `pid` and `agentVersion`.

`CdbApp` holds no connection: every command opens its own, as the CLI does, so a test can pause between steps for as long as it likes (the agent closes a connection idle for 30 seconds). It keeps no state of its own. The agent runs up to 4 commands at once and holds up to 16 more connections waiting. Past that it answers that it is busy, without reading the command, and the library sends the command again with a growing pause until the command's timeout runs out; then it throws `CdbException.Unreachable`. So one `CdbApp` can be shared by many threads, though the order their commands reach the UI in is not defined.

## Commands

The typed commands are Kotlin extension functions on `CdbApp`, so they need an import each (`import com.mitsinsar.cdb.client.tap`). From Java they are static methods in five classes, with the app as the first argument: `CdbAppActions.tap(app, Select.text("Save"))`.

`tap`, `type` and `clear` also scroll a scrolled-out element into view before they act, with no parameter to turn it off; `scrollTo` does only the scrolling. `scrollTo` waits up to 2 seconds for its element and throws `CdbException.Refused` with `AgentError.NotFound` when none matches or when it stays scrolled out after 50 steps (`reason` is `STILL_SCROLLED_OUT`). An element that is not in the tree, as in a lazy list far from the viewport, cannot be reached this way.

`tap`, `type` and `clear` wait for their element (`type` always for 2 seconds, with no parameter): one that is not there yet is waited for up to `targetWaitMs` milliseconds (2 seconds by default; 0 fails at once), and the command throws `CdbException.Refused` with `AgentError.NotFound` only after the wait. The call can take that long longer, and its read timeout grows by the same amount. An agent older than this library ignores the wait and fails at once; the library does not check.

| Function | Java class | Returns |
| --- | --- | --- |
| `tap(text: String, targetWaitMs = 2000)` | `CdbAppActions` | The tapped element. Taps the element whose text is exactly `text`, or when none is, the one whose name starts with `text` and `, ` |
| `tap(target, window = null, targetWaitMs = 2000)` | `CdbAppActions` | The tapped element, or `null` when `target` is a point in the window (`TapTarget.At`) |
| `scrollTo(target, window = null)` | `CdbAppActions` | The `CommandResult.ScrolledTo` (the element and the wheel steps taken, 0 when it was already in view). Scrolls the nearest scroll pane around the element until it is fully inside |
| `type(text, into = null, window = null)` | `CdbAppActions` | Characters typed. Types into `into`, or into the focused element |
| `clear(field = null, window = null, targetWaitMs = 2000)` | `CdbAppActions` | Nothing. Empties `field`, or the focused element, without typing |
| `key(vararg keys: KeyPress)` | `CdbAppActions` | Nothing. Presses the keys in order on the focused element |
| `quit()` | `CdbAppActions` | How many windows were asked to close. It does not wait for the app to exit |
| `chooseFile(paths: List<Path>, window = null)`, `chooseFile(vararg paths: Path)` | `CdbAppFileDialogs` | The `CommandResult.FileDialogChosen`. Answers the open native file dialog with the paths, sent as absolute normalized paths |
| `cancelFileDialog(window = null)` | `CdbAppFileDialogs` | The `CommandResult.FileDialogCancelled`. Cancels the open native file dialog |
| `menus(window = null)` | `CdbAppMenus` | The menu bar of `window` as a list of `MenuEntry` trees. Default: the only window that has a menu bar. |
| `menu(topMenu: String, vararg pathBelow: String)` | `CdbAppMenus` | The `MenuEntry` of the item chosen by its menu path, such as `menu("View", "Work")`. The menu is not opened |
| `dump(window = null)` | `CdbAppReading` | The UI tree of `window`, or of every window |
| `find(target, window = null)` | `CdbAppReading` | The matching elements; an empty list when none match |
| `assertElement(target, check = ElementCheck.Exists, window = null)` | `CdbAppReading` | The element, when it passes `check` |
| `screenshot(window = null)` | `CdbAppReading` | PNG bytes of `window`, or of the only window |
| `windows()` | `CdbAppReading` | The app's open windows |
| `readStates()` | `CdbAppReading` | Every state the app registers with [cdb-hooks](hooks.md), in order; a reader that failed is an `AppState.Failed`. Empty for an app without cdb-hooks |
| `readState(name)` | `CdbAppReading` | The state registered as `name` (`AppState.Read` with its JSON `value`, or `AppState.Failed`) |
| `routes()` | `CdbAppReading` | The registered routes, and whether the app handles links |
| `open(route, parameters = emptyMap())` | `CdbAppActions` | Nothing. Opens the route with its parameters and waits for the app to recompose |
| `openLink(link: URI)` | `CdbAppActions` | Nothing. Gives the link to the app's link handler and waits for the app to recompose |
| `waitFor(target, timeout = 10s, window = null)` | `CdbAppWaits` | The element, once one matches |
| `waitUntilGone(target, timeout = 10s, window = null)` | `CdbAppWaits` | Nothing, once none matches |
| `waitUntilIdle(timeout = 10s)` | `CdbAppWaits` | Nothing, once the UI stops changing |

`send(command: Command): CommandResult` is a member of `CdbApp`: it sends any protocol command as it is and returns the agent's result, for what the typed functions do not cover. Waits poll every 100 ms and count the UI as idle after 300 ms without a change, as `cdb wait` does. Every function with defaults has Java overloads, and durations are `java.time.Duration`.

`chooseFile` and `cancelFileDialog` throw `CdbException.Refused` with `AgentError.NotFound` when no file dialog is open, with `AgentError.Ambiguous` when several are open and no window is named, and with `AgentError.BadRequest` when the named window is not a file dialog; `chooseFile` also throws `AgentError.BadRequest` for a path the agent refuses. On macOS the native panel stays on screen until the app quits; the library can keep driving the app.

`menus` throws `CdbException.Refused` with `AgentError.NotFound` when the app has no menu bar. `menu` throws it with `AgentError.NotFound` (its `closest` names the nearest names) when no menu or item matches, and with `AgentError.BadRequest` when the item is disabled, the path ends on a menu, or it goes on past an item or a menu cdb cannot read.

An unknown state or route, or no link handler, throws `CdbException.Refused` with `AgentError.NotFound`; a route or link handler that threw, `AgentError.HookFailed`. A state read right after `tap` can be stale until the app recomposes: `waitFor` the visible change first.

`key` takes `KeyPress` values, not the CLI's `"cmd+s"` spelling: `app.key(KeyPress(KeyName.S, setOf(KeyModifier.META)))`. The library does not check the agent's version before sending; an agent too old for a command refuses it with `BadRequest`.

## Selecting elements

`Select` builds the targets:

| Function | Matches |
| --- | --- |
| `Select.text("Sign in")` | Elements whose text is exactly `Sign in`; when none is, the one element whose name starts with `Sign in, ` |
| `Select.textContaining("Sign")` | Elements whose text contains `Sign` |
| `Select.tag("submit")` | The element with the test tag `submit` |
| `Select.role("push button")` | Elements with the role `push button`, as `cdb dump` prints it |

A target matches only elements that are showing, as in the CLI ([Concepts](concepts.md#elements-and-the-tree)).

For an index, a regex or anything else the CLI's selector offers, build a `TapTarget` from `protocol` directly.

## Failures

A failure throws a `CdbException`, a sealed class, so a failed step fails the test with a message that names the app:

| Exception | When | Message, for example |
| --- | --- | --- |
| `CdbException.NoApp` | `connect`: no app matched by the timeout, or several did | `No running app matches "Demo". Running: Notes (pid 101).` |
| `CdbException.Unreachable` | The agent could not be reached or did not answer in time | `Could not reach Demo (pid 4812): could not talk to the agent: Connection refused` |
| `CdbException.Refused` | The agent refused the command. `error` is the agent's `AgentError`, for example `AgentError.NotFound` with its `closest` matches | `Demo (pid 4812) refused tap: No element matches. Closest: "Settings"` |
| `CdbException.UnexpectedResult` | The agent answered with another kind of result. `result` holds it | `Demo (pid 4812) answered tap with an unexpected result: …` |

With none running, `NoApp` says `No app with the cdb agent is running. Looked in <apps folder>. …`, as the CLI does; with several and no name, `Several apps are running: Notes (pid 101), Notes (pid 102). Pass a name or pid to Cdb.connect.`

Questions return values: `find`, `windows` and `dump` return empty lists rather than throwing.

```kotlin
val refusal = assertThrows<CdbException.Refused> { app.tap("Incremnt") }
val notFound = refusal.error as AgentError.NotFound
assertTrue("Increment" in notFound.closest)
```

## A JUnit 5 test in Kotlin

```kotlin
import com.mitsinsar.cdb.client.Cdb
import com.mitsinsar.cdb.client.CdbApp
import com.mitsinsar.cdb.client.ConnectOptions
import com.mitsinsar.cdb.client.Select
import com.mitsinsar.cdb.client.tap
import com.mitsinsar.cdb.client.type
import com.mitsinsar.cdb.client.waitFor
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.time.Duration

class SignInTest {
    private lateinit var app: CdbApp

    @BeforeEach
    fun startApp() {
        cdb("launch", "--jar", "build/libs/demo.jar", "--name", "Demo")
        app = Cdb.connect("Demo", ConnectOptions().withTimeout(Duration.ofSeconds(30)))
    }

    @AfterEach
    fun stopApp() {
        cdb("kill", "-a", "Demo", "--force")
    }

    @Test
    fun `greets the user after signing in`() {
        app.type("ada@example.com", into = Select.text("Email"))
        app.tap("Sign in")

        val greeting = app.waitFor(Select.textContaining("Welcome"), timeout = Duration.ofSeconds(15))

        assertEquals("Welcome, Ada", greeting.name)
    }

    private fun cdb(vararg arguments: String) {
        ProcessBuilder(listOf("cdb") + arguments).inheritIO().start().waitFor()
    }
}
```

## The same in Java

```java
import com.mitsinsar.cdb.client.Cdb;
import com.mitsinsar.cdb.client.CdbApp;
import com.mitsinsar.cdb.client.CdbAppActions;
import com.mitsinsar.cdb.client.CdbAppReading;
import com.mitsinsar.cdb.client.CdbAppWaits;
import com.mitsinsar.cdb.client.ConnectOptions;
import com.mitsinsar.cdb.client.Select;
import com.mitsinsar.cdb.protocol.response.AppState;
import com.mitsinsar.cdb.protocol.tree.UiNode;
import java.time.Duration;

CdbApp app = Cdb.connect("Demo", new ConnectOptions().withTimeout(Duration.ofSeconds(30)));
CdbAppActions.tap(app, Select.text("Increment"));
UiNode count = CdbAppWaits.waitFor(app, Select.text("Count: 1"));
AppState counter = CdbAppReading.readState(app, "counter");
CdbAppActions.open(app, "dialog");
```

`AppState` is `com.mitsinsar.cdb.protocol.response.AppState`.

The library's own integration tests include a Java test that does this against both sample apps.

Next: [MCP server](mcp.md)
