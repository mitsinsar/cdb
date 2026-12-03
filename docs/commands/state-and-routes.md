[Docs](../README.md) › [Commands](README.md) › State and routes

# State and routes

Read the state an app exposes and open its pages and deep links directly, without tapping through the UI. Both need the app to register them with `cdb-hooks`: see [App hooks](../hooks.md).

- [`cdb state`](#cdb-state): read the app's registered state, as JSON
- [`cdb open`](#cdb-open): open a registered route or a deep link, or list what can be opened

Before the app's UI has started, both answer as every other command that needs a window does.

---

## `cdb state`

Read the state an app registers with cdb-hooks, as JSON.

```
cdb state [<name>]
```

```bash
cdb state                  # every state the app registers
cdb state counter          # one state's value, alone
count=$(cdb state counter) # no jq needed
```

| Argument | Meaning |
| --- | --- |
| `<name>` | The state to read. Without it, every state the app registers |

### Output

Every state, one per line, the name and the value's JSON, in the order the app registered them:

```
counter     1
dialogOpen  false
lastLink    "cdbsample://dialog"
```

One state prints only its value's JSON, on one line, so a script can use it as it is:

```
1
```

With `--json`, the states as an array, each with its `name` and either its `value` or an `error`, and `hasHooks`, which is `false` when the app does not have `cdb-hooks` at all:

```json
{"states":[{"name":"counter","value":1},{"name":"broken","error":"its reader threw java.lang.IllegalStateException: broken on purpose"}],"hasHooks":true}
```

### Messages

| Case | stderr | Exit |
| --- | --- | --- |
| The app registers no state | `MyApp (pid 4812) registers no state. An app exposes state with cdb-hooks: see docs/hooks.md.` | 0 |
| No state of that name | `No state "countr" in MyApp (pid 4812). Closest: "counter"` | 1 |
| No state of that name, and none registered | `No state "counter" in MyApp (pid 4812): it registers no state with cdb-hooks.` | 1 |
| A reader threw | `Could not read state "broken" in MyApp (pid 4812): its reader threw java.lang.IllegalStateException: broken on purpose.` | 1 |
| A reader did not return in time | `… the app's UI thread did not answer within 5000 ms.` | 1 |
| A value past a limit | `… it has more than 10000 values.`, `… it is nested deeper than 32 levels.`, `… its text is longer than 1000000 characters in all.` | 1 |
| An empty name | `The state name is empty. Give a state, such as counter, or none to read every state.` | 2 |

A state that cannot be read does not stop the others: they are still printed on stdout, and the failures go to stderr, with exit 1. With `--json` the failures are in the `error` fields, the stderr lines are still written, and the exit code is the same.

---

## `cdb open`

Open a page or a deep link the app registers with cdb-hooks.

```
cdb open [<route> [<name>=<value>]... | <link>]
```

```bash
cdb open                          # list the routes, and whether links are handled
cdb open settings                 # a route
cdb open settings tab=privacy     # a route with parameters
cdb open myapp://item/42          # a link, handed to the app's link handler
```

| Argument | Meaning |
| --- | --- |
| `<route>` | A route the app registers, by its exact name |
| `<name>=<value>` | Parameters for the route, in order. The value may hold `=`; each name once |
| `<link>` | Any argument with a URI scheme, such as `myapp://item/42`. Goes to the app's one link handler |

An argument is a link when it has a `:` and parses as a URI with a scheme. Route names cannot have a `:`, so the two are never mixed up.

After the route's or the link's handler returns, `cdb open` waits for the app to recompose, as `tap` does, so the next `dump` or `find` sees the new page.

### Output

The list, with no argument:

```
route  dialog
links  handled by the app
```

After opening:

```
Opened settings (tab=privacy, account=work) in MyApp (pid 4812).
Opened myapp://item/42 in MyApp (pid 4812).
```

With `--json`, the list is `{"routes":["dialog"],"handlesLinks":true,"hasHooks":true}`; an opened route is `{"route":"settings","parameters":{"tab":"privacy"}}`, and an opened link `{"link":"myapp://item/42"}`.

### Messages

| Case | Message | Exit |
| --- | --- | --- |
| Nothing registered, listing | `MyApp (pid 4812) registers no routes and no link handler. An app adds them with cdb-hooks: see docs/hooks.md.` (stderr) | 0 |
| No route of that name | `No route "setings" in MyApp (pid 4812). Closest: "settings"` | 1 |
| No route of that name, and none registered | `No route "settings" in MyApp (pid 4812): it registers no routes with cdb-hooks.` | 1 |
| No link handler | `MyApp (pid 4812) registers no link handler, so it cannot open myapp://item/42.` | 1 |
| The route's handler threw | `The handler of route settings in MyApp (pid 4812) threw java.lang.IllegalStateException: ….` | 1 |
| The link handler threw | `The link handler of MyApp (pid 4812) threw java.lang.IllegalStateException: … while opening myapp://item/42.` | 1 |
| An empty route name | `The route name is empty. Give a route, such as settings, or none to list them.` | 2 |
| A parameter without `=` | `tab is not a parameter. Write name=value, such as tab=privacy.` | 2 |
| A parameter given twice | `Parameter tab is given twice.` | 2 |
| Parameters after a link | `A link takes no parameters; put them in the link: myapp://item?tab=privacy` | 2 |
| An argument with a scheme that is not a valid URI | `myapp://a b is not a link: Illegal character in authority.` | 2 |

## The agent is older

An agent from before these commands answers neither. The CLI checks the agent's protocol `info` first and refuses with `The agent in MyApp (pid 4812) is older and doesn't support state; relaunch it with cdb launch` (exit 3).

Next: [Inspecting](inspecting.md)
