[Docs](README.md) › App hooks

# App hooks

`cdb-hooks` is a small library an app adds to expose what the UI tree cannot show: named **state** (the current page, a counter, the signed-in user) and **routes** and **deep links** a script can open directly. `cdb state` reads the state and `cdb open` opens the routes and links (see [State and routes](commands/state-and-routes.md)); the MCP tools `state` and `open` do the same for a model.

```kotlin
CdbHooks.state("currentPage") { navigator.currentPage.name }
CdbHooks.route("settings") { parameters -> navigator.open(Settings(tab = parameters["tab"])) }
CdbHooks.links { link -> deepLinks.open(link) }
```

```bash
cdb state currentPage          # "Home"
cdb open settings tab=privacy  # Opened settings (tab=privacy) in MyApp (pid 4812).
cdb open myapp://item/42       # Opened myapp://item/42 in MyApp (pid 4812).
```

The hooks are optional. Every other cdb command works on an app without them.

## Adding it

The library is `io.github.mitsinsar:cdb-hooks`. **It is not published yet;** until it is, build the jar from a checkout of cdb and add it as a file:

```bash
./gradlew :hooks:jar    # writes hooks/build/libs/cdb-hooks.jar
```

```kotlin
dependencies {
    implementation(files("/path/to/cdb/hooks/build/libs/cdb-hooks.jar"))
}
```

Once it is published:

```kotlin
dependencies {
    implementation("io.github.mitsinsar:cdb-hooks:<version>")
}
```

It is written in Java 11 and has no dependency, so it brings no Kotlin standard library or other version into your app, and any Kotlin version or plain Java can call it. The package is `dev.cdb.hooks`.

## Registering state

`CdbHooks.state(name, reader)` registers a reader whose value `cdb state` shows under `name`. It returns a `Registration`; `close()` removes the reader.

```kotlin
val registration = CdbHooks.state("cartSize") { cart.items.size }
// later
registration.close()
```

Inside a composable, tie the registration to the composable's lifetime with `DisposableEffect`. Read the latest values through `rememberUpdatedState`, since the reader outlives the composition that created it:

```kotlin
@Composable
fun CounterScreen(count: Int) {
    val latestCount by rememberUpdatedState(count)
    DisposableEffect(Unit) {
        val registration = CdbHooks.state("counter") { latestCount }
        onDispose { registration.close() }
    }
    // ...
}
```

From Java:

```java
Registration registration = CdbHooks.state("currentPage", () -> navigator.currentPage().name());
```

## Registering routes and links

`CdbHooks.route(name, handler)` registers a page that `cdb open <name>` opens. The handler gets the `name=value` parameters given after the route, in order, as an unmodifiable map:

```kotlin
CdbHooks.route("settings") { parameters -> navigator.open(Settings(tab = parameters["tab"])) }
```

```bash
cdb open settings tab=privacy account=work
```

`CdbHooks.links(handler)` registers the one handler that `cdb open` calls with a link, any argument with a URI scheme such as `myapp://item/42`. Registering another replaces it. Point it at the app's own deep-link handling, so cdb opens a link exactly as the operating system would:

```kotlin
CdbHooks.links { link -> deepLinks.open(link) }
```

A route name never has a `:`, so a route and a link cannot be mistaken for each other.

## The rules

- **Names** have 1 to 100 characters from `A-Z`, `a-z`, `0-9`, `.`, `_`, `/` and `-`. Anything else throws `IllegalArgumentException`; a `null` name, reader or handler throws `NullPointerException`. Both happen when you register, not when cdb reads.
- **Registering a name again replaces** the earlier reader or handler, so a composable that registers again on recomposition does no harm. Closing a registration removes its entry only while it is still the current one: closing a replaced registration leaves its replacement in place. `close()` can be called more than once.
- **Order:** states and routes are listed in the order their names were first registered.
- **Threads:** register and close from any thread.

## When readers and handlers run

Nothing is ever called until a `cdb state` or `cdb open` command asks. Without a cdb agent in the app, nothing reads the registrations at all.

When a command asks, the agent calls each reader or handler **on the app's UI thread**, one at a time, so a reader can read Compose state and a handler can navigate as a click would. Keep them quick:

- **Timeout.** Each call has the agent's UI-thread timeout of 5 seconds. A reader that does not return in time is reported as timed out, and the states after it in the same command are reported as timed out without being read. The reader itself keeps running until it returns, because the agent cannot stop the app's code.
- **One deadline for `state`.** The agent starts no reader more than 10 seconds after the command arrived; the states it did not start by then are reported as timed out. So `cdb state` answers within 15 seconds, before the CLI gives up on the app, even when many readers are each a little slow.
- **Failures.** A reader that throws is reported with its exception, its text cut at 2 000 characters (`cdb state` exits 1), and the other states are still read. A handler that throws makes `cdb open` exit 1 with its exception. The app keeps running in every case.
- **After `open`,** the agent waits for the app to recompose, as it does after `tap`, so the next `dump` or `find` sees the new page.
- **After `tap`,** a state read straight away can be stale until the app recomposes: a reader that reads `rememberUpdatedState` sees the new value only after recomposition. Wait for the visible change first (`cdb wait "Count: 1"`, then `cdb state counter`).

## How values are sent

The agent turns each value into JSON by this table:

| Value | JSON |
| --- | --- |
| `null` | `null` |
| `Boolean` | `true` or `false` |
| `Int`, `Long`, `Short`, `Byte`, `BigInteger` | a number; past 2^53, a string of its digits, so it stays exact |
| `Double`, `Float`, `BigDecimal` | a number; `NaN` and the infinities as the strings `"NaN"`, `"Infinity"`, `"-Infinity"` |
| `String`, `Char`, any `CharSequence` | a string |
| an enum | its name, as a string |
| `Optional` | its value, or `null` when empty |
| `Path` | its text, as a string |
| `Map` | an object, keys as their text, in the map's order |
| `Iterable`, an array, a primitive array | an array |
| anything else | its `toString()`, as a string |

Return maps and lists rather than your own classes: a data class arrives as its `toString()`, such as `"Page(name=Settings)"`.

**Limits.** One state's value may have at most 10,000 values, 32 levels of nesting and 1,000,000 characters of text in all. A value past a limit is reported as too large, too deep or too long, and the other states are still sent. A value that contains itself hits the depth limit, so a cycle cannot hang the app.

## In a release build

The hooks are safe to leave in a release build. Without a cdb agent in the process, nothing ever calls a reader or handler, and registering costs one small map entry. The library starts no thread, does no I/O and logs nothing.

**Never register secrets.** Anyone who can run `cdb` as your user on the same machine, while the agent is loaded, can read every registered state. Do not expose passwords, tokens or personal data as state, and do not register a route that does something a user would have to confirm.

## When cdb finds no hooks

`cdb state` says `MyApp registers no state` when the agent finds no registrations. The agent looks for `cdb-hooks` in the app's system class loader, and, when that holds no registrations, in the class loader of the app's Compose windows. An app that loads `cdb-hooks` in some other class loader, with no Compose window from it, is reported as having no hooks. See [Troubleshooting](troubleshooting.md#cdb-state-says-the-app-registers-no-state).

Next: [State and routes](commands/state-and-routes.md)
